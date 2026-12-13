package com.chengji.rootsuite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.chengji.rootsuite.core.prefs.Personalization

/** 运行时个性化上下文。改这里，全局重绘。 */
data class GlassTokens(
    val palette: ThemePalette,
    val blur: Dp,
    val corner: Dp,
    val cardOpacity: Float,
    val glassStrength: Float,
    val motion: Boolean,
    val bgType: String = "gradient",
    val bgImagePath: String = "",
    val bgDim: Float = 0.45f,
    /** 页面切换动画时长，毫秒 */
    val navDuration: Int = 220,
    /** 页面切换动画类型：fade / slide / scale / depth / none */
    val navAnim: String = "slide",
    /** 终端输出字号 sp */
    val termFontSize: Float = 10.5f,
    /** 终端行距 sp */
    val termLineHeight: Float = 15f,
    /** 终端是否显示时间 */
    val termShowTime: Boolean = false,
)

val LocalGlass = staticCompositionLocalOf {
    GlassTokens(
        palette = DeepSea,
        blur = 28.dp,
        corner = 26.dp,
        cardOpacity = 0.55f,
        glassStrength = 0.72f,
        motion = true,
    )
}

fun tokensOf(p: Personalization): GlassTokens = GlassTokens(
    palette = themeById(p.themeId),
    blur = p.blurRadius.dp,
    corner = p.cornerRadius.dp,
    cardOpacity = p.cardOpacity,
    glassStrength = p.glassStrength,
    motion = p.motionEnabled,
    bgType = p.bgType,
    bgImagePath = p.bgImagePath,
    bgDim = p.bgDim,
    navDuration = p.navDuration,
    navAnim = p.navAnim,
    termFontSize = p.termFontSize,
    termLineHeight = p.termLineHeight,
    termShowTime = p.termShowTime,
)

@Composable
fun RootSuiteTheme(
    personalization: Personalization,
    content: @Composable () -> Unit,
) {
    val tokens = tokensOf(personalization)
    val pal = tokens.palette
    val scheme = if (pal.background.luminanceSafe() < 0.5) {
        darkColorScheme(
            primary = pal.accent,
            onPrimary = pal.background,
            secondary = pal.accentAlt,
            background = pal.background,
            onBackground = pal.textPrimary,
            surface = pal.surface,
            onSurface = pal.textPrimary,
            surfaceVariant = pal.surfaceHi,
            onSurfaceVariant = pal.textSecondary,
            error = pal.danger,
        )
    } else {
        lightColorScheme(
            primary = pal.accent,
            onPrimary = pal.surface,
            secondary = pal.accentAlt,
            background = pal.background,
            onBackground = pal.textPrimary,
            surface = pal.surface,
            onSurface = pal.textPrimary,
            surfaceVariant = pal.surfaceHi,
            onSurfaceVariant = pal.textSecondary,
            error = pal.danger,
        )
    }

    CompositionLocalProvider(LocalGlass provides tokens) {
        MaterialTheme(
            colorScheme = scheme,
            typography = RootTypography,
            content = content,
        )
    }
}

private fun androidx.compose.ui.graphics.Color.luminanceSafe(): Float {
    val r = red; val g = green; val b = blue
    return 0.2126f * r + 0.7152f * g + 0.0722f * b
}