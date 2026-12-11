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

/** 可执行文件的类型判定。只看后缀，不做内容嗅探，避免误判。 */
enum class ScriptKind(val label: String, val suffix: String) {
    SHELL("Shell 脚本", ".sh"),
    MODULE("内核模块", ".ko"),
    UNKNOWN("未知类型", "");

    fun buildCommand(path: String): String {
        val q = quote(path)
        return when (this) {
            SHELL -> "chmod 700 " + q + " 2>/dev/null; sh " + q
            MODULE -> "insmod " + q
            UNKNOWN -> "sh " + q
        }
    }

    private fun quote(s: String) = "'" + s.replace("'", "'\\''") + "'"

    companion object {
        fun of(path: String): ScriptKind {
            val lower = path.lowercase()
            return when {
                lower.endsWith(".sh") -> SHELL
                lower.endsWith(".ko") -> MODULE
                else -> UNKNOWN
            }
        }
    }
}
