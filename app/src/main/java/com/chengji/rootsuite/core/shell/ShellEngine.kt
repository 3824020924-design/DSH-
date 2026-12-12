package com.chengji.rootsuite.core.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedReader
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * 命令执行引擎。三种模式统一对外暴露为 ShellEvent 流。
 *
 * stdout / stderr 用两条独立线程并发读取，避免管道写满导致的死锁。
 *
 * 关于伪终端：
 * Android 的 toybox 不带 script，只有 KernelSU / Magisk 自带的 busybox 才有，
 * 路径通常是 /data/adb/ksu/bin/busybox 或 /data/adb/magisk/busybox。
 * busybox 的 script 只认 -a -f -q -t -c，没有 GNU 的 -e（透传退出码），
 * 所以这里在命令尾部追加哨兵行手动回收真实退出码，再从输出中剥离。
 */
object ShellEngine {

    private const val MAX_RUNTIME_SEC = 300L
    private const val SENTINEL = "__RS_EXIT__"

    /** 伪终端标记：表示走自带的 /dev/ptmx，而不是外部 script 命令。 */
    private const val NATIVE_PTY = "@native"

    /** 伪终端包装器探测结果缓存：null 表示还没探过。 */
    @Volatile
    private var ptyWrapper: String? = null

    @Volatile
    private var ptyChecked = false

    /** busybox 的候选路径，按优先级排列。 */
    private val BUSYBOX_CANDIDATES = listOf(
        "/data/adb/ksu/bin/busybox",
        "/data/adb/magisk/busybox",
        "/data/adb/ap/bin/busybox",
        "/system/xbin/busybox",
        "/system/bin/busybox",
    )

    /**
     * 找出可用的 script 命令。返回完整可执行路径（如 /data/adb/ksu/bin/busybox），
     * 找不到返回 null —— 调用方应降级到管道模式而不是发一条注定 127 的命令。
     */
    fun findPtyWrapper(): String? {
        if (ptyChecked) return ptyWrapper
        synchronized(this) {
            if (ptyChecked) return ptyWrapper

            // 0. 优先用自带的原生 PTY（/dev/ptmx），完全不依赖系统命令
            if (PtyNative.available) {
                ptyWrapper = NATIVE_PTY
                ptyChecked = true
                return NATIVE_PTY
            }

            // 1. 再看 PATH 里有没有原生 script（少数 ROM 带 util-linux）
            val native = which("script")
            if (native != null && supportsGnuScript(native)) {
                ptyWrapper = native
                ptyChecked = true
                return native
            }

            // 2. 退回 busybox
            for (bb in BUSYBOX_CANDIDATES) {
                if (!File(bb).canExecute()) continue
                if (hasBusyboxApplet(bb, "script")) {
                    ptyWrapper = bb
                    ptyChecked = true
                    return bb
                }
            }

            ptyWrapper = null
            ptyChecked = true
            return null
        }
    }

    /** 是否支持伪终端模式。UI 用它决定要不要禁用「伪终端」选项。 */
    fun isPtyAvailable(): Boolean = findPtyWrapper() != null

    private fun which(name: String): String? = try {
        val p = ProcessBuilder("sh", "-c", "command -v " + name).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor(2, TimeUnit.SECONDS)
        out.ifEmpty { null }
    } catch (e: Exception) {
        null
    }

    /** GNU util-linux 的 script 支持 -e；busybox 的不支持。用它决定参数组合。 */
    private fun supportsGnuScript(path: String): Boolean = try {
        val p = ProcessBuilder(path, "--help").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(2, TimeUnit.SECONDS)
        out.contains("-e") && out.contains("-c")
    } catch (e: Exception) {
        false
    }

    private fun hasBusyboxApplet(bb: String, applet: String): Boolean = try {
        val p = ProcessBuilder(bb, "--list").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(2, TimeUnit.SECONDS)
        out.lineSequence().any { it.trim() == applet }
    } catch (e: Exception) {
        false
    }

    fun execute(req: ExecRequest): Flow<ShellEvent> = callbackFlow {
        val shellBin = if (req.user == ExecUser.ROOT) "su" else "sh"

        val builder = ProcessBuilder()
        var usedMode = req.mode

        when (req.mode) {
            ExecMode.PTY -> {
                val wrapper = findPtyWrapper()
                if (wrapper == null) {
                    // 没有伪终端包装器，诚实降级，不让用户看到一条 127 假错误
                    trySend(ShellEvent.Warn("系统无 script 命令，已自动降级为管道模式"))
                    usedMode = ExecMode.PIPE
                    builder.command(shellBin, "-c", req.command)
                } else if (wrapper == NATIVE_PTY) {
                    // 原生 PTY 走独立通道，这里直接返回不再往下走 ProcessBuilder
                    executeNativePty(req, this)
                    awaitClose { }
                    return@callbackFlow
                } else {
                    val shellCmd = buildPtyCommand(wrapper, req.command)
                    builder.command(shellBin, "-c", shellCmd)
                }
            }
            ExecMode.PIPESO, ExecMode.PIPE -> builder.command(shellBin, "-c", req.command)
        }
        builder.redirectErrorStream(false)
        if (req.cwd != null) builder.directory(File(req.cwd))
        if (req.env.isNotEmpty()) builder.environment().putAll(req.env)

        val process = try {
            builder.start()
        } catch (e: Exception) {
            trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            close()
            awaitClose { }
            return@callbackFlow
        }

        trySend(ShellEvent.Started(safePid(process), usedMode))

        val cancelled = AtomicBoolean(false)
        val sentinelCode = AtomicInteger(-1)
        val sentinelSeen = AtomicBoolean(false)

        val outThread = Thread {
            pump(process.inputStream.bufferedReader(), cancelled) { text ->
                // 拦截哨兵行，取出真实退出码，不显示给用户
                val idx = text.indexOf(SENTINEL)
                if (idx >= 0) {
                    val code = text.substring(idx + SENTINEL.length).trim().ifEmpty { "-1" }.toIntOrNull() ?: -1
                    sentinelCode.set(code)
                    sentinelSeen.set(true)
                    val before = text.substring(0, idx)
                    if (before.isNotBlank()) trySend(ShellEvent.Stdout(before.trimEnd()))
                } else {
                    trySend(ShellEvent.Stdout(text))
                }
            }
        }.apply { isDaemon = true }

        val errThread = Thread {
            pump(process.errorStream.bufferedReader(), cancelled) { text ->
                trySend(ShellEvent.Stderr(text))
            }
        }.apply { isDaemon = true }

        outThread.start()
        errThread.start()

        val waiter = Thread {
            try {
                val done = process.waitFor(MAX_RUNTIME_SEC, TimeUnit.SECONDS)
                if (!done) {
                    process.destroyForcibly()
                    trySend(ShellEvent.Failed("执行超时 " + MAX_RUNTIME_SEC + "s，已强制终止"))
                    trySend(ShellEvent.Exited(-9))
                    return@Thread
                }
                // 稍等读线程把哨兵收完
                outThread.join(400)
                val exitCode = when {
                    sentinelSeen.get() -> sentinelCode.get()
                    usedMode == ExecMode.PTY -> process.exitValue()
                    else -> process.exitValue()
                }
                trySend(ShellEvent.Exited(exitCode))
            } catch (e: Exception) {
                trySend(ShellEvent.Failed(e.message ?: "执行异常"))
            } finally {
                close()
            }
        }.apply { isDaemon = true }

        waiter.start()

        awaitClose {
            cancelled.set(true)
            process.destroyForcibly()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * 原生伪终端执行。
     *
     * 做法：JNI 打开 /dev/ptmx 拿到主端 fd 与从设备路径，
     * 然后起一个 shell，让它的 stdin/stdout/stderr 全部指到那个从设备，
     * 主端 fd 这边用 FileInputStream / FileOutputStream 读写。
     *
     * 这样出来的就是真 TTY：isatty() 为真，窗口大小可设，行缓冲正常。
     * 不依赖系统有没有 script，也不需要 LD_PRELOAD 造假。
     */
    private fun executeNativePty(req: ExecRequest, scope: kotlinx.coroutines.channels.ProducerScope<ShellEvent>) {
        val nameBuf = ByteArray(256)
        val masterFd = PtyNative.openPty(nameBuf)
        if (masterFd < 0) {
            // 打不开就退回管道，不让用户卡死
            scope.trySend(ShellEvent.Warn("伪终端设备打开失败，已降级为管道模式"))
            executePlain(req, scope)
            return
        }

        val ptsPath = String(nameBuf.copyOf(256), Charsets.UTF_8).trimEnd(' ')
        PtyNative.setWindowSize(masterFd, 120, 40)
        PtyNative.setRawMode(masterFd)

        val shellBin = if (req.user == ExecUser.ROOT) "su" else "sh"
        val q = "'" + req.command.replace("'", "'\\''") + "'"

        // su -c 会另起进程；把整条命令的 stdio 都转到从设备上
        val full = "exec " + shellBin + " -c " + q + " <" + ptsPath + " >" + ptsPath + " 2>&1"

        val process = try {
            ProcessBuilder("sh", "-c", full).redirectErrorStream(false).start()
        } catch (e: Exception) {
            PtyNative.closeFd(masterFd)
            scope.trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            scope.close()
            return
        }

        scope.trySend(ShellEvent.Started(safePid(process), ExecMode.PTY))

        val cancelled = AtomicBoolean(false)
        // 用 ParcelFileDescriptor 把原生 fd 包成 Java 流，JDK 没有 FileInputStream(int)
        val masterPfd = android.os.ParcelFileDescriptor.adoptFd(masterFd)
        val masterIn = java.io.FileInputStream(masterPfd.fileDescriptor)

        val reader = Thread {
            val buf = ByteArray(4096)
            val sb = StringBuilder()
            try {
                while (!cancelled.get()) {
                    val n = masterIn.read(buf)
                    if (n < 0) break
                    if (n > 0) {
                        sb.append(String(buf, 0, n, Charsets.UTF_8))
                        // 只按换行切，半截行留到下一轮再拼，避免中文被截断
                        while (true) {
                            val idx = sb.indexOf("\n")
                            if (idx < 0) break
                            val line = sb.substring(0, idx).trimEnd(\r")
                            sb.delete(0, idx + 1)
                            scope.trySend(ShellEvent.Stdout(line))
                        }
                    }
                }
                if (sb.isNotEmpty()) scope.trySend(ShellEvent.Stdout(sb.toString()))
            } catch (_: Exception) {
            } finally {
                try { masterIn.close() } catch (_: Exception) {}
            }
        }.apply { isDaemon = true }
        reader.start()

        val waiter = Thread {
            try {
                val done = process.waitFor(MAX_RUNTIME_SEC, TimeUnit.SECONDS)
                if (!done) {
                    process.destroyForcibly()
                    scope.trySend(ShellEvent.Failed("执行超时 " + MAX_RUNTIME_SEC + "s，已强制终止"))
                    scope.trySend(ShellEvent.Exited(-9))
                    return@Thread
                }
                Thread.sleep(120)
                scope.trySend(ShellEvent.Exited(process.exitValue()))
            } catch (e: Exception) {
                scope.trySend(ShellEvent.Failed(e.message ?: "执行异常"))
            } finally {
                cancelled.set(true)
                try { masterIn.close() } catch (_: Exception) {}
                try { masterPfd.close() } catch (_: Exception) {}
                scope.close()
            }
        }.apply { isDaemon = true }
        waiter.start()
    }


    /** 纯管道执行，供原生 PTY 失败时兜底。 */
    private fun executePlain(req: ExecRequest, scope: kotlinx.coroutines.channels.ProducerScope<ShellEvent>) {
        val shellBin = if (req.user == ExecUser.ROOT) "su" else "sh"
        val process = try {
            ProcessBuilder(shellBin, "-c", req.command).redirectErrorStream(true).start()
        } catch (e: Exception) {
            scope.trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            scope.close()
            return
        }
        scope.trySend(ShellEvent.Started(safePid(process), ExecMode.PIPE))
        val cancelled = AtomicBoolean(false)
        val outThread = Thread {
            pump(process.inputStream.bufferedReader(), cancelled) { scope.trySend(ShellEvent.Stdout(it)) }
        }.apply { isDaemon = true }
        outThread.start()
        val waiter = Thread {
            try {
                process.waitFor(MAX_RUNTIME_SEC, TimeUnit.SECONDS)
                outThread.join(300)
                scope.trySend(ShellEvent.Exited(process.exitValue()))
            } catch (e: Exception) {
                scope.trySend(ShellEvent.Failed(e.message ?: "执行异常"))
            } finally {
                scope.close()
            }
        }.apply { isDaemon = true }
        waiter.start()
    }

    /**
     * 组装伪终端命令。用 -qfc（busybox 兼容），并在尾部追加哨兵回收退出码。
     * 注意：命令本身可能含引号，整体用单引号包，内部的单引号转义成 '\''。
     */
    private fun buildPtyCommand(wrapper: String, command: String): String {
        val scriptCmd = if (wrapper.endsWith("busybox")) "busybox script" else wrapper
        val withSentinel = command + "\nprintf '\\n" + SENTINEL + "%s\\n' \"\$?\""
        return scriptCmd + " -qfc " + singleQuote(withSentinel) + " /dev/null"
    }

    private fun singleQuote(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    private inline fun pump(
        reader: BufferedReader,
        cancelled: AtomicBoolean,
        emit: (String) -> Unit,
    ) {
        try {
            while (!cancelled.get()) {
                val line = reader.readLine() ?: break
                emit(line)
            }
        } catch (e: Exception) {
        } finally {
            try { reader.close() } catch (e: Exception) { }
        }
    }

    private fun safePid(p: Process): Int = try {
        val f = p.javaClass.getDeclaredField("pid")
        f.isAccessible = true
        f.getInt(p)
    } catch (e: Exception) {
        -1
    }
}