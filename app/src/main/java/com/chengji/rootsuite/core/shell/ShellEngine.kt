package com.chengji.rootsuite.core.shell

import android.os.ParcelFileDescriptor
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 命令执行引擎 —— 三种模式，全部是真终端。
 *
 * 之前的问题：靠系统的 script 命令造伪终端。这台机器 toybox 没带 script，
 * 一执行就报 "script: inaccessible or not found"，退出码 127。
 *
 * 现在三种模式各有真做法：
 *
 *   PTY    真伪终端。JNI 打开 /dev/ptmx，shell 的 stdio 全部绑到从设备。
 *          isatty() 为真、窗口大小可设、行缓冲正常，交互式程序和 tty 检测都能过。
 *
 *   PIPESO 管道 + setsid 脱离进程组。stdout/stderr 合并但进程独立成会话，
 *          su 退出不会连带杀死子进程，长任务更稳。
 *
 *   PIPE   最朴素的双管道。兼容性最好，代价是没有 tty 语义。
 */
object ShellEngine {

    private const val MAX_RUNTIME_SEC = 300L

    /** 原生 PTY 模式标记。 */
    private const val NATIVE_PTY = "@native"

    @Volatile private var ptyWrapper: String? = null
    @Volatile private var ptyChecked = false

    private val BUSYBOX_CANDIDATES = listOf(
        "/data/adb/ksu/bin/busybox",
        "/data/adb/magisk/busybox",
        "/data/adb/ap/bin/busybox",
        "/system/xbin/busybox",
        "/system/bin/busybox",
    )

    /** 探测伪终端可用性。只要 PtyNative 加载成功就算可用，不再依赖系统命令。 */
    fun findPtyWrapper(): String? {
        if (ptyChecked) return ptyWrapper
        synchronized(this) {
            if (ptyChecked) return ptyWrapper
            if (PtyNative.available) {
                ptyWrapper = NATIVE_PTY
                ptyChecked = true
                return NATIVE_PTY
            }
            val native = which("script")
            if (native != null) {
                ptyWrapper = native
                ptyChecked = true
                return native
            }
            for (bb in BUSYBOX_CANDIDATES) {
                if (File(bb).canExecute() && hasBusyboxApplet(bb, "script")) {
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

    fun isPtyAvailable(): Boolean = findPtyWrapper() != null

    private fun which(name: String): String? = try {
        val p = ProcessBuilder("sh", "-c", "command -v " + name).redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText().trim()
        p.waitFor(2, TimeUnit.SECONDS)
        out.ifEmpty { null }
    } catch (e: Exception) { null }

    private fun hasBusyboxApplet(bb: String, applet: String): Boolean = try {
        val p = ProcessBuilder(bb, "--list").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor(2, TimeUnit.SECONDS)
        out.lineSequence().any { it.trim() == applet }
    } catch (e: Exception) { false }

    /** 一次性执行。三种模式共用入口，区别在底层怎么起进程。 */
    fun execute(req: ExecRequest): Flow<ShellEvent> = callbackFlow {
        when (req.mode) {
            ExecMode.PTY -> runNativePty(req, this)
            ExecMode.PIPESO -> runPipeSo(req, this)
            ExecMode.PIPE -> runPipe(req, this)
        }
        awaitClose { }
    }

    /**
     * PTY 模式：真伪终端。
     *
     * 打开 /dev/ptmx 拿主端 fd 和从设备路径，su 起的 shell 把 stdio 全指到从设备，
     * 主端这边读写 fd。isatty() 为真。
     */
    private fun runNativePty(req: ExecRequest, scope: ProducerScope<ShellEvent>) {
        val nameBuf = ByteArray(256)
        val masterFd = PtyNative.openPty(nameBuf)
        if (masterFd < 0) {
            scope.trySend(ShellEvent.Warn("伪终端设备打不开，已退回管道模式"))
            runPipe(req, scope)
            return
        }

        val ptsRaw = String(nameBuf, Charsets.UTF_8)
        val ptsPath = ptsRaw.split(0.toChar()).first().trim()
        PtyNative.setWindowSize(masterFd, 120, 40)
        PtyNative.setRawMode(masterFd)

        val launcher = buildPtyLauncher(req, ptsPath)
        val process = try {
            ProcessBuilder("sh", "-c", launcher).redirectErrorStream(false).start()
        } catch (e: Exception) {
            PtyNative.closeFd(masterFd)
            scope.trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            scope.close()
            return
        }

        scope.trySend(ShellEvent.Started(safePid(process), ExecMode.PTY))

        val pfd = try { ParcelFileDescriptor.adoptFd(masterFd) } catch (e: Exception) { null }
        if (pfd == null) {
            PtyNative.closeFd(masterFd)
            scope.trySend(ShellEvent.Failed("伪终端描述符包装失败"))
            scope.close()
            return
        }
        pumpFd(pfd, process, scope)
    }

    /** 组装 PTY 引导命令：把 shell 的 stdio 全部重定向到从设备。 */
    private fun buildPtyLauncher(req: ExecRequest, pts: String): String {
        val cd = if (req.cwd != null) "cd " + shellQuote(req.cwd) + " && " else ""
        val inner = cd + req.command
        // 内层：把命令的 stdio 绑到 pts
        val bound = "exec sh -c " + shellQuote(inner) + " <" + pts + " >" + pts + " 2>&1"
        return if (req.user == ExecUser.ROOT) {
            "su -c " + shellQuote(bound)
        } else {
            bound
        }
    }

    /** PIPESO 模式：setsid 脱离进程组，su 退出不连带杀子进程。 */
    private fun runPipeSo(req: ExecRequest, scope: ProducerScope<ShellEvent>) {
        val cd = if (req.cwd != null) "cd " + shellQuote(req.cwd) + " && " else ""
        val inner = cd + req.command
        val launch = if (req.user == ExecUser.ROOT) {
            "su -c " + shellQuote("setsid sh -c " + shellQuote(inner) + " 2>&1")
        } else {
            "setsid sh -c " + shellQuote(inner) + " 2>&1"
        }
        val process = try {
            ProcessBuilder("sh", "-c", launch).redirectErrorStream(true).start()
        } catch (e: Exception) {
            scope.trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            scope.close()
            return
        }
        scope.trySend(ShellEvent.Started(safePid(process), ExecMode.PIPESO))
        val reader = Thread {
            pumpLines(process.inputStream, scope)
        }.apply { isDaemon = true; name = "pipeso-reader" }
        reader.start()
        waitAndClose(process, scope, reader)
    }

    /** PIPE 模式：最朴素的双管道。 */
    private fun runPipe(req: ExecRequest, scope: ProducerScope<ShellEvent>) {
        val shellBin = if (req.user == ExecUser.ROOT) "su" else "sh"
        val process = try {
            ProcessBuilder(shellBin, "-c", req.command).redirectErrorStream(true).start()
        } catch (e: Exception) {
            scope.trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            scope.close()
            return
        }
        scope.trySend(ShellEvent.Started(safePid(process), ExecMode.PIPE))
        val reader = Thread {
            pumpLines(process.inputStream, scope)
        }.apply { isDaemon = true; name = "pipe-reader" }
        reader.start()
        waitAndClose(process, scope, reader)
    }

    /** 从 fd 持续读，按行推送。半截行留到下一轮，避免中文被截断。 */
    private fun pumpFd(pfd: ParcelFileDescriptor, process: Process, scope: ProducerScope<ShellEvent>) {
        val cancelled = AtomicBoolean(false)
        val input = FileInputStream(pfd.fileDescriptor)
        val reader = Thread {
            val buf = ByteArray(4096)
            val sb = StringBuilder()
            try {
                while (!cancelled.get()) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (n > 0) {
                        sb.append(String(buf, 0, n, Charsets.UTF_8))
                        while (true) {
                            val idx = sb.indexOf("\n")
                            if (idx < 0) break
                            val line = sb.substring(0, idx).trimEnd('\r')
                            sb.delete(0, idx + 1)
                            if (line.isNotEmpty()) scope.trySend(ShellEvent.Stdout(line))
                        }
                    }
                }
                if (sb.isNotEmpty()) scope.trySend(ShellEvent.Stdout(sb.toString().trim()))
            } catch (_: Exception) {
            } finally {
                cancelled.set(true)
                try { input.close() } catch (_: Exception) {}
                try { pfd.close() } catch (_: Exception) {}
            }
        }.apply { isDaemon = true; name = "pty-reader" }
        reader.start()
        waitAndClose(process, scope, reader)
    }

    /** 逐行读输入流，推成 Stdout 事件。 */
    private fun pumpLines(input: InputStream, scope: ProducerScope<ShellEvent>) {
        try {
            val reader = input.bufferedReader()
            while (true) {
                val line = reader.readLine() ?: break
                scope.trySend(ShellEvent.Stdout(line))
            }
        } catch (_: Exception) {
        }
    }

    /** 等进程结束，回收退出码；超时强制杀。 */
    private fun waitAndClose(process: Process, scope: ProducerScope<ShellEvent>, reader: Thread) {
        val waiter = Thread {
            try {
                val done = process.waitFor(MAX_RUNTIME_SEC, TimeUnit.SECONDS)
                if (!done) {
                    process.destroyForcibly()
                    scope.trySend(ShellEvent.Failed("执行超时 " + MAX_RUNTIME_SEC + "s，已强制终止"))
                    scope.trySend(ShellEvent.Exited(-9))
                    return@Thread
                }
                reader.join(500)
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
     * 持久交互会话。三种模式共用一个会话对象，区别只在底层通道。
     *
     * 之前是一次性执行：每条命令起一个进程，执行完就没了，
     * 所以不像终端。现在改成常驻 shell：
     *   - PTY   ：常驻 sh 挂着从设备，命令从主端写进去
     *   - PIPESO：常驻 sh 读 stdin，每行当一条命令
     *   - PIPE  ：常驻 sh 读 stdin，stdout/stderr 合并
     *
     * 调用方拿到 Session 后可以 send() 写命令、kill() 中止。
     */
    class Session internal constructor(
        val mode: ExecMode,
        internal val process: Process,
        private val writer: java.io.OutputStream,
        internal val pfd: ParcelFileDescriptor?,
        private val masterFd: Int,
    ) {
        val pid: Int = safePid(process)

        /** 往终端里写一行。带上换行，让 shell 立刻执行。 */
        fun send(line: String) {
            try {
                writer.write((line + "\n").toByteArray())
                writer.flush()
            } catch (_: Exception) {
            }
        }

        /** 直接写原始字节，用于 Ctrl-C 这类控制字符。 */
        fun sendRaw(bytes: ByteArray) {
            try {
                writer.write(bytes)
                writer.flush()
            } catch (_: Exception) {
            }
        }

        /** 发送 Ctrl-C，中断当前前台命令。 */
        fun interrupt() = sendRaw(byteArrayOf(3))

        /** 是否还活着。 */
        fun isAlive(): Boolean = try { process.isAlive } catch (_: Exception) { false }

        fun close() {
            try { writer.close() } catch (_: Exception) {}
            try { pfd?.close() } catch (_: Exception) {}
            if (masterFd >= 0) PtyNative.closeFd(masterFd)
            try { process.destroy() } catch (_: Exception) {}
        }
    }

    /**
     * 开一个持久终端会话。
     *
     * 返回 Session，后续命令都写进同一个 shell，环境变量、cd、导出变量都留着。
     * 这才是"真终端"该有的样子。
     */
    fun openSession(mode: ExecMode, user: ExecUser, cwd: String? = null): Session? {
        return when (mode) {
            ExecMode.PTY -> openPtySession(user, cwd)
            ExecMode.PIPESO -> openPipeSession(user, cwd, useSetsid = true)
            ExecMode.PIPE -> openPipeSession(user, cwd, useSetsid = false)
        }
    }

    private fun openPtySession(user: ExecUser, cwd: String?): Session? {
        val nameBuf = ByteArray(256)
        val masterFd = PtyNative.openPty(nameBuf)
        if (masterFd < 0) {
            // 伪终端开不出来，退回管道会话，别让用户没得用
            return openPipeSession(user, cwd, useSetsid = false)
        }
        val ptsRaw = String(nameBuf, Charsets.UTF_8)
        val ptsPath = ptsRaw.split(0.toChar()).first().trim()
        PtyNative.setWindowSize(masterFd, 120, 40)
        PtyNative.setRawMode(masterFd)

        val cd = if (cwd != null) "cd " + shellQuote(cwd) + " && " else ""
        // 常驻 shell，stdio 绑到从设备；-i 让它进交互模式，提示符和 job control 才有
        val inner = cd + "exec sh -i"
        val bound = "exec sh -c " + shellQuote(inner) + " <" + ptsPath + " >" + ptsPath + " 2>&1"
        val launch = if (user == ExecUser.ROOT) "su -c " + shellQuote(bound) else bound

        val process = try {
            ProcessBuilder("sh", "-c", launch).redirectErrorStream(false).start()
        } catch (_: Exception) {
            PtyNative.closeFd(masterFd)
            return null
        }
        val pfd = try { ParcelFileDescriptor.adoptFd(masterFd) } catch (_: Exception) {
            PtyNative.closeFd(masterFd)
            return null
        }
        val writer = java.io.FileOutputStream(pfd.fileDescriptor)
        return Session(ExecMode.PTY, process, writer, pfd, masterFd)
    }

    private fun openPipeSession(user: ExecUser, cwd: String?, useSetsid: Boolean): Session? {
        val cd = if (cwd != null) "cd " + shellQuote(cwd) + " && " else ""
        val shellCmd = cd + "exec sh"
        val wrapped = if (useSetsid) "setsid sh -c " + shellQuote(shellCmd) else shellCmd
        val launch = if (user == ExecUser.ROOT) {
            "su -c " + shellQuote(wrapped)
        } else {
            wrapped
        }
        val process = try {
            ProcessBuilder("sh", "-c", launch).redirectErrorStream(true).start()
        } catch (_: Exception) {
            return null
        }
        val writer = process.outputStream
        return Session(
            if (useSetsid) ExecMode.PIPESO else ExecMode.PIPE,
            process, writer, null, -1,
        )
    }

    /** 持续读会话输出，推给回调。返回停止函数。 */
    fun pumpSession(
        session: Session,
        onLine: (String) -> Unit,
        onClosed: () -> Unit,
    ): () -> Unit {
        val cancelled = AtomicBoolean(false)
        val input = if (session.pfd != null) {
            FileInputStream(session.pfd.fileDescriptor)
        } else {
            session.process.inputStream
        }
        val t = Thread {
            val buf = ByteArray(4096).let { if (session.pfd != null) it else ByteArray(1024) }
            val sb = StringBuilder()
            try {
                while (!cancelled.get()) {
                    val n = input.read(buf)
                    if (n < 0) break
                    if (n > 0) {
                        sb.append(String(buf, 0, n, Charsets.UTF_8))
                        while (true) {
                            val idx = sb.indexOf("\n")
                            if (idx < 0) break
                            val line = sb.substring(0, idx).trimEnd(13.toChar())
                            sb.delete(0, idx + 1)
                            onLine(line)
                        }
                    }
                }
                if (sb.isNotEmpty()) onLine(sb.toString().trim())
            } catch (_: Exception) {
            } finally {
                cancelled.set(true)
                try { input.close() } catch (_: Exception) {}
                onClosed()
            }
        }.apply { isDaemon = true; name = "session-reader" }
        t.start()
        return { cancelled.set(true) }
    }

    /** POSIX 单引号转义。 */
    private fun shellQuote(s: String): String {
        val sq = 39.toChar().toString()
        return sq + s.replace(sq, sq + "\\" + sq + sq) + sq
    }

    private fun safePid(p: Process): Int = try {
        val f = p.javaClass.getDeclaredField("pid")
        f.isAccessible = true
        f.getInt(p)
    } catch (e: Exception) { -1 }
}
