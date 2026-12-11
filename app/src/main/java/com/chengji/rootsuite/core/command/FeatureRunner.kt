package com.chengji.rootsuite.core.command

import com.chengji.rootsuite.core.shell.ExecRequest
import com.chengji.rootsuite.core.shell.ExecMode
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
}
