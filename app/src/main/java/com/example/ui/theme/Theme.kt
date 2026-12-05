package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalReduceMotion = compositionLocalOf { false }

private val PassPlayDarkColorScheme = darkColorScheme(
    primary = PassPlayColors.NeonViolet,
    onPrimary = PassPlayColors.TextPrimary,
    primaryContainer = PassPlayColors.SurfaceCardLight,
    onPrimaryContainer = PassPlayColors.TextPrimary,
    secondary = PassPlayColors.NeonPink,
    onSecondary = PassPlayColors.TextPrimary,
    secondaryContainer = Color(0xFF421242),
    onSecondaryContainer = PassPlayColors.TextPrimary,
    tertiary = PassPlayColors.NeonCyan,
    onTertiary = PassPlayColors.BgDark,
    background = PassPlayColors.BgDark,
    onBackground = PassPlayColors.TextPrimary,
    surface = PassPlayColors.SurfaceCard,
    onSurface = PassPlayColors.TextPrimary,
    surfaceVariant = PassPlayColors.SurfaceCardLight,
    onSurfaceVariant = PassPlayColors.TextMuted,
    error = PassPlayColors.Danger,
    onError = PassPlayColors.BgDark,
    outline = PassPlayColors.OutlineGlow
)

private val PassPlayShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PassPlayTheme(
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = PassPlayDarkColorScheme,
            typography = PassPlayTypography,
            shapes = PassPlayShapes,
            content = content
        )
    }
}
