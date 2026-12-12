package com.wavesync.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val HiFi79ColorScheme = darkColorScheme(
    primary = AmberPhosphor,
    onPrimary = EngravedDark,
    secondary = PowerLedGreen,
    background = ChassisObsidian,
    surface = FaceplateDark,
    surfaceVariant = FaceplateBrushed,
    onBackground = SilkscreenWhite,
    onSurface = SilkscreenWhite,
    onSurfaceVariant = SilkscreenMuted,
    outline = AluminumBorder
)

@Composable
fun WaveSyncHiFiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HiFi79ColorScheme,
        typography = HiFiTypography,
        content = content
    )
}
