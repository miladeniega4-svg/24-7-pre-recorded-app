package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val Live247DarkColorScheme = darkColorScheme(
    primary = NeonCrimson,
    onPrimary = Color.White,
    primaryContainer = NeonCrimsonDark,
    onPrimaryContainer = Color(0xFFFFD6DD),
    secondary = ElectricViolet,
    onSecondary = Color.White,
    secondaryContainer = ElectricVioletDark,
    onSecondaryContainer = Color(0xFFE7D6FF),
    tertiary = NeonMagenta,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF421242),
    onTertiaryContainer = Color(0xFFFFD6FA),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHigh,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainer,
    onErrorContainer = Color(0xFFFFD9DD)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun Live247Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Live247DarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
