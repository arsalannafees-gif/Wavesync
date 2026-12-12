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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aistudio.wavesync.qrmzkx.ui.theme.LocalReduceMotion
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CassetteDeck(
    title: String,
    artist: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    progress: Float,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
) {
    val reduceMotion = LocalReduceMotion.current
    val clampedProgress = progress.coerceIn(0f, 1f)

    val infiniteTransition = rememberInfiniteTransition(label = "cassette_reels")
    val animatedAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reel_angle"
    )

    val activeAngle = if (isPlaying && !isLoading && errorMessage == null && !reduceMotion) {
        animatedAngle
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .retroChassisCard(cornerRadius = 12.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp)
            .semantics {
                contentDescription = when {
                    errorMessage != null -> "Cassette error: $errorMessage"
                    isLoading -> "Loading tape for $title"
                    isPlaying -> "Cassette deck playing $title by $artist"
                    else -> "Cassette deck paused on $title by $artist"
                }
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.tertiary,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (errorMessage != null) "TAPE FAULT" else "SIDE A  •  C-90",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = if (errorMessage != null) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onTertiary
            )
            Text(
                text = if (isLoading) "CUEING..." else "CrO₂ HIGH BIAS",
                style = MaterialTheme.typography.labelMedium,
                color = if (errorMessage != null) MaterialTheme.colorScheme.onError
                else MaterialTheme.colorScheme.onTertiary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    VinylLoader(size = 34.dp)
                } else if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "79",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title.ifBlank { "No Tape Inserted" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = errorMessage ?: artist.ifBlank { "WaveSync Hi-Fi Deck" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (errorMessage != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .retroChassisCard(cornerRadius = 6.dp)
                .background(
                    color = Color(0xFF100C0A),
                    shape = RoundedCornerShape(6.dp)
                )
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val primaryColor = MaterialTheme.colorScheme.primary
            val rimColor = MaterialTheme.colorScheme.onSurfaceVariant
            val tapePackColor = Color(0xFF3E2417)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftCenter = Offset(size.width * 0.24f, size.height * 0.5f)
                val rightCenter = Offset(size.width * 0.76f, size.height * 0.5f)

                val minRadius = size.minDimension * 0.22f
                val maxRadius = size.minDimension * 0.44f
                val leftTapeRadius = maxRadius - (maxRadius - minRadius) * clampedProgress
                val rightTapeRadius = minRadius + (maxRadius - minRadius) * clampedProgress

                drawCircle(color = tapePackColor, radius = leftTapeRadius, center = leftCenter)
                drawCircle(color = tapePackColor, radius = rightTapeRadius, center = rightCenter)

                drawSpoolHub(leftCenter, minRadius * 0.85f, activeAngle, primaryColor, rimColor)
                drawSpoolHub(rightCenter, minRadius * 0.85f, activeAngle, primaryColor, rimColor)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpoolHub(
    center: Offset,
    hubRadius: Float,
    angleDegrees: Float,
    spokeColor: Color,
    rimColor: Color,
) {
    drawCircle(color = Color(0xFF1B1512), radius = hubRadius, center = center)
    drawCircle(
        color = rimColor,
        radius = hubRadius,
        center = center,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
    )
    rotate(degrees = angleDegrees, pivot = center) {
        for (i in 0 until 6) {
            val rad = Math.toRadians((i * 60).toDouble())
            val start = Offset(
                x = center.x + (hubRadius * 0.35f * cos(rad)).toFloat(),
                y = center.y + (hubRadius * 0.35f * sin(rad)).toFloat()
            )
            val end = Offset(
                x = center.x + (hubRadius * 0.88f * cos(rad)).toFloat(),
                y = center.y + (hubRadius * 0.88f * sin(rad)).toFloat()
            )
            drawLine(
                color = spokeColor,
                start = start,
                end = end,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckPlayingPreview() {
    WaveSyncTheme {
        CassetteDeck(
            title = "Midnight FM Analog Drive",
            artist = "The Chrome Tapes",
            artworkUrl = null,
            isPlaying = true,
            progress = 0.38f,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckPausedPreview() {
    WaveSyncTheme {
        CassetteDeck(
            title = "Midnight FM Analog Drive",
            artist = "The Chrome Tapes",
            artworkUrl = null,
            isPlaying = false,
            progress = 0.38f,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckLoadingPreview() {
    WaveSyncTheme {
        CassetteDeck(
            title = "Cueing Track...",
            artist = "WaveSync Hi-Fi",
            artworkUrl = null,
            isPlaying = false,
            progress = 0f,
            isLoading = true,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun CassetteDeckErrorPreview() {
    WaveSyncTheme {
        CassetteDeck(
            title = "Unreachable Stream",
            artist = "Unknown Artist",
            artworkUrl = null,
            isPlaying = false,
            progress = 0f,
            errorMessage = "Audio stream unavailable",
            modifier = Modifier.padding(16.dp)
        )
    }
}
