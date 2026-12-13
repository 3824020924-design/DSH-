package com.chengji.rootsuite.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 悬浮液态导航栏。
 *
 * 三层结构，从下往上：
 *   1. 波纹 —— 按下位置扩散的圆，松手淡出
 *   2. 液滴 —— 当前项下面的圆角块，会滑动、会拉长
 *   3. 图标文字 —— 选中提亮，按下时整块微缩
 *
 * 交互：
 *   · 点按切换
 *   · 按住液滴左右拖，越过半格就换页并跟手移动
 *   · 按下有波纹，选中项按下有回弹
 *
 * 偏移修正：Row 已由外层 padding 收缩，液滴 offset 不再叠加 padH，
 * 宽度也不加补偿，否则液滴中心与图标中心差半个 padH。
 */
@Composable
fun LiquidNavBar(
    tabs: List<Tab>,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val dark = pal.isDark
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val index = tabs.indexOf(selected).coerceAtLeast(0)

    val dropX = remember { Animatable(0f) }
    val stretch = remember { Animatable(1f) }

    // 拖动中的临时位移；null 表示没在拖
    var dragX by remember { mutableStateOf<Float?>(null) }
    // 波纹：按下点 + 进度
    var rippleAt by remember { mutableStateOf<Offset?>(null) }
    val rippleP = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 14.dp),
    ) {
        val barHeight = 58.dp
        val padH = 5.dp
        val itemW: Dp = (maxWidth - padH * 2) / tabs.size

        val padHPx = with(density) { padH.toPx() }
        val itemWPx = with(density) { itemW.toPx() }

        LaunchedEffect(index, maxWidth, tokens.motion, itemWPx) {
            // 拖动中不抢位置，等松手
            if (dragX != null) return@LaunchedEffect
            val target = padHPx + itemWPx * index
            if (!tokens.motion) {
                dropX.snapTo(target)
                stretch.snapTo(1f)
                return@LaunchedEffect
            }
            stretch.animateTo(1.16f, spring(dampingRatio = 0.9f, stiffness = 900f))
            dropX.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 320f))
            stretch.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 420f))
        }

        val currentSelected by rememberUpdatedState(selected)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = if (dark) 18.dp else 12.dp,
                    shape = RoundedCornerShape(barHeight / 2),
                    clip = false,
                    ambientColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.35f),
                    spotColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.45f),
                )
                .clip(RoundedCornerShape(barHeight / 2))
                .background(
                    if (dark) {
                        pal.surfaceHi.copy(alpha = 0.72f * tokens.glassStrength + 0.16f)
                    } else {
                        Color.White.copy(alpha = 0.62f + tokens.glassStrength * 0.22f)
                    }
                )
                .padding(horizontal = padH)
                .pointerInput(tabs.size, itemWPx, maxWidth) {
                    val half = itemWPx / 2f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        rippleAt = down.position
                        scope.launch { rippleP.snapTo(0f); rippleP.animateTo(1f, spring(0.85f, 700f)) }

                        // 起点在当前液滴附近才算"抓住液滴"
                        val startIdx = ((down.position.x - padHPx) / itemWPx)
                            .roundToInt().coerceIn(0, tabs.size - 1)
                        val onDrop = abs(down.position.x - (padHPx + itemWPx * index + half)) < itemWPx * 0.7f

                        var moved = false
                        if (onDrop) {
                            dragX = padHPx + itemWPx * startIdx
                            horizontalDrag(down.id) { change ->
                                val cur = (dragX ?: 0f) + change.positionChange().x
                                val lo = padHPx
                                val hi = padHPx + itemWPx * (tabs.size - 1)
                                dragX = cur.coerceIn(lo, hi)
                                moved = true
                                change.consume()
                            }
                        }

                        if (dragX != null) {
                            // 松手：吸附到最近的项
                            val finalX = dragX ?: 0f
                            val targetIdx = ((finalX - padHPx) / itemWPx)
                                .roundToInt().coerceIn(0, tabs.size - 1)
                            if (moved && targetIdx != index) onSelect(tabs[targetIdx])
                            dragX = null
                            val snap = padHPx + itemWPx * targetIdx
                            scope.launch {
                                dropX.animateTo(snap, spring(0.75f, 340f))
                                stretch.snapTo(1f)
                            }
                        } else if (!moved) {
                            // 纯点按：按落在哪一项就切到哪一项
                            val tapped = ((down.position.x - padHPx) / itemWPx)
                                .roundToInt().coerceIn(0, tabs.size - 1)
                            onSelect(tabs[tapped])
                        }

                        scope.launch { rippleP.animateTo(1f, spring(1f, 300f)); rippleAt = null }
                    }
                }
                .drawBehind {
                    val at = rippleAt ?: return@drawBehind
                    val r = size.height * 0.9f * rippleP.value
                    val a = (1f - rippleP.value) * 0.22f
                    if (a > 0.002f && r > 0.5f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(pal.accent.copy(alpha = a), Color.Transparent),
                                center = at,
                                radius = r,
                            ),
                            radius = r,
                            center = at,
                        )
                    }
                },
        ) {
            val shown = dragX
            if (shown == null) {
                Box(
                    modifier = Modifier
                        .offset(x = with(density) { dropX.value.toDp() })
                        .width(itemW)
                        .height(barHeight - 12.dp)
                        .align(Alignment.CenterStart)
                        .graphicsLayer { scaleX = stretch.value; scaleY = 1f }
                        .clip(RoundedCornerShape((barHeight - 12.dp) / 2))
                        .background(dropBrush(pal, dark)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .offset(x = with(density) { shown.toDp() })
                        .width(itemW)
                        .height(barHeight - 12.dp)
                        .align(Alignment.CenterStart)
                        .graphicsLayer { scaleX = 1.10f; scaleY = 1f }
                        .clip(RoundedCornerShape((barHeight - 12.dp) / 2))
                        .background(dropBrush(pal, dark)),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(barHeight),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { t ->
                    val active = t == currentSelected
                    Column(
                        modifier = Modifier.width(itemW),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = t.icon,
                            contentDescription = t.label,
                            modifier = Modifier.size(if (active) 20.dp else 18.dp),
                            tint = if (active) pal.accent else pal.textSecondary,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = t.label,
                            fontSize = 9.5.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) pal.accent else pal.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

/** 液滴的渐变。深色提暗部，浅色提白度，两种主题下都能看出"这一块凸起"。 */
private fun dropBrush(pal: com.chengji.rootsuite.ui.theme.ThemePalette, dark: Boolean): Brush =
    Brush.verticalGradient(
        listOf(
            pal.accent.copy(alpha = if (dark) 0.32f else 0.22f),
            pal.accent.copy(alpha = if (dark) 0.18f else 0.12f),
        )
    )
