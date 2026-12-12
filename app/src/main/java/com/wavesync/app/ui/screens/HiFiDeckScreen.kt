package com.wavesync.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wavesync.app.model.Track
import com.wavesync.app.ui.components.*
import com.wavesync.app.ui.theme.*

@Composable
fun HiFiDeckScreen(
    viewModel: WaveSyncViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val progress = if (state.durationMs > 0L) {
        state.positionMs.toFloat() / state.durationMs.toFloat()
    } else 0f

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ChassisObsidian
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(FaceplateBrushed, FaceplateDark, FaceplateBrushed)
                    )
                )
                .border(1.5.dp, AluminumBorder, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Engraved Brushed Aluminum Header Plate
            FaceplateHeader(
                userLabel = state.userLabel,
                dolbyNrEnabled = state.dolbyNrEnabled,
                onToggleDolby = viewModel::toggleDolbyNr
            )

            // Twin Analog VU Meters
            StereoVuMeterBank(
                leftLevel = state.vuLeft,
                rightLevel = state.vuRight
            )

            // Motorized Cassette Deck Window
            CassetteDeckView(
                track = state.currentTrack,
                isPlaying = state.isPlaying,
                progress = progress
            )

            // VFD Tape Counter + Cache Latency Telemetry
            VfdDisplayPanel(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                metrics = state.metrics,
                dolbyNrEnabled = state.dolbyNrEnabled,
                onSeek = viewModel::seekToFraction
            )

            // Tactile Mechanical Transport Keys
            MechanicalTransportBar(
                isPlaying = state.isPlaying,
                isShuffle = state.isShuffle,
                onPrevious = viewModel::previousTrack,
                onRewind = { viewModel.seekRelative(-10_000L) },
                onPlayPause = viewModel::togglePlayPause,
                onStop = viewModel::stopPlayback,
                onFastForward = { viewModel.seekRelative(10_000L) },
                onNext = viewModel::nextTrack
            )

            // Firestore / Local Tape Library Rack
            Text(
                text = "PROGRAM TAPE RACK (${state.tracks.size} REELS)",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 2.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RecessWell)
                    .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(state.tracks) { index, track ->
                    TapeRackRow(
                        index = index + 1,
                        track = track,
                        isSelected = index == state.currentIndex,
                        onClick = { viewModel.selectTrack(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FaceplateHeader(
    userLabel: String,
    dolbyNrEnabled: Boolean,
    onToggleDolby: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .background(PowerLedGreen, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "WAVESYNC • HI-FI '79",
                    style = MaterialTheme.typography.headlineMedium,
                    fontSize = 17.sp
                )
                Text(
                    text = "STEREO CASSETTE DECK • $userLabel",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp
                )
            }
        }

        // Physical Toggle Switch for Dolby NR
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(if (dolbyNrEnabled) AmberPhosphor else RecessWell)
                .border(1.dp, AluminumHighlight, RoundedCornerShape(4.dp))
                .clickable(onClick = onToggleDolby)
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (dolbyNrEnabled) "NR: ON" else "NR: OFF",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = if (dolbyNrEnabled) EngravedDark else SilkscreenMuted
            )
        }
    }
}

@Composable
private fun TapeRackRow(
    index: Int,
    track: Track,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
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
                text = String.format("%02d", index),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (isSelected) AmberGlow else SilkscreenMuted
            )
            Spacer(Modifier.width(10.dp))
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
