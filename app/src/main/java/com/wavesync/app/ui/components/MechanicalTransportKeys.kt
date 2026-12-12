package com.wavesync.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavesync.app.ui.theme.*

@Composable
fun MechanicalTransportBar(
    isPlaying: Boolean,
    isShuffle: Boolean,
    onPrevious: () -> Unit,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onStop: () -> Unit,
    onFastForward: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(RecessWell, RoundedCornerShape(10.dp))
            .border(1.dp, AluminumBorder, RoundedCornerShape(10.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TransportKey(
            label = "PREV",
            icon = Icons.Rounded.SkipPrevious,
            isLatched = false,
            accentColor = SilkscreenWhite,
            onClick = onPrevious,
            modifier = Modifier.weight(1f)
        )
        TransportKey(
            label = "REW",
            icon = Icons.Rounded.FastRewind,
            isLatched = false,
            accentColor = SilkscreenWhite,
            onClick = onRewind,
            modifier = Modifier.weight(1f)
        )
        TransportKey(
            label = if (isPlaying) "PAUSE" else "PLAY",
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            isLatched = isPlaying,
            accentColor = PowerLedGreen,
            onClick = onPlayPause,
            modifier = Modifier.weight(1.25f)
        )
        TransportKey(
            label = "STOP",
            icon = Icons.Rounded.Stop,
            isLatched = !isPlaying,
            accentColor = AmberPhosphor,
            onClick = onStop,
            modifier = Modifier.weight(1f)
        )
        TransportKey(
            label = "FF",
            icon = Icons.Rounded.FastForward,
            isLatched = false,
            accentColor = SilkscreenWhite,
            onClick = onFastForward,
            modifier = Modifier.weight(1f)
        )
        TransportKey(
            label = "NEXT",
            icon = Icons.Rounded.SkipNext,
            isLatched = isShuffle,
            accentColor = AmberPhosphor,
            onClick = onNext,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun TransportKey(
    label: String,
    icon: ImageVector,
    isLatched: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val topBevel by animateDpAsState(
        targetValue = if (isPressed || isLatched) 5.dp else 1.dp,
        label = "key_travel"
    )

    Column(
        modifier = modifier
            .height(64.dp)
            .padding(top = topBevel)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (isLatched) {
                        listOf(Color(0xFF23201D), Color(0xFF332F2B))
                    } else {
                        listOf(Color(0xFF47423C), Color(0xFF282522))
                    }
                )
            )
            .border(
                width = 1.dp,
                color = if (isLatched) accentColor.copy(alpha = 0.7f) else AluminumHighlight,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
            .semantics {
                role = Role.Button
                contentDescription = "Mechanical $label button"
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Status Indicator LED
        Box(
            modifier = Modifier
                .size(5.dp)
                .background(
                    if (isLatched) accentColor else Color(0xFF1A1816),
                    CircleShape
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isLatched) accentColor else SilkscreenWhite,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 8.sp,
            letterSpacing = 0.8.sp,
            color = if (isLatched) accentColor else SilkscreenMuted
        )
    }
}
