package com.aistudio.wavesync.qrmzkx.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

val HiFi79ColorScheme = darkColorScheme(
    primary = AmberLamp,
    onPrimary = OnAmberLamp,
    primaryContainer = Color(0xFF4B3210),
    onPrimaryContainer = CreamLabel,
    secondary = StereoTeal,
    onSecondary = Color(0xFF0A2420),
    tertiary = TangerineBadge,
    onTertiary = Color(0xFF2B110A),
    background = WalnutCanvas,
    onBackground = CreamLabel,
    surface = WalnutSurface,
    onSurface = CreamLabel,
    surfaceVariant = WalnutSurfaceHigh,
    onSurfaceVariant = TanSecondary,
    surfaceContainerHigh = WalnutSurfaceHigh,
    outline = ChassisOutline,
    outlineVariant = Color(0xFF362C25),
    error = VuPeakRed,
    onError = Color(0xFF2A0B0B),
)

val HiFi79Shapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun WaveSyncTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }

    CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        MaterialTheme(
            colorScheme = HiFi79ColorScheme,
            typography = HiFi79Typography,
            shapes = HiFi79Shapes,
            content = content
        )
    }
}
