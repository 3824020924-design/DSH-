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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush as ComposeBrush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.chengji.rootsuite.ui.theme.BackdropSnapshot
import com.chengji.rootsuite.ui.theme.LiquidGlass
import com.chengji.rootsuite.ui.theme.LocalGlass
import androidx.compose.runtime.LaunchedEffect

/**
 * 液态玻璃卡片。
 *
 * 绘制优先级：
 *   1. 能用 AGSL 就真折射 —— 采样背后那张背景位图，按圆角距离场位移，
 *      这是一块有厚度的凸透镜，不是半透明色块
 *   2. 不能用才退回四层渐变（老方案，保底）
 *
 * 重影问题已修：老版本在 graphicsLayer 里同时设 clip=false + shadowElevation，
 * 阴影 RenderNode 会按矩形单独成层，压出方块残影。现在阴影走 Modifier.shadow，
 * 本体只用 drawBehind，且都在圆角裁剪内。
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
    val dark = pal.isDark
    val density = LocalDensity.current

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val press by animateFloatAsState(
        targetValue = if (pressed && tokens.motion) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 1000f),
        label = "glass_press",
    )
    val lift by animateFloatAsState(
        targetValue = if (pressed && tokens.motion) 0f else 1f,
        animationSpec = tween(190),
        label = "glass_lift",
    )

    val g = tokens.glassStrength

    // 记住卡片尺寸，供着色器算距离场
    var sizePx by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    // 背景位图变了要重建着色器
    val rev = BackdropSnapshot.revision

    val shader: Shader? = remember(sizePx, rev, c, g, dark, press, tokens.cardOpacity, pal.id) {
        if (!LiquidGlass.available) null
        else if (sizePx.width <= 0 || sizePx.height <= 0) null
        else {
            val tintAmt = if (dark) {
                (tokens.cardOpacity * 0.30f + 0.42f).coerceIn(0.42f, 0.80f)
            } else {
                (tokens.cardOpacity * 0.22f + 0.58f).coerceIn(0.58f, 0.90f)
            }
            LiquidGlass.shader(
                backdrop = BackdropSnapshot.bitmap,
                sizePx = floatArrayOf(sizePx.width.toFloat(), sizePx.height.toFloat()),
                radiusPx = with(density) { c.toPx() },
                tint = if (dark) pal.surface else pal.surface,
                tintAmt = tintAmt,
                edge = (if (dark) 0.10f else 0.30f) * g,
                depth = (if (dark) 0.26f else 0.10f) * g,
                press = press,
            )
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { sizePx = it }
            .graphicsLayer {
                val sink = 1f - press * 0.020f
                scaleX = sink
                scaleY = sink
            }
            .shadow(
                elevation = (if (dark) 7.dp else 3.dp) * (0.35f + lift * 0.65f),
                shape = shape,
                clip = false,
                ambientColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.45f),
                spotColor = if (dark) Color.Black else pal.accent.copy(alpha = 0.55f),
            )
            .clip(shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                val r = c.toPx()
                val inset = 0.9.dp.toPx()

                val sh = shader
                if (sh != null) {
                    // 真折射：着色器自己算染色、折射、高光、内阴影
                    drawRoundRect(brush = ComposeBrush(sh), cornerRadius = CornerRadius(r))
                } else {
                    // 降级：四层渐变
                    val base = if (dark) {
                        (tokens.cardOpacity * 0.55f + 0.30f).coerceIn(0.30f, 0.94f)
                    } else {
                        (tokens.cardOpacity * 0.38f + 0.56f).coerceIn(0.56f, 0.97f)
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lerpColor(pal.surfaceHi, pal.surface, 0.15f).copy(alpha = base),
                                pal.surface.copy(alpha = base),
                                lerpColor(pal.surface, pal.background, 0.22f).copy(alpha = base),
                            ),
                        ),
                        cornerRadius = CornerRadius(r),
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (if (dark) 0.10f else 0.34f) * g * (1f - press * 0.45f)),
                                Color.Transparent,
                            ),
                            endY = h * 0.22f,
                        ),
                        cornerRadius = CornerRadius(r),
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                (if (dark) Color.Black else pal.accent).copy(
                                    alpha = (if (dark) 0.26f else 0.10f) * g + press * 0.10f,
                                ),
                            ),
                            startY = h * 0.52f,
                        ),
                        cornerRadius = CornerRadius(r),
                    )
                }

                // 最外一圈内描边，无论折射与否都画，负责"玻璃边缘"
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (dark) 0.14f else 0.55f) * g),
                            if (dark) Color.White.copy(alpha = 0.02f) else pal.accent.copy(alpha = 0.08f),
                            if (dark) Color.Black.copy(alpha = 0.16f) else pal.accent.copy(alpha = 0.14f),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                    topLeft = Offset(inset, inset),
                    size = Size(w - inset * 2f, h - inset * 2f),
                    cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                    style = Stroke(width = 1.dp.toPx()),
                )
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

private fun lerpColor(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)

/**
 * 页面背景。
 *
 * 除了画出来，还顺手把同一套参数渲染成一张半分辨率位图交给 BackdropSnapshot，
 * 卡片才有东西可折射。背景是纯渐变时这一步是必需的。
 */
@Composable
fun GlassBackdrop(content: @Composable BoxScope.() -> Unit) {
    val tokens = LocalGlass.current
    val pal = tokens.palette
    val dark = pal.isDark
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    val screenW = with(density) { configuration.screenWidthDp.dp.toPx() }.toInt()
    val screenH = with(density) { configuration.screenHeightDp.dp.toPx() }.toInt()

    LaunchedEffect(pal.id, tokens.bgType, tokens.bgImagePath, tokens.bgDim, screenW, screenH) {
        if (screenW > 0 && screenH > 0) {
            val bmp = BackdropSnapshot.render(
                pal = pal,
                width = screenW,
                height = screenH,
                bgType = tokens.bgType,
                bgImagePath = tokens.bgImagePath,
                bgDim = tokens.bgDim,
            )
            if (bmp != null) BackdropSnapshot.publish(bmp)
        }
    }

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
                            colors = listOf(
                                pal.accent.copy(alpha = if (dark) 0.16f else 0.13f),
                                Color.Transparent,
                            ),
                            center = Offset(330f, 130f),
                            radius = 1200f,
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                pal.accentAlt.copy(alpha = if (dark) 0.09f else 0.11f),
                                Color.Transparent,
                            ),
                            center = Offset(980f, 2200f),
                            radius = 1150f,
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                (if (dark) Color.Black else pal.accent).copy(
                                    alpha = if (dark) 0.38f else 0.07f,
                                ),
                            ),
                        )
                    ),
            )
        }
        content()
    }
}
