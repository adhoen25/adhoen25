package com.adun.musicplayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AdunDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = TextPrimary,
    primaryContainer = ElectricVioletDark,
    onPrimaryContainer = TextPrimary,
    secondary = AquaCyan,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianSurfaceHighest,
    onSecondaryContainer = TextPrimary,
    tertiary = AmberHighlight,
    background = ObsidianBackground,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = CoralError,
    onError = TextPrimary
)

@Composable
fun AdunMusicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AdunDarkColorScheme,
        typography = AdunTypography,
        content = content
    )
}
