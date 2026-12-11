package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Hard 2dp bottom shadow and 1dp chassis border with zero soft blur.
 */
@Composable
fun Modifier.retroChassisCard(
    cornerRadius: Dp = 6.dp,
    shadowOffset: Dp = 2.dp,
    shadowColor: Color = Color(0xFF0B0806),
    borderColor: Color = MaterialTheme.colorScheme.outline,
): Modifier = this
    .drawBehind {
        val offsetPx = shadowOffset.toPx()
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
            color = shadowColor,
            topLeft = Offset(0f, offsetPx),
            size = size,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )
    }
    .border(1.dp, borderColor, RoundedCornerShape(cornerRadius))
