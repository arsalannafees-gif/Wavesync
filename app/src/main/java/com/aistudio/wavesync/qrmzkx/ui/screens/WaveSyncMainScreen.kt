package com.aistudio.wavesync.qrmzkx.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.wavesync.qrmzkx.ui.RetroTab
import com.aistudio.wavesync.qrmzkx.ui.WaveSyncViewModel
import com.aistudio.wavesync.qrmzkx.ui.components.retro.*
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun WaveSyncMainScreen(
    viewModel: WaveSyncViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val progress = if (state.durationMs > 0L) state.positionMs.toFloat() / state.durationMs.toFloat() else 0f

    Surface(modifier = Modifier.fillMaxSize(), color = ChassisObsidian) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(9.dp).background(PowerLedGreen, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("WAVESYNC • HI-FI '79", style = MaterialTheme.typography.headlineMedium, fontSize = 17.sp)
                        Text("STEREO DECK • ${state.userLabel}", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (state.dolbyNrEnabled) AmberPhosphor else RecessWell)
                        .border(1.dp, AluminumHighlight, RoundedCornerShape(4.dp))
                        .clickable { viewModel.toggleDolbyNr() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (state.dolbyNrEnabled) "NR: ON" else "NR: OFF",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = if (state.dolbyNrEnabled) EngravedDark else SilkscreenMuted
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RecessWell, RoundedCornerShape(6.dp))
                    .border(1.dp, AluminumBorder, RoundedCornerShape(6.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    RetroTab.DECK to "DECK",
                    RetroTab.PLAYLISTS to "REELS",
                    RetroTab.SEARCH to "TUNER",
                    RetroTab.SYNC to "SYNC"
                ).forEach { (tab, label) ->
                    val selected = state.activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (selected) FaceplateBrushed else RecessWell)
                            .border(
                                1.dp,
                                if (selected) AmberPhosphor else AluminumHighlight.copy(alpha = 0.3f),
                                RoundedCornerShape(4.dp)
                            )
                            .clickable { viewModel.setTab(tab) }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (selected) AmberGlow else SilkscreenMuted
                        )
                    }
                }
            }

            when (state.activeTab) {
                RetroTab.SEARCH -> {
                    YouTubeSearchScreen(
                        query = state.searchQuery,
                        results = state.searchResults,
                        onQueryChange = viewModel::updateSearch,
                        onSelectTrack = viewModel::playExternalTrack,
                        modifier = Modifier.weight(1f)
                    )
                }

                RetroTab.PLAYLISTS -> {
                    Text("MASTER TAPE REELS", style = MaterialTheme.typography.labelSmall)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessWell)
                            .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.playlists) { playlist ->
                            MixtapeCard(
                                playlist = playlist,
                                onClick = { viewModel.loadPlaylist(playlist) }
                            )
                        }
                    }
                }

                RetroTab.SYNC -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(RecessWell)
                            .border(1.dp, AluminumBorder, RoundedCornerShape(8.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "CLOUD & CACHE TELEMETRY",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = AmberGlow
                        )
                        Text("ACTIVE PROFILE: ${state.userLabel}", color = SilkscreenWhite, fontSize = 13.sp)
                        Text(
                            text = "DISK CACHE: ${String.format(Locale.US, "%.2f", state.metrics.cacheUsedMb)} / 250.00 MB",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = PowerLedGreen
                        )
                        state.authStatusMessage?.let {
                            Text(text = it, color = AmberPhosphor, fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = viewModel::triggerGoogleSignIn,
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPhosphor, contentColor = EngravedDark)
                            ) {
                                Text("GOOGLE SYNC", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = viewModel::signOut,
                                colors = ButtonDefaults.buttonColors(containerColor = FaceplateBrushed, contentColor = SilkscreenWhite)
                            ) {
                                Text("SIGN OUT", fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }

                RetroTab.DECK -> {
                    StereoVuMeterBank(leftLevel = state.vuLeft, rightLevel = state.vuRight)
                    CassetteDeck(track = state.currentTrack, isPlaying = state.isPlaying, progress = progress)
                    VfdDisplayPanel(
                        positionMs = state.positionMs,
                        durationMs = state.durationMs,
                        metrics = state.metrics,
                        dolbyNrEnabled = state.dolbyNrEnabled,
                        onSeek = viewModel::seekToFraction
                    )
                    MechanicalTransportBar(
                        isPlaying = state.isPlaying,
                        onPrevious = viewModel::previousTrack,
                        onRewind = { viewModel.seekRelative(-10_000L) },
                        onPlayPause = viewModel::togglePlayPause,
                        onStop = viewModel::stopPlayback,
                        onFastForward = { viewModel.seekRelative(10_000L) },
                        onNext = viewModel::nextTrack
                    )
                    Text("PROGRAM TAPE RACK (${state.tracks.size} REELS)", style = MaterialTheme.typography.labelSmall)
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
                            StereoTapeQueueRow(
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
    }
}
