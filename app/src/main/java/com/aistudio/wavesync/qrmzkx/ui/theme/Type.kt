package com.aistudio.wavesync.qrmzkx.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Compiles out-of-the-box with zero extra Gradle dependencies or font_certs.xml.
 * To swap in custom Righteous, Space Grotesk, and VT323 fonts:
 * 1. Drop righteous_regular.ttf, space_grotesk.ttf, and vt323_regular.ttf into res/font/
 * 2. Replace FontFamily.SansSerif / FontFamily.Monospace with FontFamily(Font(R.font.<name>))
 */
val RighteousFamily: FontFamily = FontFamily.SansSerif
val SpaceGroteskFamily: FontFamily = FontFamily.SansSerif
val Vt323Family: FontFamily = FontFamily.Monospace

val HiFi79Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = RighteousFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = RighteousFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = Vt323Family,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 22.sp,
        letterSpacing = 1.2.sp,
    )
)
