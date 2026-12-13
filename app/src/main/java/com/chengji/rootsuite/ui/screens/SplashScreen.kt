package com.chengji.rootsuite.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chengji.rootsuite.ui.theme.LocalGlass
import kotlin.math.cos
import kotlin.math.sin

/**
 * 开屏动画。
 *
 * 不用系统 SplashScreen API：那套在 Android 12+ 上样式受限，只能换个静态图标，
 * 想要"有点趣味"就得自己做一层，成本也不高。
 *
 * 动画分三段，并行发生：
 *   1. 外圈弧线旋转一周，表示正在建立连接
 *   2. 中心鲸形标记从 0.86 放大到 1.0，同时透明度 0→1
 *   3. 下方文字逐字浮现，最后整屏淡出交给主界面
 *
 * 全程约 1.15 秒，到点回调 onDone。用户点一下也可以立刻跳过。
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val pal = LocalGlass.current.palette
    val dark = pal.isDark

    val appear = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val textIn = remember { Animatable(0f) }
    val fadeOut = remember { Animatable(1f) }

    val pulse = rememberInfiniteTransition(label = "splash_pulse")
    val glow by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            tween(1400, easing = FastOutSlowInEasing),
            RepeatMode.Reverse,
        ),
        label = "splash_glow",
    )

    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        sweep.animateTo(1f, tween(900, easing = LinearEasing))
    }
    LaunchedEffect(Unit) {
        textIn.animateTo(1f, tween(360, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1000)
        fadeOut.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        onDone()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fadeOut.value },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(contentAlignment = Alignment.Center) {
                // 外圈：旋转的弧 + 呼吸光晕
                Canvas(modifier = Modifier.size(132.dp)) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                pal.accent.copy(alpha = 0.20f * glow * appear.value),
                                Color.Transparent,
                            ),
                            center = c,
                            radius = r * 1.5f,
                        ),
                        radius = r * 1.5f,
                        center = c,
                    )

                    drawCircle(
                        color = pal.accent.copy(alpha = 0.10f * appear.value),
                        radius = r * 0.86f,
                        center = c,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )

                    // 一段 100° 的弧，绕中心转
                    val start = -90f + sweep.value * 360f
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.Transparent,
                                pal.accent.copy(alpha = 0.85f * appear.value),
                                Color.Transparent,
                            ),
                            center = c,
                        ),
                        startAngle = start,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                        size = androidx.compose.ui.geometry.Size(r * 1.72f, r * 1.72f),
                        style = Stroke(width = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
                    )
                }

                // 中心标记：一个抽象的鲸背 + 水线
                Canvas(
                    modifier = Modifier
                        .size(64.dp)
                        .graphicsLayer {
                            val s = 0.86f + 0.14f * appear.value
                            scaleX = s
                            scaleY = s
                            alpha = appear.value
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val accent = pal.accent

                    // 鲸背：一段上凸的弧
                    val body = androidx.compose.ui.graphics.Path().apply {
                        moveTo(cx - w * 0.34f, cy + h * 0.10f)
                        cubicTo(
                            cx - w * 0.16f, cy - h * 0.30f,
                            cx + w * 0.16f, cy - h * 0.30f,
                            cx + w * 0.34f, cy + h * 0.10f,
                        )
                        close()
                    }
                    drawPath(
                        path = body,
                        brush = Brush.verticalGradient(
                            listOf(accent.copy(alpha = 0.92f), accent.copy(alpha = 0.45f)),
                        ),
                    )

                    // 尾鳍
                    drawCircle(
                        color = accent.copy(alpha = 0.75f),
                        radius = w * 0.055f,
                        center = Offset(cx - w * 0.30f, cy + h * 0.02f),
                    )

                    // 水线
                    drawLine(
                        color = accent.copy(alpha = 0.55f),
                        start = Offset(cx - w * 0.38f, cy + h * 0.22f),
                        end = Offset(cx + w * 0.38f, cy + h * 0.22f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            Text(
                "YX ROOT管理器",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = pal.textPrimary,
                modifier = Modifier.graphicsLayer {
                    alpha = textIn.value
                    translationY = (1f - textIn.value) * 14f
                },
            )

            Spacer(Modifier.height(7.dp))

            Text(
                "临时特权 · 只读优先",
                fontSize = 10.5.sp,
                color = pal.textSecondary.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = textIn.value * 0.9f },
            )
        }
    }
}
