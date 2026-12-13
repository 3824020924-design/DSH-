package com.chengji.rootsuite.ui.nav

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlin.math.abs

/**
 * 悬浮液态导航栏。
 *
 * 结构分三层，从下往上：
 *   1. 选中液滴 —— 一颗比胶囊略小的圆角块，会滑到当前项下面
 *   2. 胶囊本体 —— 半透明 + 内描边，浮在内容之上
 *   3. 图标与文字 —— 选中项提亮，靠近液滴的项被轻微吸高
 *
 * "液态"不是靠圆角做出来的，靠两件事：
 *   · 液滴移动用弹簧，带一点过冲，滑过去会回弹
 *   · 移动途中横向拉长，到位缩回，像一滴被拖动的液体
 *
 * 悬浮感：左右留白、离底 14dp、投影 20dp，内容从胶囊下方穿过。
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

    // 液滴位置，用 Animatable 才能自己控弹簧
    val dropX = remember { Animatable(0f) }
    // 只在"移动途中"拉伸，静止时不拉
    val stretch = remember { Animatable(1f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 14.dp),
    ) {
        val barHeight = 62.dp
        val padH = 5.dp
        // 每一项的宽度：总宽去掉左右内边距后平分
        val itemW: Dp = (maxWidth - padH * 2) / tabs.size

        val padHPx = with(density) { padH.toPx() }
        val itemWPx = with(density) { itemW.toPx() }
        LaunchedEffect(index, maxWidth, tokens.motion, itemWPx) {
            val target = padHPx + itemWPx * index
            if (!tokens.motion) {
                dropX.snapTo(target)
                stretch.snapTo(1f)
                return@LaunchedEffect
            }
            // 先横向拉长，再滑过去，到位缩回
            stretch.animateTo(
                targetValue = 1.16f,
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 900f),
            )
            dropX.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 320f,
                ),
            )
            stretch.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
            )
        }

        val currentSelected by rememberUpdatedState(selected)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .shadow(
                    elevation = if (dark) 20.dp else 14.dp,
                    shape = RoundedCornerShape(barHeight / 2),
                    clip = false,
                    ambientColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.45f),
                    spotColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.55f),
                )
                .clip(RoundedCornerShape(barHeight / 2))
                .background(
                    // 深色主题靠提高暗部不透明度撑起对比，浅色主题靠白度
                    if (dark) {
                        pal.surfaceHi.copy(alpha = 0.72f * tokens.glassStrength + 0.16f)
                    } else {
                        Color.White.copy(alpha = 0.62f + tokens.glassStrength * 0.22f)
                    }
                )
                .padding(horizontal = padH),
        ) {
            // 液滴
            Box(
                modifier = Modifier
                    .offset(x = with(density) { dropX.value.toDp() })
                    .width(itemW + 2.dp)
                    .height(barHeight - 12.dp)
                    .align(Alignment.CenterStart)
                    .graphicsLayer {
                        scaleX = stretch.value
                        scaleY = 1f
                    }
                    .clip(RoundedCornerShape((barHeight - 12.dp) / 2))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                pal.accent.copy(alpha = if (dark) 0.30f else 0.20f),
                                pal.accent.copy(alpha = if (dark) 0.18f else 0.12f),
                            )
                        )
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth().height(barHeight),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { t ->
                    val active = t == currentSelected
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
                                modifier = Modifier.size(if (active) 21.dp else 19.dp),
                                tint = if (active) pal.accent else pal.textSecondary,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = t.label,
                                fontSize = 9.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) pal.accent else pal.textSecondary,
                            )
                            Spacer(Modifier.height(2.dp))
                            // 选中指示点
                            Box(
                                modifier = Modifier
                                    .size(width = if (active) 12.dp else 0.dp, height = 2.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) pal.accent else Color.Transparent),
                            )
                        }
                    }
                }
            }
        }
    }
}
