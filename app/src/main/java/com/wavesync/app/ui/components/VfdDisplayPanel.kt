package com.wavesync.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavesync.app.model.PlaybackMetrics
import com.wavesync.app.ui.theme.*
import java.util.Locale

@Composable
fun VfdDisplayPanel(
    positionMs: Long,
    durationMs: Long,
    metrics: PlaybackMetrics,
    dolbyNrEnabled: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0C0B))
            .border(1.5.dp, AluminumBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // VFD Tape Counter
            Column {
                Text(
                    text = "TAPE COUNTER",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = AmberPhosphor.copy(alpha = 0.65f)
                )
                Text(
                    text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 1.2.sp,
                    color = AmberGlow
                )
            }

            // Audio Architecture & Cache Telemetry Badges
            Column(horizontalAlignment = Alignment.End) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VfdBadge(
                        text = if (dolbyNrEnabled) "DOLBY NR" else "DIRECT",
                        active = dolbyNrEnabled
                    )
                    VfdBadge(
                        text = if (metrics.cacheHit) "CACHE HIT" else metrics.sourceType,
                        active = true
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "LAT ${metrics.resolveLatencyMs}ms • CACHE ${String.format(Locale.US, "%.1f", metrics.cacheUsedMb)}/250MB",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = PowerLedGreen.copy(alpha = 0.85f)
                )
            }
        }

        Slider(
            value = progress,
            onValueChange = onSeek,
            colors = SliderDefaults.colors(
                thumbColor = AmberGlow,
                activeTrackColor = AmberPhosphor,
                inactiveTrackColor = Color(0xFF26231F)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        )
    }
}

@Composable
private fun VfdBadge(text: String, active: Boolean) {
    Box(
        modifier = Modifier
            .border(
                1.dp,
                if (active) AmberPhosphor else SilkscreenMuted.copy(alpha = 0.4f),
                RoundedCornerShape(3.dp)
            )
            .padding(horizontal = 5.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            color = if (active) AmberGlow else SilkscreenMuted
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
