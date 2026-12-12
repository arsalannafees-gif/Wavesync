package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.ChassisOutline

fun Modifier.retroChassisCard(
    cornerRadius: Dp = 6.dp,
    borderColor: Color = ChassisOutline,
): Modifier = this
    .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(cornerRadius))
    .drawWithContent {
        drawContent()
        drawLine(
            color = Color.White.copy(alpha = 0.08f),
            start = Offset(x = 2.dp.toPx(), y = 1.dp.toPx()),
            end = Offset(x = size.width - 2.dp.toPx(), y = 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )
    }

fun formatTime(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}
