package com.nexus.personal.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val label: String) {
    Dark("Dark"),
    Light("Light"),
    System("System")
}

@Immutable
data class NexusSemanticColors(
    val background: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceElevated: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSubtle: Color,
    val accentBorder: Color,
    val positive: Color,
    val positiveSubtle: Color,
    val warning: Color,
    val warningSubtle: Color,
    val destructive: Color,
    val destructiveSubtle: Color,
    val transfer: Color,
    val debt: Color,
    val navBarBackground: Color,
    val navIndicator: Color,
    val isDark: Boolean
)

/**
 * Dark editorial palette (default starting theme):
 * Neutral deep charcoal surfaces with a controlled botanical green accent.
 */
val NexusDarkSemanticColors = NexusSemanticColors(
    background = Color(0xFF0E100F),
    surface = Color(0xFF141715),
    surfaceSubtle = Color(0xFF1A1E1C),
    surfaceElevated = Color(0xFF202522),
    hairline = Color(0xFF262C29),
    hairlineStrong = Color(0xFF343C38),
    textPrimary = Color(0xFFECEFED),
    textSecondary = Color(0xFFA7B1AC),
    textTertiary = Color(0xFF7B8680),
    accent = Color(0xFF58B982),
    onAccent = Color(0xFF062113),
    accentSubtle = Color(0xFF14271D),
    accentBorder = Color(0xFF254B36),
    positive = Color(0xFF66C78E),
    positiveSubtle = Color(0xFF13261B),
    warning = Color(0xFFE0B45C),
    warningSubtle = Color(0xFF2A2213),
    destructive = Color(0xFFE07A74),
    destructiveSubtle = Color(0xFF2B1817),
    transfer = Color(0xFF8CAAB8),
    debt = Color(0xFFC9A678),
    navBarBackground = Color(0xFF111413),
    navIndicator = Color(0xFF1A3124),
    isDark = true
)

/**
 * Light editorial palette (first-class counterpart):
 * Warm stone/paper neutral surfaces with a controlled deep forest-green accent.
 */
val NexusLightSemanticColors = NexusSemanticColors(
    background = Color(0xFFF6F6F3),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFEFEEE9),
    surfaceElevated = Color(0xFFFFFFFF),
    hairline = Color(0xFFE2E1DA),
    hairlineStrong = Color(0xFFCCCBC2),
    textPrimary = Color(0xFF171A18),
    textSecondary = Color(0xFF525A55),
    textTertiary = Color(0xFF6B746E),
    accent = Color(0xFF1F6F4A),
    onAccent = Color(0xFFFFFFFF),
    accentSubtle = Color(0xFFE6F2EC),
    accentBorder = Color(0xFFB7DAC8),
    positive = Color(0xFF1F6F4A),
    positiveSubtle = Color(0xFFE6F2EC),
    warning = Color(0xFF946200),
    warningSubtle = Color(0xFFF8EED8),
    destructive = Color(0xFFAD342E),
    destructiveSubtle = Color(0xFFFBEAE8),
    transfer = Color(0xFF3E6478),
    debt = Color(0xFF7D5A2B),
    navBarBackground = Color(0xFFFAF9F6),
    navIndicator = Color(0xFFDFEFE6),
    isDark = false
)

val LocalNexusColors = staticCompositionLocalOf { NexusDarkSemanticColors }
