package com.chengji.rootsuite.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
) {
    /** 背景偏暗即为深色主题。卡片与背景的层次算法要按它分档。 */
    val isDark: Boolean get() = background.luminance() < 0.42f
}

val DeepSea = ThemePalette(
    id = "deep_sea",
    name = "深海鲸",
    background = Color(0xFF070B14),
    surface = Color(0xFF121A2E),
    surfaceHi = Color(0xFF1B2742),
    accent = Color(0xFF5A8FC4),
    accentAlt = Color(0xFF7FB4CE),
    textPrimary = Color(0xFFE4EAF2),
    textSecondary = Color(0xFF8B99AE),
    danger = Color(0xFFC96A6E),
    success = Color(0xFF5FA98B),
    warning = Color(0xFFC9A46E),
    glassTint = Color(0xFF1E2A40),
)

val Obsidian = ThemePalette(
    id = "obsidian",
    name = "曜石",
    background = Color(0xFF0A0A0B),
    surface = Color(0xFF17181A),
    surfaceHi = Color(0xFF242629),
    accent = Color(0xFFD2D5D8),
    accentAlt = Color(0xFF8E9499),
    textPrimary = Color(0xFFEDEEEF),
    textSecondary = Color(0xFF8F959A),
    danger = Color(0xFFC4756F),
    success = Color(0xFF7FAE8C),
    warning = Color(0xFFC7B279),
    glassTint = Color(0xFF222427),
)

val Cyberlime = ThemePalette(
    id = "cyberlime",
    name = "赛博青柠",
    background = Color(0xFF060D0A),
    surface = Color(0xFF0F1D17),
    surfaceHi = Color(0xFF172B22),
    accent = Color(0xFF6FAF88),
    accentAlt = Color(0xFF9CB77A),
    textPrimary = Color(0xFFE2EAE5),
    textSecondary = Color(0xFF85998D),
    danger = Color(0xFFC47A82),
    success = Color(0xFF6FAF88),
    warning = Color(0xFFB3B77A),
    glassTint = Color(0xFF1B2A23),
)

val Sakura = ThemePalette(
    id = "sakura",
    name = "樱雾",
    background = Color(0xFFFBF3F7),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFF6E7EF),
    accent = Color(0xFFB0758E),
    accentAlt = Color(0xFFCBA0B4),
    textPrimary = Color(0xFF312830),
    textSecondary = Color(0xFF8A7C85),
    danger = Color(0xFFBC666C),
    success = Color(0xFF5C8F78),
    warning = Color(0xFFB98F5C),
    glassTint = Color(0xFFEFE3E9),
)

/** 黑白。浅底、白卡、近黑强调色，层次全靠明度差，不掺色相。 */
val Mono = ThemePalette(
    id = "mono",
    name = "黑白",
    background = Color(0xFFF4F4F5),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFE7E7EA),
    accent = Color(0xFF1B1B1F),
    accentAlt = Color(0xFF6B6B73),
    textPrimary = Color(0xFF1B1B1F),
    textSecondary = Color(0xFF74747C),
    danger = Color(0xFFB23A3A),
    success = Color(0xFF2F7D5A),
    warning = Color(0xFF8A6A2F),
    glassTint = Color(0xFFEAEAEC),
)

val AllThemes = listOf(DeepSea, Obsidian, Cyberlime, Sakura, Mono)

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
