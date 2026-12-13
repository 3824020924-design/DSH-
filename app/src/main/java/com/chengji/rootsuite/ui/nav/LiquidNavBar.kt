package com.chengji.rootsuite.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.theme.LocalGlass

/**
 * 悬浮液态导航栏。
 *
 * 交互只有一种：点哪一项切哪一项。拖动那套已移除 —— 手势与吸附互相抢事件，
 * 实际用起来比点按更容易误触。
 *
 * 液滴仍然会滑，而且滑动本身就是"液态"的来源：用弹簧带过冲，
 * 途中横向拉长到 1.16，到位缩回。
 *
 * 坐标系：Row 与液滴都处在同一层已 padding(padH) 的 Box 内，
 * 所以液滴位移是 itemW * index，不含 padH。之前把 padH 加进去过一次，
 * 液滴右偏、点击判定左偏，两者反向叠加，就是点不准的根因。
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

    val index = tabs.indexOf(selected).coerceAtLeast(0)

    val dropX = remember { Animatable(0f) }
    val stretch = remember { Animatable(1f) }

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
        val itemWPx = with(density) { itemW.toPx() }

        LaunchedEffect(index, maxWidth, tokens.motion, itemWPx) {
            val target = itemWPx * index
            if (!tokens.motion) {
                dropX.snapTo(target)
                stretch.snapTo(1f)
                return@LaunchedEffect
            }
            stretch.animateTo(1.16f, spring(dampingRatio = 0.9f, stiffness = 900f))
            dropX.animateTo(target, spring(dampingRatio = 0.72f, stiffness = 320f))
            stretch.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 420f))
        }

        val current by rememberUpdatedState(selected)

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
                .padding(horizontal = padH),
        ) {
            // 液滴：与 Row 同层同坐标系，位移不含 padH
            Box(
                modifier = Modifier
                    .offset(x = with(density) { dropX.value.toDp() })
                    .width(itemW)
                    .height(barHeight - 12.dp)
                    .align(Alignment.CenterStart)
                    .graphicsLayer { scaleX = stretch.value; scaleY = 1f }
                    .clip(RoundedCornerShape((barHeight - 12.dp) / 2))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                pal.accent.copy(alpha = if (dark) 0.32f else 0.22f),
                                pal.accent.copy(alpha = if (dark) 0.18f else 0.12f),
                            )
                        )
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth().height(barHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { t ->
                    val active = t == current
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .width(itemW)
                            .height(barHeight)
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                            ) { onSelect(t) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
}
