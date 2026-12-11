package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun PianoKeyTransport(
    isPlaying: Boolean,
    isLoading: Boolean,
    shuffleEnabled: Boolean,
    repeatEnabled: Boolean,
    onToggleShuffle: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onToggleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MechanicalKey(
            icon = Icons.Rounded.Shuffle,
            contentDesc = if (shuffleEnabled) "Shuffle on" else "Shuffle off",
            latched = shuffleEnabled,
            accentTeal = true,
            onClick = onToggleShuffle
        )
        MechanicalKey(
            icon = Icons.Rounded.SkipPrevious,
            contentDesc = "Previous track",
            latched = false,
            onClick = onPrevious
        )
        MechanicalKey(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDesc = if (isPlaying) "Pause" else "Play",
            latched = isPlaying,
            isPrimaryPlayKey = true,
            isLoading = isLoading,
            onClick = onPlayPause,
            modifier = Modifier.weight(1.3f)
        )
        MechanicalKey(
            icon = Icons.Rounded.SkipNext,
            contentDesc = "Next track",
            latched = false,
            onClick = onNext
        )
        MechanicalKey(
            icon = Icons.Rounded.Repeat,
            contentDesc = if (repeatEnabled) "Repeat on" else "Repeat off",
            latched = repeatEnabled,
            accentTeal = true,
            onClick = onToggleRepeat
        )
    }
}

@Composable
private fun MechanicalKey(
    icon: ImageVector,
    contentDesc: String,
    latched: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimaryPlayKey: Boolean = false,
    accentTeal: Boolean = false,
    isLoading: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    val isDown = pressed || latched
    val keyBg = when {
        isPrimaryPlayKey && isDown -> MaterialTheme.colorScheme.primary
        accentTeal && latched -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val iconTint = when {
        isPrimaryPlayKey && isDown -> MaterialTheme.colorScheme.onPrimary
        accentTeal && latched -> MaterialTheme.colorScheme.onSecondary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 52.dp)
            .graphicsLayer {
                translationY = if (isDown) 2.dp.toPx() else 0f
            }
            .retroChassisCard(
                cornerRadius = 6.dp,
                shadowOffset = if (isDown) 0.dp else 2.dp
            )
            .clip(RoundedCornerShape(6.dp))
            .background(keyBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        if (isLoading && isPrimaryPlayKey) {
            VinylLoader(size = 24.dp)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint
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
            isLoading = false,
            shuffleEnabled = true,
            repeatEnabled = false,
            onToggleShuffle = {},
            onPrevious = {},
            onPlayPause = {},
            onNext = {},
            onToggleRepeat = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun PianoKeyTransportLoadingPreview() {
    WaveSyncTheme {
        PianoKeyTransport(
            isPlaying = false,
            isLoading = true,
            shuffleEnabled = false,
            repeatEnabled = true,
            onToggleShuffle = {},
            onPrevious = {},
            onPlayPause = {},
            onNext = {},
            onToggleRepeat = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}
