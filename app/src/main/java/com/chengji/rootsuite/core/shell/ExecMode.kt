package com.chengji.rootsuite.core.shell

/** 命令执行模式。 */
enum class ExecMode(val label: String, val hint: String) {
    PTY("伪终端", "开一个伪终端执行，支持交互"),
    PIPESO("pipeso", "管道 + stdin，可喂输入"),
    PIPE("管道", "纯管道，最轻量"),
}

/** 执行身份。 */
enum class ExecUser(val label: String) {
    ROOT("root"),
    SHELL("shell"),
}

data class ExecRequest(
    val command: String,
    val mode: ExecMode = ExecMode.PTY,
    val user: ExecUser = ExecUser.ROOT,
    val cwd: String? = null,
    val env: Map<String, String> = emptyMap(),
    /** 额外参数，PTY 模式用它传从设备路径等 */
    val extra: Map<String, String> = emptyMap(),
)

sealed class ShellEvent {
    /** mode 是实际使用的模式，可能因环境降级而与请求不同。 */
    data class Started(val pid: Int, val mode: ExecMode) : ShellEvent()
    data class Stdout(val text: String) : ShellEvent()
    data class Stderr(val text: String) : ShellEvent()
    data class Exited(val code: Int) : ShellEvent()
    data class Failed(val message: String) : ShellEvent()
    data class Warn(val message: String) : ShellEvent()
}
