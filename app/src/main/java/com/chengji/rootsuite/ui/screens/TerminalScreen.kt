package com.chengji.rootsuite.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.LogBus
import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ExecRequest
import com.chengji.rootsuite.core.shell.ExecUser
import com.chengji.rootsuite.core.shell.ShellEngine
import com.chengji.rootsuite.core.shell.ShellEvent
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.LogConsole
import com.chengji.rootsuite.ui.subscreens.ProcessScreen
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
fun TerminalScreen() {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(ExecMode.PTY) }
    var running by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var showProcess by remember { mutableStateOf(false) }
    var ptyOk by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        ptyOk = ShellEngine.isPtyAvailable()
        if (!ptyOk && mode == ExecMode.PTY) mode = ExecMode.PIPE
    }

    fun submit(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty() || running) return
        LogBus.cmd("\$ " + trimmed)
        running = true
        job = scope.launch {
            ShellEngine.execute(
                ExecRequest(command = trimmed, mode = mode, user = ExecUser.ROOT)
            ).collect { ev ->
                when (ev) {
                    is ShellEvent.Started -> {
                        LogBus.info("  pid " + ev.pid)
                        if (ev.mode != mode) notice = "已自动降级为「" + ev.mode.label + "」"
                    }
                    is ShellEvent.Stdout -> LogBus.out(ev.text)
                    is ShellEvent.Stderr -> LogBus.err(ev.text)
                    is ShellEvent.Exited -> LogBus.ok("  ✓ exit " + ev.code)
                    is ShellEvent.Failed -> LogBus.err("  ! " + ev.message)
                    is ShellEvent.Warn -> LogBus.warn("  ⚠ " + ev.message)
                }
            }
            running = false
        }
    }

    if (showProcess) {
        ProcessScreen(onBack = { showProcess = false })
        return
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("交互终端", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = pal.surfaceHi.copy(alpha = 0.6f),
                    modifier = Modifier.size(34.dp),
                    onClick = { LogBus.clear() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Delete, contentDescription = "清屏", tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                    }
                }
            }
            Text("子线程执行 · 零卡顿", fontSize = 11.5.sp, color = pal.textSecondary)

            Spacer(Modifier.height(12.dp))

            // 执行模式选择：横排三选一，选中高亮
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExecMode.entries.forEach { m ->
                    val active = m == mode
                    val enabled = !(m == ExecMode.PTY && !ptyOk)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            active -> pal.accent
                            enabled -> pal.surfaceHi.copy(alpha = 0.5f)
                            else -> pal.surfaceHi.copy(alpha = 0.22f)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clickable(enabled = enabled && !running) { mode = m },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                m.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = when {
                                    active -> pal.background
                                    enabled -> pal.textSecondary
                                    else -> pal.textSecondary.copy(alpha = 0.4f)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(modifier = Modifier.weight(1f)) {
                LogConsole(
                    modifier = Modifier.fillMaxSize(),
                    height = 0.dp,
                )
            }

            Spacer(Modifier.height(10.dp))

            // 输入区
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("输入指令，回车发送…", fontSize = 12.5.sp, color = pal.textSecondary) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 13.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                        color = pal.textPrimary,
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = pal.accent,
                        unfocusedBorderColor = pal.textPrimary.copy(alpha = 0.12f),
                        focusedContainerColor = pal.surfaceHi.copy(alpha = 0.4f),
                        unfocusedContainerColor = pal.surfaceHi.copy(alpha = 0.3f),
                        cursorColor = pal.accent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        submit(input)
                        input = ""
                    }),
                )
                Surface(
                    shape = CircleShape,
                    color = if (running) pal.danger else pal.accent,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(enabled = !running) {
                            submit(input)
                            input = ""
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = pal.background,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = pal.warning.copy(alpha = 0.85f),
                    modifier = Modifier
                        .size(46.dp)
                        .clickable {
                            job?.cancel()
                            running = false
                            LogBus.warn("  ■ 已终止")
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Stop, contentDescription = "终止", tint = Color.Black, modifier = Modifier.size(17.dp))
                    }
                }
            }

            if (notice != null) {
                Spacer(Modifier.height(5.dp))
                Text(notice!!, fontSize = 10.5.sp, color = pal.warning)
            }

            Spacer(Modifier.height(10.dp))

            // 清屏
            Surface(
                shape = RoundedCornerShape(50),
                color = pal.surfaceHi.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clickable { LogBus.clear() },
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "清屏", tint = pal.textSecondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("清屏", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = pal.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            // 进程检测入口
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                clickable = true,
                onClick = { showProcess = true },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("进程检测", fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = pal.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("查看 SU 相关进程并终止", fontSize = 10.5.sp, color = pal.textSecondary)
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }
}
