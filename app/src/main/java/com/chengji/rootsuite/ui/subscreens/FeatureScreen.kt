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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.chengji.rootsuite.core.command.Catalog
import com.chengji.rootsuite.core.command.FeatureDef
import com.chengji.rootsuite.core.command.FeatureRunner
import com.chengji.rootsuite.core.command.LogBus
import com.chengji.rootsuite.core.command.Risk
import com.chengji.rootsuite.core.root.RootDetector
import com.chengji.rootsuite.core.root.RootStatus
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.LogConsole
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.theme.LocalGlass
import com.chengji.rootsuite.ui.theme.MonoStyle
import kotlinx.coroutines.launch

/**
 * 功能页。点卡片后打开的全新页面。
 * 上半部分是功能说明与风险提示，底部是执行按钮 + 实时日志。
 * 真机是临时 ROOT 时会额外醒目提示安全前提。
 */
@Composable
fun FeatureScreen(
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

    LaunchedEffect(Unit) { status = RootDetector.detect() }

    val doRun = {
        scope.launch {
            running = true
            LogBus.clear()
            FeatureRunner.run(feature)
            running = false
        }
    }

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // 顶栏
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(feature.title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (status.isTemporary) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text(
                                "⚠ 临时 ROOT · 越狱态",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.warning,
                            )
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "当前 Bootloader 锁定、Root 非持久。执行前请确认：命令只读优先、不写分区、不改启动配置。所有操作重启后可能需重新授权。",
                                fontSize = 11.sp,
                                color = pal.textSecondary,
                                lineHeight = 16.sp,
                            )
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("将执行的命令", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        feature.commands.forEach { c ->
                            Text(
                                c,
                                style = MonoStyle,
                                color = pal.accentAlt,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }

                if (feature.confirmText != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(13.dp)) {
                            Text("风险说明", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.warning)
                            Spacer(Modifier.height(5.dp))
                            Text(feature.confirmText, fontSize = 11.sp, color = pal.textSecondary, lineHeight = 16.sp)
                        }
                    }
                }

                LogConsole(height = 170.dp)

                Spacer(Modifier.height(6.dp))
            }

            // 底部执行条
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(tokens.corner * 0.7f),
                    color = pal.accent,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clickable(enabled = !running) {
                            if (feature.confirmText != null) showConfirm = true else doRun()
                        },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = pal.background, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (running) "执行中…" else "执行",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pal.background,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(tokens.corner * 0.7f),
                    color = pal.surfaceHi.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(46.dp)
                        .clickable { LogBus.clear() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Delete, contentDescription = "清空日志", tint = pal.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
            }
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
