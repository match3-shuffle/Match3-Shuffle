package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NeonArcadeColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = ArcadeSurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = ObsidianBg,
    secondaryContainer = ArcadeSurfaceElevated,
    onSecondaryContainer = NeonMagenta,
    tertiary = LaserLime,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ArcadeSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GridBorder
)

@Composable
fun Match3ShuffleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NeonArcadeColorScheme,
        typography = ArcadeTypography,
        content = content
    )
}
