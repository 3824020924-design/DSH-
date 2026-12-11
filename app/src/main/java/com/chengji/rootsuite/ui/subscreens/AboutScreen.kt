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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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

/** 可收缩卡片。默认收缩，点标题展开。对应卡片模版1 → 模版2 的形态。 */
@Composable
fun ExpandableCard(
    title: String,
    collapsedHint: String,
    expandedHint: String = "点击收起",
    content: @Composable () -> Unit,
) {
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
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (expanded) expandedHint else collapsedHint,
                        fontSize = 11.sp,
                        color = pal.textSecondary,
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180)),
            ) {
                Column(modifier = Modifier.padding(top = 13.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val pal = LocalGlass.current.palette

    GlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            BackHeader(title = "关于应用", subtitle = "版本 / 功能 / 免责协议", onBack = onBack)

            LazyColumn(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                item {
                    ExpandableCard(
                        title = "版本信息",
                        collapsedHint = "v1.0.0 · 点击展开",
                    ) {
                        BulletText("应用名称：澄极 ROOT")
                        BulletText("版本号：1.0.0")
                        BulletText("适配：Android 13 ~ 17（minSdk 33 / targetSdk 35）")
                        BulletText("架构：arm64-v8a")
                        BulletText("开发：澄极工作室 · 一只凑亦安")
                    }
                }
                item {
                    ExpandableCard(
                        title = "功能一览",
                        collapsedHint = "5 大类 · 点击展开",
                    ) {
                        BulletText("主页：权限检测、设备信息、快捷入口、基础功能")
                        BulletText("临时：临时 ROOT 环境下的只读检测工具")
                        BulletText("永久：持久 ROOT 环境的模块与管理检查")
                        BulletText("终端：三模式命令执行 + 进程检测")
                        BulletText("设置：个性化、更新日志、关于")
                    }
                }
                item {
                    ExpandableCard(
                        title = "安全设计",
                        collapsedHint = "只读优先 · 点击展开",
                    ) {
                        BulletText("所有功能默认只读，改动类操作需二次确认")
                        BulletText("不写分区、不修改启动引导、不做永久 permissive")
                        BulletText("SELinux 切换仅运行时生效，重启自动还原")
                        BulletText("不提供伪造设备标识、清除风控痕迹、隐藏 SU 的功能")
                    }
                }
                item {
                    ExpandableCard(
                        title = "免责协议",
                        collapsedHint = "使用前请阅读 · 点击展开",
                    ) {
                        BulletText("本应用是本地 ROOT 环境管理工具，不提供任何提权、破解或绕过检测的能力。")
                        BulletText("所有操作受设备实际 ROOT 状态约束。使用者需自行确认命令含义与后果。")
                        BulletText("因使用本应用导致的数据丢失、系统异常、保修失效或账号封禁，开发者不承担责任。")
                        BulletText("在临时 ROOT + 锁 BL 的设备上，不当操作可能导致无法开机，且无法通过 normal 方式恢复。")
                        BulletText("继续使用即视为已阅读并同意以上条款。")
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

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
                item {
                    ExpandableCard(
                        title = "v1.0.0",
                        collapsedHint = "新增 12 项 · 修复 0 项 · 点击展开",
                    ) {
                        BulletText("五页结构：主页 / 临时 / 永久 / 终端 / 设置")
                        BulletText("液态玻璃全局主题，支持四套配色")
                        BulletText("个性化页实时预览，调整即时生效")
                        BulletText("权限检测卡片，识别 ROOT 形态与 BL 状态")
                        BulletText("终端三模式：伪终端 / pipeso / 管道")
                        BulletText("进程检测页，支持只读列举与终止")
                        BulletText("更新日志收缩卡片，点击展开详情")
                    }
                }
                item { Spacer(Modifier.height(90.dp)) }
            }
        }
    }
}

@Composable
private fun BackHeader(title: String, subtitle: String, onBack: () -> Unit) {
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

@Composable
private fun BulletText(text: String) {
    val pal = LocalGlass.current.palette
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text("·", fontSize = 12.5.sp, color = pal.accent)
        Spacer(Modifier.width(8.dp))
        Text(text, fontSize = 12.sp, color = pal.textSecondary, lineHeight = 17.sp)
    }
}
