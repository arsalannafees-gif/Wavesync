package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun TunerScrubber(
    progress: Float,
    spokenTimeDescription: String,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val activeTickColor = MaterialTheme.colorScheme.primary
    val needleColor = MaterialTheme.colorScheme.tertiary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(fraction)
                }
            }
            .semantics {
                contentDescription = "Playback scrubber, $spokenTimeDescription"
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
                setProgress { target ->
                    onSeek(target.coerceIn(0f, 1f))
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val tickCount = 41
            val step = size.width / (tickCount - 1)
            val needleX = size.width * clamped

            for (i in 0 until tickCount) {
                val x = i * step
                val isMajor = i % 5 == 0
                val tickHeight = if (isMajor) size.height * 0.55f else size.height * 0.30f
                val topY = (size.height - tickHeight) / 2f
                drawLine(
                    color = if (x <= needleX) activeTickColor else tickColor,
                    start = Offset(x, topY),
                    end = Offset(x, topY + tickHeight),
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            // Amber/tangerine tuning needle
            drawLine(
                color = needleColor,
                start = Offset(needleX, 0f),
                end = Offset(needleX, size.height),
                strokeWidth = 3.dp.toPx()
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun TunerScrubberPreview() {
    WaveSyncTheme {
        TunerScrubber(
            progress = 0.42f,
            spokenTimeDescription = "1 minute 45 seconds of 4 minutes",
            onSeek = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
