package com.chengji.rootsuite.ui.subscreens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.theme.LocalGlass

/** 一条改动。type 决定前面小圆点的颜色。 */
private data class Change(val type: ChangeType, val text: String)
private enum class ChangeType { ADD, FIX, OPT }

/** 一个版本的完整记录。 */
private data class Release(
    val version: String,
    val date: String,
    val changes: List<Change>,
) {
    val addCount get() = changes.count { it.type == ChangeType.ADD }
    val fixCount get() = changes.count { it.type == ChangeType.FIX }
    val optCount get() = changes.count { it.type == ChangeType.OPT }

    /** 收起态的一句话摘要，对应卡片模版1。 */
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (addCount > 0) parts += "新增 " + addCount + " 项"
        if (fixCount > 0) parts += "修复 " + fixCount + " 项"
        if (optCount > 0) parts += "优化 " + optCount + " 项"
        return parts.joinToString(" · ")
    }
}

private val RELEASES = listOf(
    Release(
        version = "v1.0.0",
        date = "2026-12-12",
        changes = listOf(
            Change(ChangeType.FIX, "伪终端模式因系统缺少 script 命令而全部报退出码 127"),
            Change(ChangeType.FIX, "命令执行成功却显示退出码异常，退出码改为哨兵回传"),
            Change(ChangeType.ADD, "伪终端环境自动探测：优先 utils-linux script，退回 KernelSU/Magisk 的 busybox"),
            Change(ChangeType.ADD, "探测不到伪终端时自动降级为管道模式，并在界面明确提示，不再静默失败"),
            Change(ChangeType.OPT, "功能页布局重排：左上功能名 / 中上模式与启停 / 中部终端 / 底部清屏"),
            Change(ChangeType.OPT, "功能页与终端页共用一套终端组件，执行不再需要跳到终端页看结果"),
            Change(ChangeType.ADD, "终端页新增独立清屏按钮"),
            Change(ChangeType.ADD, "模式不可用时按钮置灰，避免误点"),
            Change(ChangeType.ADD, "个性化新增页面背景自定义：渐变色 / 本地图片，可选遮罩浓度"),
            Change(ChangeType.ADD, "首次启动弹出完整免责协议，同意后写入本地，仅一次"),
            Change(ChangeType.ADD, "每次启动弹出更新公告"),
            Change(ChangeType.OPT, "更新日志卡片收起时显示新增 / 修复 / 优化统计"),
            Change(ChangeType.ADD, "应用更名为 YX ROOT管理器"),
            Change(ChangeType.OPT, "切页与按压反馈统一走 graphicsLayer，降低绘制开销"),
        ),
    ),
)

@Composable
fun ChangelogScreen(onBack: () -> Unit) {
    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            BackHeader(title = "更新日志", subtitle = "版本变更记录", onBack = onBack)

            LazyColumn(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                items(RELEASES.size) { idx ->
                    val r = RELEASES[idx]
                    ReleaseCard(r)
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

@Composable
private fun ReleaseCard(release: Release) {
    val pal = LocalGlass.current.palette
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(release.version, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                        Spacer(Modifier.width(9.dp))
                        Text(release.date, fontSize = 10.sp, color = pal.textSecondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    // 收起态摘要 / 展开态提示
                    if (expanded) {
                        Text("点击收起", fontSize = 11.sp, color = pal.textSecondary)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (release.addCount > 0) CountChip("新增 " + release.addCount, pal.success)
                            if (release.fixCount > 0) CountChip("修复 " + release.fixCount, pal.accent)
                            if (release.optCount > 0) CountChip("优化 " + release.optCount, pal.warning)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
            ) {
                Column(modifier = Modifier.padding(top = 13.dp)) {
                    release.changes.forEach { c ->
                        ChangeRow(c)
                    }
                }
            }
        }
    }
}

@Composable
private fun CountChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}

@Composable
private fun ChangeRow(change: Change) {
    val pal = LocalGlass.current.palette
    val (label, color) = when (change.type) {
        ChangeType.ADD -> "新增" to pal.success
        ChangeType.FIX -> "修复" to pal.accent
        ChangeType.OPT -> "优化" to pal.warning
    }
    Row(modifier = Modifier.padding(vertical = 3.5.dp)) {
        Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.13f)) {
            Text(label, modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                fontSize = 9.sp, color = color)
        }
        Spacer(Modifier.width(8.dp))
        Text(change.text, fontSize = 11.5.sp, color = pal.textSecondary, lineHeight = 17.sp)
    }
}

@Composable
internal fun BackHeader(title: String, subtitle: String, onBack: () -> Unit) {
    val pal = LocalGlass.current.palette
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
        Column {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
            Text(subtitle, fontSize = 11.sp, color = pal.textSecondary)
        }
    }
}
