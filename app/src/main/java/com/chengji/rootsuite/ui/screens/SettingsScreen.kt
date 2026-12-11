package com.chengji.rootsuite.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.core.prefs.Personalization
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.subscreens.AboutScreen
import com.chengji.rootsuite.ui.subscreens.ChangelogScreen
import com.chengji.rootsuite.ui.subscreens.PersonalizeScreen
import com.chengji.rootsuite.ui.theme.LocalGlass

private enum class SettingsRoute { ROOT, PERSONALIZE, ABOUT, CHANGELOG }

@Composable
fun SettingsScreen(personalization: Personalization) {
    var route by remember { mutableStateOf(SettingsRoute.ROOT) }

    when (route) {
        SettingsRoute.PERSONALIZE -> {
            PersonalizeScreen(onBack = { route = SettingsRoute.ROOT })
            return
        }
        SettingsRoute.ABOUT -> {
            AboutScreen(onBack = { route = SettingsRoute.ROOT })
            return
        }
        SettingsRoute.CHANGELOG -> {
            ChangelogScreen(onBack = { route = SettingsRoute.ROOT })
            return
        }
        else -> Unit
    }

    val tokens = LocalGlass.current
    val pal = tokens.palette

    GlassBackdrop {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("设置", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
            }

            item { DeveloperCard() }

            item {
                SettingsRow(
                    icon = Icons.Rounded.Palette,
                    title = "个性化",
                    subtitle = "主题 / 玻璃质感 / 圆角 / 字号",
                    onClick = { route = SettingsRoute.PERSONALIZE },
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Rounded.History,
                    title = "更新日志",
                    subtitle = "版本变更记录",
                    onClick = { route = SettingsRoute.CHANGELOG },
                )
            }
            item {
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = "关于应用",
                    subtitle = "版本 / 功能 / 免责协议",
                    onClick = { route = SettingsRoute.ABOUT },
                )
            }

            item { Spacer(Modifier.height(100.dp)) }
        }
    }
}

@Composable
private fun DeveloperCard() {
    val pal = LocalGlass.current.palette
    val rows = listOf(
        "开发者" to "一只凑亦安",
        "开发团队" to "澄极工作室",
        "贡献" to "无",
        "反馈邮箱" to "3393897867@qq.com",
    )
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(pal.accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("澄", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = pal.accent)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("澄极工作室", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text("澄极 ROOT · v1.0.0", fontSize = 11.sp, color = pal.textSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))
            rows.forEach { (k, v) ->
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(k, fontSize = 12.sp, color = pal.textSecondary, modifier = Modifier.width(72.dp))
                    Text(v, fontSize = 12.sp, color = pal.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    GlassCard(modifier = Modifier.fillMaxWidth(), clickable = true, onClick = onClick) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(pal.accent.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = pal.accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = pal.textPrimary)
                Text(subtitle, fontSize = 11.sp, color = pal.textSecondary)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = pal.textSecondary, modifier = Modifier.size(18.dp))
        }
    }
}
