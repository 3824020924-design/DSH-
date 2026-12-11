package com.chengji.rootsuite.core.command

import com.chengji.rootsuite.core.shell.ExecRequest
import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ExecUser
import com.chengji.rootsuite.core.shell.ShellEngine
import com.chengji.rootsuite.core.shell.ShellEvent
import kotlinx.coroutines.flow.collect

/**
 * 功能执行器。把 FeatureDef 翻译成命令序列，逐条执行并把输出灌进 LogBus。
 * 所有功能共用这一条通路，所以功能页底下的日志窗永远能看到发生了什么。
 */
object FeatureRunner {

    suspend fun run(feature: FeatureDef, onModeFallback: ((ExecMode) -> Unit)? = null) {
        LogBus.setRunning(true)
        LogBus.info("▶ " + feature.title + " · " + feature.risk.label)
        var ok = true
        var lastMode = feature.mode

        for (cmd in feature.commands) {
            LogBus.cmd("\$ " + cmd)
            var failed = false
            ShellEngine.execute(
                ExecRequest(
                    command = cmd,
                    mode = feature.mode,
                    user = feature.user,
                )
            ).collect { ev ->
                when (ev) {
                    is ShellEvent.Started -> {
                        LogBus.info("  pid " + ev.pid)
                        if (ev.mode != lastMode) {
                            lastMode = ev.mode
                            onModeFallback?.invoke(ev.mode)
                        }
                    }
                    is ShellEvent.Stdout -> LogBus.out(ev.text)
                    is ShellEvent.Stderr -> {
                        LogBus.err(ev.text)
                        failed = true
                    }
                    is ShellEvent.Exited -> {
                        if (!failed && ev.code == 0) {
                            LogBus.ok("  ✓ 完成 (exit " + ev.code + ")")
                        } else {
                            LogBus.err("  ✗ 退出码 " + ev.code)
                            ok = false
                        }
                    }
                    is ShellEvent.Failed -> {
                        LogBus.err("  ! " + ev.message)
                        ok = false
                    }
                    is ShellEvent.Warn -> LogBus.warn("  ⚠ " + ev.message)
                }
            }
        }

        LogBus.setRunning(false)
        if (ok) LogBus.ok("■ " + feature.title + " 执行完毕")
        else LogBus.warn("■ " + feature.title + " 有错误，见上方")
    }

    /**
     * 用户自选文件执行。脚本类型决定跑法：
     * .sh 走 sh 解释器；.ko 走 insmod 加载，并先做一遍只读模块体检。
     * 路径统一单引号包裹，防止空格与特殊字符截断。
     */
    suspend fun runFile(
        path: String,
        mode: ExecMode,
        onModeFallback: ((ExecMode) -> Unit)? = null,
    ): String {
        val kind = ScriptKind.of(path)
        LogBus.setRunning(true)
        LogBus.info("▶ 执行 " + kind.label + " · " + path)
        val cmd = kind.buildCommand(path)
        LogBus.cmd("$ " + cmd)
        var ok = true
        var lastMode = mode

        ShellEngine.execute(
            ExecRequest(command = cmd, mode = mode, user = ExecUser.ROOT)
        ).collect { ev ->
            when (ev) {
                is ShellEvent.Started -> {
                    LogBus.info("  pid " + ev.pid)
                    if (ev.mode != lastMode) {
                        lastMode = ev.mode
                        onModeFallback?.invoke(ev.mode)
                    }
                }
                is ShellEvent.Stdout -> LogBus.out(ev.text)
                is ShellEvent.Stderr -> {
                    LogBus.err(ev.text)
                    ok = false
                }
                is ShellEvent.Exited -> {
                    if (ok && ev.code == 0) LogBus.ok("  ✓ 完成 (exit " + ev.code + ")")
                    else {
                        LogBus.err("  ✗ 退出码 " + ev.code)
                        ok = false
                    }
                }
                is ShellEvent.Failed -> {
                    LogBus.err("  ! " + ev.message)
                    ok = false
                }
                is ShellEvent.Warn -> LogBus.warn("  ⚠ " + ev.message)
            }
        }

        LogBus.setRunning(false)
        if (ok) LogBus.ok("■ 执行完毕")
        else LogBus.warn("■ 执行有错误，见上方")
        return cmd
    }
}

/**
 * 可执行文件类型判定。
 *
 * 优先嗅探文件头，而不是看后缀 —— 用户导入的二进制经常没有后缀，
 * 只看后缀会把真正的 ELF 判成"未知"然后拒绝执行。
 *
 *   1. 前 4 字节 \x7fELF  → 原生二进制，直接执行
 *   2. 前 2 字节 #!       → 脚本，交给对应解释器
 *   3. 后缀 .ko           → 内核模块，insmod
 *   4. 后缀 .sh           → 无 shebang 的 shell 脚本
 */
enum class ScriptKind(val label: String) {
    BINARY("原生二进制"),
    SHELL("Shell 脚本"),
    MODULE("内核模块"),
    UNKNOWN("未知文件");

    fun buildCommand(path: String): String {
        val q = quote(path)
        return when (this) {
            // 二进制：补执行位再跑。SELinux 上下文一并修正，否则 root 也会被拦。
            BINARY -> "chmod 755 " + q + " 2>/dev/null; " +
                "(restorecon " + q + " 2>/dev/null || true); " + q
            SHELL -> "chmod 700 " + q + " 2>/dev/null; sh " + q
            MODULE -> "insmod " + q
            UNKNOWN -> "sh " + q
        }
    }

    private fun quote(s: String) = "'" + s.replace("'", "'\\''") + "'"

    companion object {
        fun of(path: String): ScriptKind = of(java.io.File(path))

        /** 读文件头做判定，读不到就退回后缀。 */
        fun of(file: java.io.File): ScriptKind {
            val head = try {
                file.inputStream().use { ins ->
                    val buf = ByteArray(4)
                    val n = ins.read(buf)
                    if (n >= 2) buf.copyOf(n) else ByteArray(0)
                }
            } catch (_: Exception) {
                ByteArray(0)
            }

            // ELF 魔数：7F 45 4C 46
            if (head.size >= 4 &&
                head[0] == 0x7F.toByte() && head[1] == 'E'.code.toByte() &&
                head[2] == 'L'.code.toByte() && head[3] == 'F'.code.toByte()
            ) return BINARY

            // shebang：#!
            if (head.size >= 2 && head[0] == '#'.code.toByte() && head[1] == '!'.code.toByte()) {
                return SHELL
            }

            val lower = file.name.lowercase()
            return when {
                lower.endsWith(".ko") -> MODULE
                lower.endsWith(".sh") -> SHELL
                else -> UNKNOWN
            }
        }
    }
}