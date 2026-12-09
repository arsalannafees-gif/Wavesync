package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WaveSyncDarkColorScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = MintOnPrimary,
    primaryContainer = MintContainer,
    onPrimaryContainer = MintOnContainer,
    secondary = CoralSecondary,
    onSecondary = CoralOnSecondary,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = CoralOnContainer,
    tertiary = SkyTertiary,
    onTertiary = SkyOnTertiary,
    tertiaryContainer = SkyContainer,
    onTertiaryContainer = SkyOnContainer,
    background = ObsidianCanvas,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardElevated,
    outline = ObsidianBorder,
    error = ErrorRed,
    errorContainer = ErrorContainerDark
)

private val WaveSyncLightColorScheme = lightColorScheme(
    primary = MintLightPrimary,
    onPrimary = StudioLightSurface,
    primaryContainer = MintOnContainer,
    onPrimaryContainer = MintOnPrimary,
    secondary = CoralLightSecondary,
    onSecondary = StudioLightSurface,
    secondaryContainer = CoralOnContainer,
    onSecondaryContainer = CoralOnSecondary,
    tertiary = SkyTertiary,
    onTertiary = StudioLightSurface,
    background = StudioLightCanvas,
    onBackground = TextPrimaryLight,
    surface = StudioLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = StudioLightCard,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainer = StudioLightCard
)

val WaveSyncShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WaveSyncTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) WaveSyncDarkColorScheme else WaveSyncLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = WaveSyncTypography,
        shapes = WaveSyncShapes,
        content = content
    )
}
