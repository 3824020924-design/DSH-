package com.chengji.rootsuite.core.command

/**
 * 跨页投递待执行命令。
 *
 * 场景：主页点 "SE 状态" → 切到终端页 → 终端页自己取走并执行。
 * 用单槽位而不是队列，后写的覆盖先写的，避免堆积一堆过时命令。
 */
object PendingCommand {
    @Volatile
    private var slot: String? = null

    fun set(command: String) {
        slot = command
    }

    /** 取走并清空，只给一个人。 */
    fun take(): String? {
        val v = slot
        slot = null
        return v
    }
}
