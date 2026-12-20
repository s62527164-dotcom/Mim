package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Cyber Dark Palette
val VoidBlack = Color(0xFF03050A)
val ObsidianSurface = Color(0xFF080D18)
val MidnightGlass = Color(0xCC0D1729)
val DeepNavyCard = Color(0xFF0F1B30)
val DeepNavyCardElevated = Color(0xFF142440)

val NeonCyan = Color(0xFF00E5FF)
val NeonCyanBright = Color(0xFF7AF6FF)
val ElectricBlue = Color(0xFF2979FF)
val ElectricBlueDeep = Color(0xFF1554D1)
val PlasmaMint = Color(0xFF00F5D4)
val CyberAlertRed = Color(0xFFFF5370)
val CyberAmber = Color(0xFFFFB74D)

val DarkTextPrimary = Color(0xFFEAF7FF)
val DarkTextSecondary = Color(0xFF8FB4CE)
val DarkTextMuted = Color(0xFF5A7A94)
val DarkGlassBorder = Color(0x4700E5FF)
val DarkGlassBorderSubtle = Color(0x2600E5FF)
val DarkOutline = Color(0x332979FF)

// Light Cyber Palette
val FrostWhite = Color(0xFFF2F7FC)
val FrostSurface = Color(0xFFFFFFFF)
val FrostGlass = Color(0xE6FFFFFF)
val FrostCardElevated = Color(0xFFE8F2FC)

val CyberBluePrimary = Color(0xFF0066CC)
val CyberCyanAccent = Color(0xFF0097B2)
val CyberBlueBright = Color(0xFF1E88E5)
val CyberEmeraldLight = Color(0xFF008F7A)
val CyberAlertRedLight = Color(0xFFD32F2F)

val LightTextPrimary = Color(0xFF0B1C2E)
val LightTextSecondary = Color(0xFF42607A)
val LightTextMuted = Color(0xFF6B869E)
val LightGlassBorder = Color(0x400077CC)
val LightGlassBorderSubtle = Color(0x1F0077CC)
val LightOutline = Color(0x300066CC)

@Immutable
data class JarvisExtendedColors(
    val isDark: Boolean,
    val backgroundDeep: Color,
    val glassSurface: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val glassBorderSubtle: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowCore: Color,
    val statusOnline: Color,
    val statusWarning: Color,
    val statusError: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val userBubbleBg: Color,
    val userBubbleBorder: Color,
    val jarvisBubbleBg: Color,
    val jarvisBubbleBorder: Color,
    val navBarBg: Color,
)

val DarkJarvisExtendedColors = JarvisExtendedColors(
    isDark = true,
    backgroundDeep = VoidBlack,
    glassSurface = MidnightGlass,
    glassSurfaceElevated = DeepNavyCardElevated,
    glassBorder = DarkGlassBorder,
    glassBorderSubtle = DarkGlassBorderSubtle,
    glowPrimary = NeonCyan,
    glowSecondary = ElectricBlue,
    glowCore = NeonCyanBright,
    statusOnline = PlasmaMint,
    statusWarning = CyberAmber,
    statusError = CyberAlertRed,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    userBubbleBg = Color(0x382979FF),
    userBubbleBorder = Color(0x802979FF),
    jarvisBubbleBg = Color(0xCC0D1729),
    jarvisBubbleBorder = Color(0x5500E5FF),
    navBarBg = Color(0xE8060B14),
)

val LightJarvisExtendedColors = JarvisExtendedColors(
    isDark = false,
    backgroundDeep = FrostWhite,
    glassSurface = FrostGlass,
    glassSurfaceElevated = FrostCardElevated,
    glassBorder = LightGlassBorder,
    glassBorderSubtle = LightGlassBorderSubtle,
    glowPrimary = CyberCyanAccent,
    glowSecondary = CyberBluePrimary,
    glowCore = CyberBlueBright,
    statusOnline = CyberEmeraldLight,
    statusWarning = Color(0xFFC77700),
    statusError = CyberAlertRedLight,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    userBubbleBg = Color(0xFFDCEEFF),
    userBubbleBorder = Color(0x800066CC),
    jarvisBubbleBg = FrostSurface,
    jarvisBubbleBorder = Color(0x450097B2),
    navBarBg = Color(0xF2FFFFFF),
)

val LocalJarvisColors = staticCompositionLocalOf { DarkJarvisExtendedColors }
