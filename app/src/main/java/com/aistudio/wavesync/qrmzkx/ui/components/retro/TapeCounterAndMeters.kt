package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.LocalReduceMotion
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TapeCounter(
    elapsedMs: Long,
    durationMs: Long,
    modifier: Modifier = Modifier,
) {
    val remainingMs = (durationMs - elapsedMs).coerceAtLeast(0L)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CounterBezel(text = formatTime(elapsedMs), label = "Elapsed ${formatTime(elapsedMs)}")
        CounterBezel(text = "-${formatTime(remainingMs)}", label = "Remaining ${formatTime(remainingMs)}")
    }
}

@Composable
private fun CounterBezel(text: String, label: String) {
    Box(
        modifier = Modifier
            .retroChassisCard(cornerRadius = 4.dp, shadowOffset = 1.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF100C0A))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { contentDescription = label }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun VuMeter(
    leftLevel: Float,
    rightLevel: Float,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val effectiveLeft = if (isPlaying && !reduceMotion) leftLevel.coerceIn(0f, 1f) else 0f
    val effectiveRight = if (isPlaying && !reduceMotion) rightLevel.coerceIn(0f, 1f) else 0f

    val creamFace = MaterialTheme.colorScheme.onSurface
    val needleRed = MaterialTheme.colorScheme.error
    val inkColor = MaterialTheme.colorScheme.onPrimary

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChannelMeter("CH-L", effectiveLeft, creamFace, inkColor, needleRed, Modifier.weight(1f))
        SingleChannelMeter("CH-R", effectiveRight, creamFace, inkColor, needleRed, Modifier.weight(1f))
    }
}

@Composable
private fun SingleChannelMeter(
    channelLabel: String,
    level: Float,
    faceColor: Color,
    inkColor: Color,
    peakColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(54.dp)
            .retroChassisCard(cornerRadius = 6.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(faceColor)
            .semantics { contentDescription = "$channelLabel level ${(level * 100).toInt()} percent" }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val pivot = Offset(size.width / 2f, size.height * 0.92f)
            val radius = size.height * 0.72f
            // -45 deg to +45 deg sweep
            val angleDeg = -45f + (level * 90f)
            val rad = (angleDeg - 90f) * (PI / 180.0)
            val tip = Offset(
                x = pivot.x + (radius * cos(rad)).toFloat(),
                y = pivot.y + (radius * sin(rad)).toFloat()
            )
            drawLine(
                color = if (level > 0.82f) peakColor else inkColor,
                start = pivot,
                end = tip,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        Text(
            text = channelLabel,
            style = MaterialTheme.typography.labelMedium,
            color = inkColor,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 4.dp)
        )
    }
}

@Composable
fun VinylLoader(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val transition = rememberInfiniteTransition(label = "vinyl_loader")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_angle"
    )
    val amber = MaterialTheme.colorScheme.primary
    val cream = MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Loading tape" }
    ) {
        rotate(if (reduceMotion) 0f else angle) {
            drawCircle(color = Color(0xFF100C0A), radius = this.size.minDimension / 2f)
            drawCircle(
                color = cream.copy(alpha = 0.25f),
                radius = this.size.minDimension * 0.36f,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(color = amber, radius = this.size.minDimension * 0.16f)
        }
    }
}

fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun TapeCounterAndVuPreview() {
    WaveSyncTheme {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TapeCounter(elapsedMs = 95_000L, durationMs = 240_000L)
            VuMeter(leftLevel = 0.68f, rightLevel = 0.85f, isPlaying = true)
        }
    }
}
