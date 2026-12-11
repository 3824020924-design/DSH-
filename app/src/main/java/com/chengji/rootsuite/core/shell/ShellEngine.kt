package com.chengji.rootsuite.core.shell

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 命令执行引擎。三种模式统一对外暴露为 ShellEvent 流。
 *
 * stdout / stderr 用两条独立线程并发读取，避免管道写满导致的死锁。
 */
object ShellEngine {

    private const val MAX_RUNTIME_SEC = 300L

    fun execute(req: ExecRequest): Flow<ShellEvent> = callbackFlow {
        val userBin = if (req.user == ExecUser.ROOT) "su" else "sh"

        val builder = ProcessBuilder()
        when (req.mode) {
            ExecMode.PTY -> builder.command(
                userBin, "-c", "script -qfec " + quote(req.command) + " /dev/null"
            )
            ExecMode.PIPESO, ExecMode.PIPE -> builder.command(userBin, "-c", req.command)
        }
        builder.redirectErrorStream(false)
        if (req.cwd != null) builder.directory(java.io.File(req.cwd))
        if (req.env.isNotEmpty()) builder.environment().putAll(req.env)

        val process = try {
            builder.start()
        } catch (e: Exception) {
            trySend(ShellEvent.Failed(e.message ?: "启动失败"))
            close()
            awaitClose { }
            return@callbackFlow
        }

        val pid = safePid(process)
        trySend(ShellEvent.Started(pid))

        val cancelled = AtomicBoolean(false)

        val outThread = Thread {
            pump(process.inputStream.bufferedReader(), cancelled) { text ->
                trySend(ShellEvent.Stdout(text))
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
                }
                cancelled.set(true)
                Thread.sleep(60)
                trySend(ShellEvent.Exited(if (done) process.exitValue() else -9))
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

    private fun quote(s: String): String = "\"" + s.replace("\"", "\\\"") + "\""

    private fun safePid(p: Process): Int = try {
        val f = p.javaClass.getDeclaredField("pid")
        f.isAccessible = true
        f.getInt(p)
    } catch (e: Exception) {
        -1
    }
}
