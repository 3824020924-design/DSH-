package com.chengji.rootsuite.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** 一套主题配色。深色为主，适合 ROOT 工具的气质。 */
@Immutable
data class ThemePalette(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color,
    val surfaceHi: Color,
    val accent: Color,
    val accentAlt: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val glassTint: Color,
)

val DeepSea = ThemePalette(
    id = "deep_sea",
    name = "深海鲸",
    background = Color(0xFF070B14),
    surface = Color(0xFF121A2E),
    surfaceHi = Color(0xFF1B2742),
    accent = Color(0xFF4DA3FF),
    accentAlt = Color(0xFF6EE7FF),
    textPrimary = Color(0xFFEAF1FF),
    textSecondary = Color(0xFF93A4C4),
    danger = Color(0xFFFF5F6D),
    success = Color(0xFF3DDC97),
    warning = Color(0xFFFFC371),
    glassTint = Color(0xFF2A3B63),
)

val Obsidian = ThemePalette(
    id = "obsidian",
    name = "曜石",
    background = Color(0xFF0A0A0B),
    surface = Color(0xFF17181A),
    surfaceHi = Color(0xFF242629),
    accent = Color(0xFFE6E6E6),
    accentAlt = Color(0xFF9AA0A6),
    textPrimary = Color(0xFFF5F5F5),
    textSecondary = Color(0xFF9BA1A6),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF69DB7C),
    warning = Color(0xFFFFD43B),
    glassTint = Color(0xFF2A2C30),
)

val Cyberlime = ThemePalette(
    id = "cyberlime",
    name = "赛博青柠",
    background = Color(0xFF060D0A),
    surface = Color(0xFF0F1D17),
    surfaceHi = Color(0xFF172B22),
    accent = Color(0xFF7CFF9B),
    accentAlt = Color(0xFFB4FF6E),
    textPrimary = Color(0xFFE8FFF0),
    textSecondary = Color(0xFF8FBFA6),
    danger = Color(0xFFFF6B81),
    success = Color(0xFF7CFF9B),
    warning = Color(0xFFE9FF70),
    glassTint = Color(0xFF1E3B2E),
)

val Sakura = ThemePalette(
    id = "sakura",
    name = "樱雾",
    background = Color(0xFFFBF3F7),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFF6E7EF),
    accent = Color(0xFFD46A9E),
    accentAlt = Color(0xFFF2A7C3),
    textPrimary = Color(0xFF2B1E26),
    textSecondary = Color(0xFF8A7282),
    danger = Color(0xFFD64550),
    success = Color(0xFF3B9A6E),
    warning = Color(0xFFD99339),
    glassTint = Color(0xFFF3DCE8),
)

val AllThemes = listOf(DeepSea, Obsidian, Cyberlime, Sakura)

fun themeById(id: String): ThemePalette = AllThemes.firstOrNull { it.id == id } ?: DeepSea

val RootTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.5.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 13.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.5.sp),
)

val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 17.sp,
)
