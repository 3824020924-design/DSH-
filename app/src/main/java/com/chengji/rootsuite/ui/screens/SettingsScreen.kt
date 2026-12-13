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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import com.chengji.rootsuite.RootSuiteApp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.subscreens.AboutScreen
import com.chengji.rootsuite.ui.subscreens.ChangelogScreen
import com.chengji.rootsuite.ui.subscreens.PersonalizeScreen
import com.chengji.rootsuite.ui.theme.LocalGlass

private enum class SettingsRoute { ROOT, PERSONALIZE, ABOUT, CHANGELOG }

@Composable
fun SettingsScreen() {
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
                DownloadDirCard()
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
        "开发团队" to "YX Studio",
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
                    Text("YX Studio", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text("YX ROOT管理器 · v1.0.0", fontSize = 11.sp, color = pal.textSecondary)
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

/**
 * 下载目录。
 *
 * 只做输入 + 校验，不申请存储权限也不去建目录 —— 真正下载时才 mkdirs。
 * 留空就用默认路径，这是最容易解释的状态。
 */@Composable
private fun DownloadDirCard() {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val prefs = RootSuiteApp.instance.prefs
    val pv by prefs.personalization.collectAsState(initial = com.chengji.rootsuite.core.prefs.Personalization())
    val scope = rememberCoroutineScope()

    var expanded by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var msgOk by remember { mutableStateOf(false) }

    val defDir = (ctx.getExternalFilesDir("modules") ?: java.io.File(ctx.filesDir, "modules")).absolutePath
    val shown = pv.downloadDir.ifBlank { defDir }

    LaunchedEffect(pv.downloadDir) { text = pv.downloadDir }

    fun commit() {
        scope.launch {
            val t = text.trim()
            when {
                t.isNotEmpty() && !t.startsWith("/") -> { msg = "要写绝对路径，以 / 开头"; msgOk = false }
                else -> {
                    prefs.updatePersonalization { it.copy(downloadDir = t) }
                    msg = if (t.isEmpty()) "已恢复默认目录" else "已保存"
                    msgOk = true
                    expanded = false
                }
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 收起态：一行标题 + 当前路径摘要 + 展开箭头
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded; msg = null },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("下载目录", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        shown,
                        fontSize = 10.sp,
                        color = pal.textSecondary,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Text(
                    if (expanded) "收起" else "修改",
                    fontSize = 11.sp,
                    color = pal.accent,
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
                    androidx.compose.animation.expandVertically(androidx.compose.animation.core.tween(180)),
                exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) +
                    androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.tween(160)),
            ) {
                Column {
                    Spacer(Modifier.height(11.dp))
                    Text(
                        "模块仓库下载到哪里。留空用默认目录（应用专属，不需要存储权限）",
                        fontSize = 10.5.sp,
                        color = pal.textSecondary,
                        lineHeight = 15.sp,
                    )
                    Spacer(Modifier.height(9.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it; msg = null },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(defDir, fontSize = 10.sp, color = pal.textSecondary.copy(alpha = 0.7f)) },
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 11.5.sp,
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { commit() }),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pal.accent,
                            modifier = Modifier.height(34.dp).clickable { commit() },
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text("确定", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = pal.background)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = pal.surfaceHi.copy(alpha = 0.5f),
                            modifier = Modifier.height(34.dp).clickable {
                                text = ""
                                scope.launch {
                                    prefs.updatePersonalization { it.copy(downloadDir = "") }
                                    msg = "已恢复默认目录"
                                    msgOk = true
                                    expanded = false
                                }
                            },
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                Text("默认", fontSize = 12.sp, color = pal.textSecondary)
                            }
                        }
                    }
                    if (msg != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(msg!!, fontSize = 10.5.sp, color = if (msgOk) pal.success else pal.danger)
                    }
                }
            }

            if (!expanded && msg != null) {
                Spacer(Modifier.height(6.dp))
                Text(msg!!, fontSize = 10.5.sp, color = if (msgOk) pal.success else pal.danger)
            }
        }
    }
}
