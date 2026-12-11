package com.aistudio.wavesync.qrmzkx.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val WalnutCanvas = Color(0xFF17120F)      // background
val WalnutSurface = Color(0xFF221B17)     // surface
val WalnutSurfaceHigh = Color(0xFF2E251F) // surfaceHigh
val AmberLamp = Color(0xFFFFB43A)         // primary
val OnAmberLamp = Color(0xFF24170A)       // onPrimary
val StereoTeal = Color(0xFF4FC3B0)        // secondary
val TangerineBadge = Color(0xFFFF7A59)    // tertiary
val CreamLabel = Color(0xFFF4E9D0)        // onSurface
val TanSecondary = Color(0xFFBDAA8C)      // onSurfaceVariant
val ChassisOutline = Color(0xFF4A3D33)    // outline
val VuPeakRed = Color(0xFFFF6B6B)         // error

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
