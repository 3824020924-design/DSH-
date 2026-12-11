package com.chengji.rootsuite.core.command

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogLevel { INFO, CMD, OUT, ERR, OK, WARN, BLOCK }

data class LogLine(
    val id: Long,
    val time: String,
    val level: LogLevel,
    val text: String,
)

/** 全局日志总线。任何页面执行的功能都会汇入这里，功能页底部的日志窗跟着滚动。 */
object LogBus {

    private const val MAX = 800
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private var counter = 0L

    private val _lines = MutableStateFlow<List<LogLine>>(emptyList())
    val lines: StateFlow<List<LogLine>> = _lines.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    fun info(text: String) = push(LogLevel.INFO, text)
    fun cmd(text: String) = push(LogLevel.CMD, text)
    fun out(text: String) = push(LogLevel.OUT, text)
    fun err(text: String) = push(LogLevel.ERR, text)
    fun ok(text: String) = push(LogLevel.OK, text)
    fun warn(text: String) = push(LogLevel.WARN, text)
    fun blocked(text: String) = push(LogLevel.BLOCK, text)

    fun setRunning(v: Boolean) { _running.value = v }

    fun push(level: LogLevel, text: String) {
        counter += 1
        val line = LogLine(counter, fmt.format(Date()), level, text)
        _lines.update { old ->
            val next = if (old.size >= MAX) old.drop(old.size - MAX + 1) else old
            next + line
        }
    }

    fun clear() { _lines.value = emptyList() }
}
