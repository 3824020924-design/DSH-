package com.chengji.rootsuite.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.chengji.rootsuite.ui.theme.LocalGlass

/**
 * 液态玻璃卡片。
 *
 * 视觉上要像一块有厚度的玻璃，靠四层叠加做出来：
 *   1. 底面 —— 半透明染色，能透出背后的光
 *   2. 顶部高光带 —— 光从上方来，玻璃上沿亮
 *   3. 边缘高光圈 —— 沿圆角内缩 1px 画一圈极淡的亮线，这是玻璃"厚度"的关键
 *   4. 底部内阴影 —— 下沿压暗，和上沿高光对抗，厚度就出来了
 *
 * 按压时同时动三样：整块下沉、投影收紧、内阴影加深。
 * 只做缩放会像"贴纸被按扁"，三样一起动才有"按进去了"的深度感。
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

    // 按下进度 0..1，弹簧回弹
    val press by animateFloatAsState(
        targetValue = if (pressed && tokens.motion) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 1000f),
        label = "glass_press",
    )
    // 浮起高度，按下时收紧
    val lift by animateFloatAsState(
        targetValue = if (pressed && tokens.motion) 0f else 1f,
        animationSpec = tween(190),
        label = "glass_lift",
    )

    val g = tokens.glassStrength
    val bodyAlpha = (tokens.cardOpacity * 0.62f + 0.14f).coerceIn(0.15f, 0.92f)

    Box(
        modifier = modifier
            .graphicsLayer {
                // 下沉：缩小一点点 + 投影骤减
                val sink = 1f - press * 0.018f
                scaleX = sink
                scaleY = sink
                this.shape = shape
                clip = false
                shadowElevation = (3f + lift * 16f) * density
                ambientShadowColor = Color.Black.copy(alpha = 0.45f)
                spotShadowColor = Color.Black.copy(alpha = 0.60f)
            }
            .clip(shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val r = c.toPx()
                val inset = 1.2f

                // 1. 主体：自上而下由亮到暗，模拟光从上面打下来
                val body = Brush.verticalGradient(
                    colors = listOf(
                        pal.surfaceHi.copy(alpha = bodyAlpha * 0.94f),
                        pal.surface.copy(alpha = bodyAlpha),
                        pal.surface.copy(alpha = bodyAlpha * 0.90f),
                    ),
                )

                // 2. 顶部高光带：只覆盖上沿 40% 高度
                val topGlow = Brush.verticalGradient(
                    colors = listOf(
                        pal.textPrimary.copy(alpha = (0.11f + press * 0.03f) * g),
                        Color.Transparent,
                    ),
                    endY = h * 0.42f,
                )

                // 3. 边缘高光圈：沿内缩的圆角矩形描一圈渐变亮线
                val rimBrush = Brush.linearGradient(
                    colors = listOf(
                        pal.textPrimary.copy(alpha = 0.26f * g + press * 0.10f),
                        pal.textPrimary.copy(alpha = 0.06f),
                        pal.textPrimary.copy(alpha = 0.16f * g),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                )

                // 4. 底部内阴影：下沿一道暗，做出厚度
                val bottomShade = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Black.copy(alpha = (0.16f + press * 0.12f) * g),
                    ),
                    startY = h * 0.55f,
                    endY = h,
                )

                onDrawBehind {
                    drawRect(body)
                    drawRect(topGlow)
                    drawRect(bottomShade)
                    // 内缩描边，这是"玻璃边"的核心
                    drawRoundRect(
                        brush = rimBrush,
                        topLeft = Offset(inset, inset),
                        size = Size(w - inset * 2f, h - inset * 2f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            (r - inset).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = 1.3f),
                    )
                }
            }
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
 * 页面背景。
 *
 * 渐变模式刻意做成「暗底 + 极淡柔光 + 底部压暗」：
 * 背景足够暗，卡片（surface）才浮得起来，层次一眼能分开。
 * 之前柔光太亮，卡片和背景糊成一片，所以看着没层次。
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
                            colors = listOf(pal.accent.copy(alpha = 0.11f), Color.Transparent),
                            center = Offset(260f, 90f),
                            radius = 1150f,
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(pal.accentAlt.copy(alpha = 0.055f), Color.Transparent),
                            center = Offset(950f, 2150f),
                            radius = 1050f,
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.34f)),
                        )
                    ),
            )
        }
        content()
    }
}
