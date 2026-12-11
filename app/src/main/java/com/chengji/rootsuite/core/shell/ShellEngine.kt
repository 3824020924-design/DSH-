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

            // 1. 先看 PATH 里有没有原生 script（少数 ROM 带 util-linux）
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
