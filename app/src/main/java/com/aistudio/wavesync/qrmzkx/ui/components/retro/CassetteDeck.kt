package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.LocalReduceMotion
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun CassetteDeck(
    trackTitle: String,
    artistName: String,
    progress: Float,
    isPlaying: Boolean,
    isLoading: Boolean,
    hasError: Boolean,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val shouldSpin = isPlaying && !isLoading && !hasError && !reduceMotion

    val infiniteTransition = rememberInfiniteTransition(label = "cassette_reels")
    val reelAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_angle"
    )
    val effectiveAngle = if (shouldSpin) reelAngle else 0f

    val shellColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val labelCream = MaterialTheme.colorScheme.onSurface
    val labelText = MaterialTheme.colorScheme.onPrimary
    val accentAmber = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outline
    val errorColor = MaterialTheme.colorScheme.error

    val clampedProgress = progress.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.58f)
            .retroChassisCard(cornerRadius = 8.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(shellColor)
            .semantics {
                contentDescription = "Cassette deck playing $trackTitle by $artistName"
            }
            .padding(14.dp)
    ) {
        // Cream cassette label
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(4.dp))
                .background(labelCream)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (hasError) "TAPE READ ERROR" else trackTitle.ifBlank { "SIDE A — READY" },
                style = MaterialTheme.typography.titleMedium,
                color = if (hasError) errorColor else labelText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artistName.ifBlank { "Hi-Fi '79 Chrome Type II" },
                style = MaterialTheme.typography.labelMedium,
                color = labelText.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tape window with spinning supply & take-up reels
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val windowWidth = size.width * 0.78f
                val windowHeight = size.height * 0.74f
                val windowLeft = (size.width - windowWidth) / 2f
                val windowTop = (size.height - windowHeight) / 2f

                // Dark smoked window
                drawRoundRect(
                    color = Color(0xFF14100D),
                    topLeft = Offset(windowLeft, windowTop),
                    size = Size(windowWidth, windowHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawRoundRect(
                    color = outlineColor,
                    topLeft = Offset(windowLeft, windowTop),
                    size = Size(windowWidth, windowHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                val leftCenter = Offset(windowLeft + windowWidth * 0.28f, windowTop + windowHeight * 0.5f)
                val rightCenter = Offset(windowLeft + windowWidth * 0.72f, windowTop + windowHeight * 0.5f)
                val maxTapeRadius = windowHeight * 0.38f
                val minHubRadius = windowHeight * 0.16f

                val leftTapeRadius = minHubRadius + (maxTapeRadius - minHubRadius) * (1f - clampedProgress)
                val rightTapeRadius = minHubRadius + (maxTapeRadius - minHubRadius) * clampedProgress

                drawReel(leftCenter, leftTapeRadius, minHubRadius, effectiveAngle, accentAmber)
                drawReel(rightCenter, rightTapeRadius, minHubRadius, effectiveAngle, accentAmber)
            }
        }
    }
}

private fun DrawScope.drawReel(
    center: Offset,
    tapeRadius: Float,
    hubRadius: Float,
    angle: Float,
    spokeColor: Color
) {
    // Magnetic tape pack
    drawCircle(
        color = Color(0xFF3B281E),
        radius = tapeRadius,
        center = center
    )
    // Hub
    drawCircle(
        color = Color(0xFF1E1713),
        radius = hubRadius,
        center = center
    )
    // 3 spokes rotating via graphics transform
    rotate(degrees = angle, pivot = center) {
        for (i in 0 until 3) {
            rotate(degrees = i * 120f, pivot = center) {
                drawLine(
                    color = spokeColor,
                    start = Offset(center.x, center.y - hubRadius * 0.35f),
                    end = Offset(center.x, center.y - hubRadius * 0.92f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckPlayingPreview() {
    WaveSyncTheme {
        CassetteDeck(
            trackTitle = "Midnight FM Groove",
            artistName = "Analog Collective",
            progress = 0.38f,
            isPlaying = true,
            isLoading = false,
            hasError = false,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckPausedPreview() {
    WaveSyncTheme {
        CassetteDeck(
            trackTitle = "Midnight FM Groove",
            artistName = "Analog Collective",
            progress = 0.72f,
            isPlaying = false,
            isLoading = false,
            hasError = false,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckErrorPreview() {
    WaveSyncTheme {
        CassetteDeck(
            trackTitle = "Corrupted Stream",
            artistName = "Network Timeout",
            progress = 0f,
            isPlaying = false,
            isLoading = false,
            hasError = true,
            modifier = Modifier.padding(16.dp)
        )
    }
}
