package com.chengji.rootsuite.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.chengji.rootsuite.ui.theme.LocalGlass

/**
 * 液态玻璃容器。
 * 半透明底 + 顶部高光渐变 + 细边框，模拟磨砂玻璃质感。
 * 直接用 graphicsLayer 做缩放反馈，不改布局，避免卡顿。
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp? = null,
    clickable: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val c = corner ?: tokens.corner
    val shape = RoundedCornerShape(c)

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && tokens.motion) 0.972f else 1f,
        animationSpec = tween(140),
        label = "glass_scale",
    )

    val base = pal.glassTint.copy(alpha = tokens.cardOpacity * tokens.glassStrength)
    val topLight = pal.textPrimary.copy(alpha = 0.10f * tokens.glassStrength)
    val bottomLight = pal.textPrimary.copy(alpha = 0.02f * tokens.glassStrength)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        topLight,
                        base.copy(alpha = base.alpha * 0.85f),
                        bottomLight,
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        pal.textPrimary.copy(alpha = 0.16f),
                        pal.textPrimary.copy(alpha = 0.05f),
                    )
                ),
                shape = shape,
            )
            .then(
                if (clickable && onClick != null) {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = onClick,
                    )
                } else Modifier
            ),
        content = content,
    )
}

/**
 * 页面背景。支持两种形态：
 *   gradient —— 底色 + 两团柔光，给玻璃提供折射层次
 *   image    —— 用户自选图片，按 cover 铺满，再叠一层可调浓度的暗色遮罩保证前景可读
 */
@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    val tokens = LocalGlass.current
    val pal = tokens.palette

    Box(modifier = Modifier.fillMaxSize().background(pal.background)) {
        if (tokens.bgType == "image" && tokens.bgImagePath.isNotEmpty()) {
            Image(
                painter = rememberAsyncImagePainter(tokens.bgImagePath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = tokens.bgDim)),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(pal.accent.copy(alpha = 0.20f), Color.Transparent),
                            radius = 900f,
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(pal.accentAlt.copy(alpha = 0.12f), Color.Transparent),
                            center = androidx.compose.ui.geometry.Offset(900f, 2200f),
                            radius = 800f,
                        )
                    ),
            )
        }
        content()
    }
}
