package com.chengji.rootsuite.ui.subscreens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.RootSuiteApp
import com.chengji.rootsuite.core.prefs.Personalization
import com.chengji.rootsuite.ui.components.GlassBackdrop
import com.chengji.rootsuite.ui.components.GlassCard
import com.chengji.rootsuite.ui.components.RiskBadge
import com.chengji.rootsuite.ui.nav.NavAnim
import com.chengji.rootsuite.ui.nav.NavSpeed
import com.chengji.rootsuite.ui.theme.AllThemes
import com.chengji.rootsuite.ui.theme.LocalGlass
import com.chengji.rootsuite.ui.theme.themeById
import kotlinx.coroutines.launch

@Composable
fun PersonalizeScreen(onBack: () -> Unit) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val prefs = RootSuiteApp.instance.prefs
    val scope = rememberCoroutineScope()
    val current by prefs.personalization.collectAsState(initial = Personalization())

    fun apply(block: (Personalization) -> Personalization) {
        scope.launch { prefs.updatePersonalization(block) }
    }

    // 系统文件选择器：把选中图片复制到应用私有目录，避免原文件被删后失效
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val dest = com.chengji.rootsuite.core.prefs.copyBgImage(ctx, uri)
        if (dest != null) {
            apply { it.copy(bgType = "image", bgImagePath = dest) }
        }
    }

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
                Column {
                    Text("个性化", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = pal.textPrimary)
                    Text("调整即时生效于所有页面", fontSize = 11.sp, color = pal.textSecondary)
                }
            }

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                // 实时预览卡
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("实时预览", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                            Spacer(Modifier.width(8.dp))
                            RiskBadge("预览", pal.accent)
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .background(pal.glassTint.copy(alpha = current.cardOpacity), RoundedCornerShape(current.cornerRadius.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                themeById(current.themeId).name + " · 圆角 " + current.cornerRadius.toInt() + "dp",
                                fontSize = 12.sp,
                                color = pal.textPrimary,
                            )
                        }
                    }
                }

                // 主题
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Text("主题配色", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            AllThemes.forEach { t ->
                                val active = t.id == current.themeId
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { apply { it.copy(themeId = t.id) } },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(t.accent, CircleShape),
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        t.name,
                                        fontSize = 10.5.sp,
                                        color = if (active) t.accent else pal.textSecondary,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }

                // 背景自定义
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Text("页面背景", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            listOf("gradient" to "渐变色", "image" to "自定义图片").forEach { (type, label) ->
                                val active = current.bgType == type
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) pal.accent else pal.surfaceHi.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clickable {
                                            apply { it.copy(bgType = type) }
                                        },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(label, fontSize = 12.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (active) pal.background else pal.textSecondary)
                                    }
                                }
                            }
                        }
                        if (current.bgType == "image") {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = pal.accent.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .clickable { picker.launch("image/*") },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (current.bgImagePath.isEmpty()) "选择本地图片" else "已选择 · 点击更换",
                                        fontSize = 12.sp, fontWeight = FontWeight.Medium, color = pal.accent,
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            SliderCard("背景遮罩", current.bgDim, showValue = { (it * 100).toInt().toString() + "%" }) { v ->
                                apply { it.copy(bgDim = v) }
                            }
                        }
                    }
                }

                SliderCard("玻璃强度", current.glassStrength) { v ->
                    apply { it.copy(glassStrength = v) }
                }
                SliderCard("模糊半径", current.blurRadius / 60f, showValue = { (it * 60f).toInt().toString() + "dp" }) { v ->
                    apply { it.copy(blurRadius = v * 60f) }
                }
                SliderCard("卡片圆角", current.cornerRadius / 40f, showValue = { (it * 40f).toInt().toString() + "dp" }) { v ->
                    apply { it.copy(cornerRadius = v * 40f) }
                }
                SliderCard("卡片透明度", current.cardOpacity, showValue = { (it * 100).toInt().toString() + "%" }) { v ->
                    apply { it.copy(cardOpacity = v) }
                }

                // 页面过渡：动画类型 + 快慢，全部卡片选择
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("页面过渡动画", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                                Text("关闭后切页直接跳转", fontSize = 10.5.sp, color = pal.textSecondary)
                            }
                            Switch(
                                checked = current.motionEnabled,
                                onCheckedChange = { v -> apply { it.copy(motionEnabled = v) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = pal.accent),
                            )
                        }

                        if (current.motionEnabled) {
                            Spacer(Modifier.height(12.dp))
                            Text("动画样式", fontSize = 11.5.sp, color = pal.textSecondary)
                            Spacer(Modifier.height(7.dp))

                            // 三列卡片网格
                            NavAnim.entries.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { a ->
                                        val on = a.id == current.navAnim
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (on) pal.accent.copy(alpha = 0.16f) else pal.surfaceHi.copy(alpha = 0.4f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .clickable { apply { it.copy(navAnim = a.id) } },
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Text(
                                                    a.label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (on) pal.accent else pal.textSecondary,
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    when (a) {
                                                        NavAnim.NONE -> "直接切换"
                                                        NavAnim.FADE -> "淡入淡出"
                                                        NavAnim.SLIDE -> "左右推进"
                                                        NavAnim.SCALE -> "由小放大"
                                                        NavAnim.DEPTH -> "由远及近"
                                                    },
                                                    fontSize = 8.5.sp,
                                                    color = pal.textSecondary.copy(alpha = 0.75f),
                                                )
                                            }
                                        }
                                    }
                                    // 补齐空位，避免最后一行卡片被拉宽
                                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                                Spacer(Modifier.height(8.dp))
                            }

                            Spacer(Modifier.height(4.dp))
                            Text("过渡快慢", fontSize = 11.5.sp, color = pal.textSecondary)
                            Spacer(Modifier.height(7.dp))

                            // 七档速度，四列两行
                            NavSpeed.entries.chunked(4).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    row.forEach { sp ->
                                        val on = sp.ms == current.navDuration
                                        Surface(
                                            shape = RoundedCornerShape(11.dp),
                                            color = if (on) pal.accent.copy(alpha = 0.16f) else pal.surfaceHi.copy(alpha = 0.4f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clickable { apply { it.copy(navDuration = sp.ms) } },
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                            ) {
                                                Text(
                                                    sp.label,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (on) pal.accent else pal.textSecondary,
                                                )
                                                Text(
                                                    sp.hint,
                                                    fontSize = 8.5.sp,
                                                    color = pal.textSecondary.copy(alpha = 0.7f),
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }

                // 终端显示：字号 + 行距 + 时间戳
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("终端显示", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                                Text("输出文字大小与疏密", fontSize = 10.5.sp, color = pal.textSecondary)
                            }
                            Switch(
                                checked = current.termShowTime,
                                onCheckedChange = { v -> apply { it.copy(termShowTime = v) } },
                                colors = SwitchDefaults.colors(checkedThumbColor = pal.accent),
                            )
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("字号", fontSize = 11.5.sp, color = pal.textSecondary)
                            Spacer(Modifier.weight(1f))
                            Text(
                                String.format("%.1f sp", current.termFontSize),
                                fontSize = 11.sp,
                                color = pal.accent,
                            )
                        }
                        Slider(
                            value = current.termFontSize,
                            onValueChange = { v -> apply { it.copy(termFontSize = v) } },
                            valueRange = 8f..16f,
                            colors = SliderDefaults.colors(
                                thumbColor = pal.accent,
                                activeTrackColor = pal.accent,
                                inactiveTrackColor = pal.textPrimary.copy(alpha = 0.10f),
                            ),
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("行距", fontSize = 11.5.sp, color = pal.textSecondary)
                            Spacer(Modifier.weight(1f))
                            Text(
                                String.format("%.1f sp", current.termLineHeight),
                                fontSize = 11.sp,
                                color = pal.accent,
                            )
                        }
                        Slider(
                            value = current.termLineHeight,
                            onValueChange = { v -> apply { it.copy(termLineHeight = v) } },
                            valueRange = 11f..24f,
                            colors = SliderDefaults.colors(
                                thumbColor = pal.accent,
                                activeTrackColor = pal.accent,
                                inactiveTrackColor = pal.textPrimary.copy(alpha = 0.10f),
                            ),
                        )

                        // 小样预览，改完当场看得见
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(pal.background.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                "root@localhost:~# id -u
0",
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                fontSize = current.termFontSize.sp,
                                lineHeight = current.termLineHeight.sp,
                                color = pal.success,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SliderCard(
    label: String,
    value: Float,
    showValue: ((Float) -> String)? = null,
    onChange: (Float) -> Unit,
) {
    val pal = LocalGlass.current.palette
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = pal.textPrimary)
                Spacer(Modifier.weight(1f))
                Text(
                    showValue?.invoke(value) ?: (value * 100).toInt().toString() + "%",
                    fontSize = 11.sp,
                    color = pal.accent,
                )
            }
            Slider(
                value = value,
                onValueChange = onChange,
                colors = SliderDefaults.colors(
                    thumbColor = pal.accent,
                    activeTrackColor = pal.accent,
                    inactiveTrackColor = pal.textPrimary.copy(alpha = 0.10f),
                ),
            )
        }
    }
}