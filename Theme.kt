package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val StudioDarkColorScheme =
  darkColorScheme(
    primary = RadioAmber,
    onPrimary = RadioOnAmber,
    primaryContainer = RadioAmberContainer,
    onPrimaryContainer = RadioAmberBright,
    secondary = SignalEmerald,
    onSecondary = StudioVoid,
    secondaryContainer = SignalEmeraldContainer,
    onSecondaryContainer = SignalEmeraldLight,
    tertiary = OnAirCrimson,
    onTertiary = TextPrimary,
    tertiaryContainer = OnAirCrimsonContainer,
    onTertiaryContainer = TextPrimary,
    background = StudioVoid,
    onBackground = TextPrimary,
    surface = StudioSurface,
    onSurface = TextPrimary,
    surfaceVariant = StudioPanel,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = StudioPanel,
    surfaceContainerHigh = StudioPanelHigh,
    outline = StudioBorder,
    outlineVariant = StudioPanelHigh,
  )

@Composable
fun DunyaRadyoTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StudioDarkColorScheme,
    typography = AppTypography,
    content = content,
  )
}
