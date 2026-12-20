package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val JarvisDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = Color(0xFF003B4C),
    onPrimaryContainer = NeonCyanBright,
    secondary = ElectricBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0E2A5C),
    onSecondaryContainer = Color(0xFFBFD9FF),
    tertiary = PlasmaMint,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DeepNavyCard,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkGlassBorder,
    outlineVariant = DarkGlassBorderSubtle,
    error = CyberAlertRed,
    onError = Color.White,
)

private val JarvisLightColorScheme = lightColorScheme(
    primary = CyberBluePrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E9FF),
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = CyberCyanAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4F3F9),
    onSecondaryContainer = Color(0xFF003640),
    tertiary = CyberEmeraldLight,
    onTertiary = Color.White,
    background = FrostWhite,
    onBackground = LightTextPrimary,
    surface = FrostSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = FrostCardElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightGlassBorder,
    outlineVariant = LightGlassBorderSubtle,
    error = CyberAlertRedLight,
    onError = Color.White,
)

val JarvisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object JarvisTheme {
    val colors: JarvisExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalJarvisColors.current
}

@Composable
fun JarvisAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) JarvisDarkColorScheme else JarvisLightColorScheme
    val extendedColors = if (darkTheme) DarkJarvisExtendedColors else LightJarvisExtendedColors

    CompositionLocalProvider(LocalJarvisColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = JarvisTypography,
            shapes = JarvisShapes,
            content = content,
        )
    }
}
