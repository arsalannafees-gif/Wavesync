package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.LocalReduceMotion
import com.aistudio.wavesync.qrmzkx.ui.theme.VuPeakRed
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun TapeCounter(
    positionMs: Long,
    modifier: Modifier = Modifier,
) {
    val units = ((positionMs.coerceAtLeast(0L) / 200L) % 10_000L).toInt()
    val digits = "%04d".format(units)

    Row(
        modifier = modifier
            .retroChassisCard(cornerRadius = 4.dp)
            .background(Color(0xFF0E0B09), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics { contentDescription = "Tape counter $digits" },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        digits.forEach { digit ->
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 20.dp, minHeight = 26.dp)
                    .background(Color(0xFF1E1814), RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = digit.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun VuMeter(
    leftLevel: Float,
    rightLevel: Float,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val smoothLeft by animateFloatAsState(
        targetValue = leftLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 90),
        label = "vu_left"
    )
    val smoothRight by animateFloatAsState(
        targetValue = rightLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 90),
        label = "vu_right"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .retroChassisCard(cornerRadius = 6.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Stereo VU output meter" },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        VuChannelRow(label = "L", level = smoothLeft)
        VuChannelRow(label = "R", level = smoothRight)
    }
}

@Composable
private fun VuChannelRow(
    label: String,
    level: Float,
) {
    val segments = 16
    val activeSegments = (level * segments).toInt()
    val amber = MaterialTheme.colorScheme.primary
    val teal = MaterialTheme.colorScheme.secondary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
        ) {
            val gap = 3.dp.toPx()
            val segWidth = (size.width - gap * (segments - 1)) / segments
            for (i in 0 until segments) {
                val isLit = i < activeSegments
                val baseColor = when {
                    i >= 13 -> VuPeakRed
                    i >= 10 -> amber
                    else -> teal
                }
                drawRoundRect(
                    color = if (isLit) baseColor else baseColor.copy(alpha = 0.16f),
                    topLeft = Offset(x = i * (segWidth + gap), y = 0f),
                    size = Size(width = segWidth, height = size.height),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun VinylLoader(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "vinyl_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val labelColor = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Loading audio" }
    ) {
        val radius = this.size.minDimension / 2f
        drawCircle(color = Color(0xFF0E0B09), radius = radius)
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = radius * 0.72f,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(color = labelColor, radius = radius * 0.34f)
        drawCircle(color = Color(0xFF17120F), radius = radius * 0.1f)

        rotate(degrees = if (reduceMotion) 0f else angle) {
            drawLine(
                color = Color.White.copy(alpha = 0.45f),
                start = Offset(center.x + radius * 0.45f, center.y),
                end = Offset(center.x + radius * 0.88f, center.y),
                strokeWidth = 1.5.dp.toPx()
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun MetersAndCounterPlayingPreview() {
    WaveSyncTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TapeCounter(positionMs = 45_600L)
                VinylLoader()
            }
            VuMeter(leftLevel = 0.78f, rightLevel = 0.64f)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun MetersPausedPreview() {
    WaveSyncTheme {
        VuMeter(
            leftLevel = 0f,
            rightLevel = 0f,
            modifier = Modifier.padding(16.dp)
        )
    }
}
