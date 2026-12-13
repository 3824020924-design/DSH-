package com.chengji.rootsuite.ui.subscreens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.command.Catalog
import com.chengji.rootsuite.core.command.FeatureRunner
import com.chengji.rootsuite.core.command.LogBus
import com.chengji.rootsuite.core.command.Risk
import com.chengji.rootsuite.core.prefs.PrefsRepository
import com.chengji.rootsuite.core.root.RootDetector
import com.chengji.rootsuite.core.root.RootStatus
import com.chengji.rootsuite.core.shell.ExecMode
import com.chengji.rootsuite.core.shell.ShellEngine
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.LogConsole
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 功能页。点功能卡片后打开的全新页面。
 *
 * 布局：
 *   左上角  功能名称 + 风险徽标
 *   中上部  功能模式选择 + 启动 / 终止
 *   中部    终端窗口（占满剩余空间）
 *   最下面  清屏
 */
@Composable
fun FeatureDetailScreen(
    featureId: String,
    onBack: () -> Unit,
) {
    val feature = Catalog.byId(featureId) ?: run {
        onBack()
        return
    }
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf(RootStatus()) }
    var showConfirm by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var mode by remember { mutableStateOf(feature.mode) }
    var ptyOk by remember { mutableStateOf(true) }
    var notice by remember { mutableStateOf<String?>(null) }
    var manual by remember { mutableStateOf("") }

    val appCtx = LocalContext.current.applicationContext
    val prefs = remember(appCtx) { PrefsRepository(appCtx) }

    LaunchedEffect(Unit) {
        status = RootDetector.detect()
        ptyOk = ShellEngine.isPtyAvailable()
        // 恢复上次选择的模式，切页不丢
        val pv = prefs.personalization.first()
        val restored = ExecMode.entries.firstOrNull { it.name == pv.featureMode }
        mode = when {
            restored != null && !(restored == ExecMode.PTY && !ptyOk) -> restored
            !ptyOk && mode == ExecMode.PTY -> ExecMode.PIPE
            else -> mode
        }
    }

    fun pickMode(m: ExecMode) {
        mode = m
        scope.launch { prefs.setFeatureMode(m.name) }
    }

    val doRun = {
        scope.launch {
            running = true
            LogBus.clear()
            notice = null
            job = launch {
                FeatureRunner.run(feature.copy(mode = mode, commands = feature.commands)) { actual ->
                    if (actual != mode) {
                        notice = "已自动降级为「" + actual.label + "」（系统无 script）"
                        val fell = actual.name
                        scope.launch { prefs.setFeatureMode(fell) }
                    }
                }
                running = false
            }
            job?.join()
            running = false
        }
    }

    val doStop = {
        job?.cancel()
        running = false
        LogBus.warn("  ■ 已终止")
    }

    /** 手动敲一条命令，走同一个执行器，输出进本页终端。 */
    val doManual = {
        val cmd = manual.trim()
        if (cmd.isEmpty()) {
            LogBus.warn("请输入指令")
        } else {
            manual = ""
            LogBus.cmd("$ " + cmd)
            scope.launch {
                running = true
                job = launch {
                    FeatureRunner.run(
                        feature.copy(commands = listOf(cmd)),
                    ) { actual ->
                        if (actual != mode) {
                            notice = "已自动降级为「" + actual.label + "」"
                            val fell = actual.name
                            scope.launch { prefs.setFeatureMode(fell) }
                        }
                    }
                    running = false
                }
                job?.join()
                running = false
            }
        }
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
        ) {
            // ── 左上角：功能名称 ──
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(feature.title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text(feature.subtitle, fontSize = 11.sp, color = pal.textSecondary)
                }
                RiskBadge(
                    feature.risk.label,
                    when (feature.risk) {
                        Risk.SAFE -> pal.success
                        Risk.READONLY -> pal.accent
                        Risk.CAUTION -> pal.warning
                        Risk.DANGEROUS -> pal.danger
                    },
                )
            }

            Spacer(Modifier.height(8.dp))
            FeatureDivider("执行模式")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            .height(32.dp)
                            .clickable(enabled = enabled && !running) { pickMode(m) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                m.label,
                                fontSize = 11.5.sp,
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

            Spacer(Modifier.height(7.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Surface(
                    shape = RoundedCornerShape(tokens.corner * 0.6f),
                    color = if (running) pal.surfaceHi.copy(alpha = 0.45f) else pal.accent,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clickable(enabled = !running) {
                            if (feature.confirmText != null) showConfirm = true else doRun()
                        },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null,
                            tint = if (running) pal.textSecondary else pal.background,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (running) "执行中…" else "启动", fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (running) pal.textSecondary else pal.background)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(tokens.corner * 0.6f),
                    color = pal.warning.copy(alpha = if (running) 0.9f else 0.4f),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clickable(enabled = running) { doStop() },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null,
                            tint = if (running) Color.Black else pal.textSecondary,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("终止", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold,
                            color = if (running) Color.Black else pal.textSecondary)
                    }
                }
            }

            if (notice != null) {
                Spacer(Modifier.height(6.dp))
                Text(notice!!, fontSize = 10.5.sp, color = pal.warning)
            }

            if (status.isTemporary) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "⚠ 越狱态（BL 锁定）：建议只读优先。写操作重启后不保留，" +
                        "失败可能无法回退；本页面的功能本身不写系统分区。",
                    fontSize = 10.5.sp,
                    color = pal.warning,
                    lineHeight = 15.sp,
                )
            }

            Spacer(Modifier.height(8.dp))
            FeatureDivider("输出")

            // ── 中部：终端 ──
            Box(modifier = Modifier.weight(1f)) {
                LogConsole(modifier = Modifier.fillMaxSize(), height = 0.dp)
            }

            Spacer(Modifier.height(8.dp))
            FeatureDivider("手动指令")

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = manual,
                    onValueChange = { manual = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("输入指令，回车执行…", fontSize = 11.5.sp, color = pal.textSecondary) },
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 12.sp,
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
                    keyboardActions = KeyboardActions(onSend = { doManual() }),
                )
                Surface(
                    shape = CircleShape,
                    color = pal.accent,
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { doManual() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "发送",
                            tint = pal.background, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ── 最下面：清屏 ──
            Surface(
                shape = RoundedCornerShape(tokens.corner * 0.6f),
                color = pal.surfaceHi.copy(alpha = 0.6f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable { LogBus.clear() },
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "清屏", tint = pal.textSecondary, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("清屏", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = pal.textSecondary)
                }
            }
            Spacer(Modifier.height(96.dp))
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("确认执行") },
            text = { Text(feature.confirmText.orEmpty()) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    doRun()
                }) { Text("确认") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("取消") }
            },
        )
    }
}

/** 功能页分组分割线，间距收紧。 */
@Composable
private fun FeatureDivider(title: String) {
    val pal = LocalGlass.current.palette
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 1.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f).height(1.dp).background(pal.textPrimary.copy(alpha = 0.10f)))
        Text(
            title,
            modifier = Modifier.padding(horizontal = 9.dp),
            fontSize = 10.5.sp,
            color = pal.textSecondary.copy(alpha = 0.8f),
            letterSpacing = 0.5.sp,
        )
        Box(modifier = Modifier.weight(1f).height(1.dp).background(pal.textPrimary.copy(alpha = 0.10f)))
    }
}