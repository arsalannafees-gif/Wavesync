package com.aistudio.wavesync.qrmzkx.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.data.Playlist
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.ui.components.retro.CassetteDeck
import com.aistudio.wavesync.qrmzkx.ui.components.retro.MixtapeCard
import com.aistudio.wavesync.qrmzkx.ui.components.retro.PianoKeyTransport
import com.aistudio.wavesync.qrmzkx.ui.components.retro.QueueTray
import com.aistudio.wavesync.qrmzkx.ui.components.retro.StereoMiniPlayer
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TapeCounter
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TrackRow
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TunerScrubber
import com.aistudio.wavesync.qrmzkx.ui.components.retro.VuMeter
import com.aistudio.wavesync.qrmzkx.ui.components.retro.formatTime
import com.aistudio.wavesync.qrmzkx.ui.screens.LibrarySearchSection
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaveSyncApp(
    playlists: List<Playlist>,
    allTracks: List<Track>,
    currentTrack: Track?,
    queue: List<Track>,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveQueueItem: (index: Int) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    isBuffering: Boolean = false,
    playbackError: String? = null,
    sleepTimerRemainingMs: Long? = null,
    onStartSleepTimer: (Int) -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    leftVuLevel: Float = if (isPlaying) 0.72f else 0f,
    rightVuLevel: Float = if (isPlaying) 0.65f else 0f,
) {
    WaveSyncTheme {
        var selectedTab by remember { mutableIntStateOf(0) }
        var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
        var showDeckSheet by remember { mutableStateOf(false) }
        var sortFilter by remember { mutableIntStateOf(0) } // 0 = Recent, 1 = Most Played

        val displayedTracks = remember(allTracks, sortFilter) {
            when (sortFilter) {
                1 -> allTracks.sortedByDescending { it.playCount }
                else -> allTracks.sortedByDescending { it.lastPlayedAt }
            }
        }

        val progress = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                Column(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                    if (currentTrack != null) {
                        StereoMiniPlayer(
                            track = currentTrack,
                            isPlaying = isPlaying,
                            isLoading = isBuffering,
                            progress = progress,
                            onOpenDeck = { showDeckSheet = true },
                            onPlayPauseClick = onPlayPause,
                            onNextClick = onNext,
                            onFavoriteClick = { onToggleFavorite(currentTrack) },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = {
                                selectedTab = 0
                                selectedPlaylist = null
                            },
                            icon = { Icon(Icons.Rounded.LibraryMusic, contentDescription = "Mixtapes") },
                            label = { Text("MIXTAPES") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.Search, contentDescription = "Search mixtapes") },
                            label = { Text("SEARCH") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.QueueMusic, contentDescription = "Up Next Queue") },
                            label = { Text("UP NEXT") },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> {
                        val activePlaylist = selectedPlaylist
                        if (activePlaylist != null) {
                            PlaylistDetailSection(
                                playlist = activePlaylist,
                                currentTrackId = currentTrack?.id,
                                onBack = { selectedPlaylist = null },
                                onPlayTrack = { track -> onPlayTrack(track, activePlaylist.tracks) },
                                onMoreClick = { onToggleFavorite(it) }
                            )
                        } else {
                            LibraryHomeSection(
                                playlists = playlists,
                                tracks = displayedTracks,
                                sortFilter = sortFilter,
                                onSortFilterChange = { sortFilter = it },
                                currentTrackId = currentTrack?.id,
                                onSelectPlaylist = { selectedPlaylist = it },
                                onPlayTrack = { track -> onPlayTrack(track, displayedTracks) },
                                onMoreClick = { onToggleFavorite(it) }
                            )
                        }
                    }

                    1 -> {
                        LibrarySearchSection(
                            playlists = playlists,
                            allTracks = allTracks,
                            currentTrackId = currentTrack?.id,
                            onPlayTrack = onPlayTrack,
                            onMoreClick = onToggleFavorite
                        )
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "UP NEXT TAPE",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            QueueTray(
                                queue = queue,
                                currentTrackId = currentTrack?.id,
                                onSelectTrack = { track -> onPlayTrack(track, queue) },
                                onMoveUp = { idx -> if (idx > 0) onMoveQueueItem(idx, idx - 1) },
                                onMoveDown = { idx -> if (idx < queue.lastIndex) onMoveQueueItem(idx, idx + 1) },
                                onRemove = onRemoveQueueItem
                            )
                        }
                    }
                }
            }
        }

        if (showDeckSheet && currentTrack != null) {
            val deckSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showDeckSheet = false },
                sheetState = deckSheetState,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                containerColor = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "WAVESYNC HI-FI '79",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TapeCounter(positionMs = positionMs)
                    }

                    CassetteDeck(
                        title = currentTrack.title,
                        artist = currentTrack.artist,
                        artworkUrl = currentTrack.artworkUrl,
                        isPlaying = isPlaying,
                        progress = progress,
                        isLoading = isBuffering,
                        errorMessage = playbackError
                    )

                    VuMeter(
                        leftLevel = if (isPlaying) leftVuLevel else 0f,
                        rightLevel = if (isPlaying) rightVuLevel else 0f
                    )

                    TunerScrubber(
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeekFinished = onSeekTo
                    )

                    PianoKeyTransport(
                        isPlaying = isPlaying,
                        shuffleEnabled = shuffleEnabled,
                        repeatMode = repeatMode,
                        onPreviousClick = onPrevious,
                        onPlayPauseClick = onPlayPause,
                        onNextClick = onNext,
                        onShuffleClick = onToggleShuffle,
                        onRepeatClick = onCycleRepeat
                    )

                    // Sleep timer ("tape runs out" fade)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Sleep timer",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = if (sleepTimerRemainingMs != null) {
                                    "TAPE OFF IN ${formatTime(sleepTimerRemainingMs)}"
                                } else {
                                    "SLEEP TIMER"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (sleepTimerRemainingMs != null) {
                            TextButton(
                                onClick = onCancelSleepTimer,
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Text("CANCEL", color = MaterialTheme.colorScheme.error)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(15, 30, 60).forEach { mins ->
                                    TextButton(
                                        onClick = { onStartSleepTimer(mins) },
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    ) {
                                        Text("${mins}M", color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LibraryHomeSection(
    playlists: List<Playlist>,
    tracks: List<Track>,
    sortFilter: Int,
    onSortFilterChange: (Int) -> Unit,
    currentTrackId: String?,
    onSelectPlaylist: (Playlist) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "WAVESYNC",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Press play on your mixtapes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (playlists.isNotEmpty()) {
            item {
                Text(
                    text = "YOUR MIXTAPES",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        MixtapeCard(
                            title = playlist.title,
                            subtitle = playlist.subtitle.ifBlank { "C-90 Cassette" },
                            trackCount = playlist.tracks.size,
                            onClick = { onSelectPlaylist(playlist) }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = sortFilter == 0,
                    onClick = { onSortFilterChange(0) },
                    label = { Text("RECENTLY PLAYED") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
                FilterChip(
                    selected = sortFilter == 1,
                    onClick = { onSortFilterChange(1) },
                    label = { Text("MOST PLAYED") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
            TrackRow(
                index = index,
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                onClick = { onPlayTrack(track) },
                onMoreClick = { onMoreClick(track) }
            )
        }
    }
}

@Composable
private fun PlaylistDetailSection(
    playlist: Playlist,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoreClick: (Track) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${playlist.tracks.size} tracks • ${playlist.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onBack,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text("ALL TAPES", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        itemsIndexed(playlist.tracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
            TrackRow(
                index = index,
                track = track,
                isCurrentTrack = track.id == currentTrackId,
                onClick = { onPlayTrack(track) },
                onMoreClick = { onMoreClick(track) }
            )
        }
    }
}
