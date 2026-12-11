package com.chengji.rootsuite.ui.subscreens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ExecRequest
import com.chengji.rootsuite.core.shell.ExecUser
import com.chengji.rootsuite.core.shell.ShellEngine
import com.chengji.rootsuite.core.shell.ShellEvent
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.theme.LocalGlass
import com.chengji.rootsuite.ui.theme.MonoStyle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class ProcInfo(
    val user: String,
    val pid: String,
    val ppid: String,
    val name: String,
    val cmdline: String,
)

@Composable
fun ProcessScreen(onBack: () -> Unit) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()
    var procs by remember { mutableStateOf<List<ProcInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var confirmKill by remember { mutableStateOf<ProcInfo?>(null) }
    var message by remember { mutableStateOf("") }

    fun load() {
        loading = true
        scope.launch {
            val collected = mutableListOf<ProcInfo>()
            ShellEngine.execute(
                ExecRequest(
                    command = "ps -A -o USER,PID,PPID,NAME 2>/dev/null | head -200",
                    mode = ExecMode.PIPE,
                    user = ExecUser.ROOT,
                )
            ).collect { ev ->
                if (ev is ShellEvent.Stdout) {
                    val parts = ev.text.trim().split(Regex("\\s+"))
                    if (parts.size >= 4 && parts[1].toLongOrNull() != null) {
                        collected += ProcInfo(parts[0], parts[1], parts[2], parts[3], "")
                    }
                }
            }
            procs = collected
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = pal.surfaceHi.copy(alpha = 0.55f),
                    modifier = Modifier.size(36.dp),
                    onClick = onBack,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "返回", tint = pal.textPrimary, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "系统进程 · " + procs.size,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = pal.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = pal.surfaceHi.copy(alpha = 0.55f),
                    modifier = Modifier.size(36.dp),
                    onClick = { load() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新", tint = pal.accent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (message.isNotBlank()) {
                Text(
                    message,
                    fontSize = 11.sp,
                    color = pal.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(procs.size) { idx ->
                    val p = procs[idx]
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                                    Spacer(Modifier.width(7.dp))
                                    RiskBadge(if (p.user == "root") "root" else p.user, if (p.user == "root") pal.warning else pal.accent)
                                }
                                Spacer(Modifier.height(5.dp))
                                Text("PID: " + p.pid + "  ·  PPID: " + p.ppid, style = MonoStyle, color = pal.textSecondary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = pal.danger.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .width(60.dp)
                                    .height(32.dp),
                                onClick = { confirmKill = p },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("终止", fontSize = 12.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }

    val target = confirmKill
    if (target != null) {
        AlertDialog(
            onDismissRequest = { confirmKill = null },
            title = { Text("终止进程") },
            text = {
                Text(
                    "即将向 PID " + target.pid + " (" + target.name + ") 发送 SIGTERM。\n\n" +
                        "注意：终止系统关键进程可能导致应用崩溃或系统异常。仅建议终止你自己启动的普通进程。"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmKill = null
                    scope.launch {
                        ShellEngine.execute(
                            ExecRequest(
                                command = "kill -TERM " + target.pid + " && echo sent",
                                mode = ExecMode.PIPE,
                                user = ExecUser.ROOT,
                            )
                        ).collect { ev ->
                            if (ev is ShellEvent.Stdout || ev is ShellEvent.Stderr) {
                                message = "已发送终止信号给 " + target.pid
                            }
                        }
                        load()
                    }
                }) { Text("确认终止") }
            },
            dismissButton = {
                TextButton(onClick = { confirmKill = null }) { Text("取消") }
            },
        )
    }
}
