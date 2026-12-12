package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun PianoKeyTransport(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .retroChassisCard(cornerRadius = 6.dp)
            .background(
                color = Color(0xFF130F0C),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PianoKeyButton(
            label = "SHUF",
            icon = Icons.Rounded.Shuffle,
            contentDescription = "Toggle shuffle",
            isLatched = shuffleEnabled,
            onClick = onShuffleClick,
            modifier = Modifier.weight(0.85f)
        )
        PianoKeyButton(
            label = "REW",
            icon = Icons.Rounded.SkipPrevious,
            contentDescription = "Previous track",
            isLatched = false,
            onClick = onPreviousClick,
            modifier = Modifier.weight(1f)
        )
        PianoKeyButton(
            label = if (isPlaying) "PAUSE" else "PLAY",
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            isLatched = isPlaying,
            isPrimary = true,
            onClick = onPlayPauseClick,
            modifier = Modifier.weight(1.3f)
        )
        PianoKeyButton(
            label = "FF",
            icon = Icons.Rounded.SkipNext,
            contentDescription = "Next track",
            isLatched = false,
            onClick = onNextClick,
            modifier = Modifier.weight(1f)
        )
        PianoKeyButton(
            label = "RPT",
            icon = if (repeatMode == 1) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            contentDescription = "Cycle repeat mode",
            isLatched = repeatMode != 0,
            onClick = onRepeatClick,
            modifier = Modifier.weight(0.85f)
        )
    }
}

@Composable
private fun PianoKeyButton(
    label: String,
    icon: ImageVector,
    contentDescription: String,
    isLatched: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val depressionOffset by animateDpAsState(
        targetValue = if (isPressed || isLatched) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 80),
        label = "key_travel"
    )

    val keyFaceColor = when {
        isPrimary && isLatched -> MaterialTheme.colorScheme.primary
        isPrimary -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surface
    }
    val contentColor = when {
        isPrimary && isLatched -> MaterialTheme.colorScheme.onPrimary
        isLatched -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 58.dp)
            .offset(y = depressionOffset)
            .clip(RoundedCornerShape(4.dp))
            .background(keyFaceColor)
            .retroChassisCard(cornerRadius = 4.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (isLatched) MaterialTheme.colorScheme.secondary
                        else Color.White.copy(alpha = 0.14f)
                    )
            )
            Spacer(modifier = Modifier.height(3.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun PianoKeyTransportPlayingPreview() {
    WaveSyncTheme {
        PianoKeyTransport(
            isPlaying = true,
            shuffleEnabled = true,
            repeatMode = 0,
            onPreviousClick = {},
            onPlayPauseClick = {},
            onNextClick = {},
            onShuffleClick = {},
            onRepeatClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun PianoKeyTransportPausedPreview() {
    WaveSyncTheme {
        PianoKeyTransport(
            isPlaying = false,
            shuffleEnabled = false,
            repeatMode = 1,
            onPreviousClick = {},
            onPlayPauseClick = {},
            onNextClick = {},
            onShuffleClick = {},
            onRepeatClick = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
