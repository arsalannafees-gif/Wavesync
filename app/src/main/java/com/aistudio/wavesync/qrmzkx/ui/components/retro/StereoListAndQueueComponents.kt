package com.aistudio.wavesync.qrmzkx.ui.components.retro

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aistudio.wavesync.qrmzkx.model.PlaylistItem
import com.aistudio.wavesync.qrmzkx.model.TrackItem
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun StereoTapeQueueRow(
    index: Int,
    track: TrackItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) FaceplateBrushed else FaceplateDark)
            .border(
                width = 1.dp,
                color = if (isSelected) AmberPhosphor else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = String.format(Locale.US, "%02d", index),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (isSelected) AmberGlow else SilkscreenMuted
            )
            Spacer(Modifier.width(8.dp))
            if (track.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.dp, AluminumHighlight, RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = if (isSelected) AmberGlow else SilkscreenWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} • ${track.tapeSide}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (isSelected) {
            Text(
                text = "LOADED",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = PowerLedGreen
            )
        }
    }
}

@Composable
fun TrackRow(
    track: TrackItem,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    StereoTapeQueueRow(
        index = 1,
        track = track,
        isSelected = isSelected,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun MixtapeCard(
    playlist: PlaylistItem,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(FaceplateDark)
            .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Text(
            text = playlist.name,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = AmberGlow
        )
        Text(
            text = "${playlist.tracks.size} TRACKS • ${playlist.description}",
            fontSize = 11.sp,
            color = SilkscreenMuted
        )
    }
}

@Composable
fun QueueTray(
    tracks: List<TrackItem>,
    currentIndex: Int,
    onSelectTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(RecessWell)
            .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tracks.forEachIndexed { idx, track ->
            StereoTapeQueueRow(
                index = idx + 1,
                track = track,
                isSelected = idx == currentIndex,
                onClick = { onSelectTrack(idx) }
            )
        }
    }
}

@Composable
fun StereoMiniPlayer(
    track: TrackItem,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onExpand: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(FaceplateBrushed)
            .border(1.dp, AmberPhosphor, RoundedCornerShape(8.dp))
            .clickable(onClick = onExpand)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(track.title, color = SilkscreenWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(track.artist, color = SilkscreenMuted, fontSize = 11.sp)
        }
        Text(
            text = if (isPlaying) "PAUSE" else "PLAY",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = PowerLedGreen,
            modifier = Modifier.clickable(onClick = onTogglePlay)
        )
    }
}
