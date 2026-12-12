package com.aistudio.wavesync.qrmzkx.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.data.Playlist
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.data.YouTubeSearchResult
import com.aistudio.wavesync.qrmzkx.ui.components.retro.CassetteDeck
import com.aistudio.wavesync.qrmzkx.ui.components.retro.MixtapeCard
import com.aistudio.wavesync.qrmzkx.ui.components.retro.PianoKeyTransport
import com.aistudio.wavesync.qrmzkx.ui.components.retro.QueueTray
import com.aistudio.wavesync.qrmzkx.ui.components.retro.StereoMiniPlayer
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TapeCounter
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TrackRow
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TunerScrubber
import com.aistudio.wavesync.qrmzkx.ui.components.retro.VuMeter
import com.aistudio.wavesync.qrmzkx.ui.screens.YouTubeSearchSection
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaveSyncApp(
    playlists: List<Playlist>,
    recentTracks: List<Track>,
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
    onSearchYouTube: suspend (String) -> List<YouTubeSearchResult>,
    onAddTrackToPlaylist: (playlistId: String, track: Track) -> Unit,
    onCreatePlaylistAndAdd: (playlistTitle: String, track: Track) -> Unit,
    onMoveQueueItem: (fromIndex: Int, toIndex: Int) -> Unit,
    onRemoveQueueItem: (index: Int) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    leftVuLevel: Float = if (isPlaying) 0.72f else 0f,
    rightVuLevel: Float = if (isPlaying) 0.65f else 0f,
) {
    WaveSyncTheme {
        var selectedTab by remember { mutableIntStateOf(0) }
        var selectedPlaylist by remember { mutableStateOf<Playlist?>(null) }
        var showDeckSheet by remember { mutableStateOf(false) }

        var searchQuery by remember { mutableStateOf("") }
        var searchResults by remember { mutableStateOf<List<YouTubeSearchResult>>(emptyList()) }
        var isSearching by remember { mutableStateOf(false) }
        var searchError by remember { mutableStateOf<String?>(null) }
        val scope = rememberCoroutineScope()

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
                            icon = { Icon(Icons.Rounded.Search, contentDescription = "YouTube Search") },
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
                                recentTracks = recentTracks,
                                currentTrackId = currentTrack?.id,
                                onSelectPlaylist = { selectedPlaylist = it },
                                onPlayTrack = { track -> onPlayTrack(track, recentTracks) },
                                onMoreClick = { onToggleFavorite(it) }
                            )
                        }
                    }

                    1 -> {
                        YouTubeSearchSection(
                            query = searchQuery,
                            results = searchResults,
                            playlists = playlists,
                            isSearching = isSearching,
                            errorMessage = searchError,
                            onQueryChange = { searchQuery = it },
                            onSubmitSearch = { q ->
                                if (q.isNotBlank()) {
                                    scope.launch {
                                        isSearching = true
                                        searchError = null
                                        runCatching { onSearchYouTube(q) }
                                            .onSuccess { searchResults = it }
                                            .onFailure { searchError = it.message ?: "Search failed" }
                                        isSearching = false
                                    }
                                }
                            },
                            onPlayTrack = { track -> onPlayTrack(track, listOf(track)) },
                            onAddTrackToPlaylist = onAddTrackToPlaylist,
                            onCreatePlaylistAndAdd = onCreatePlaylistAndAdd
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
                        progress = progress
                    )

                    VuMeter(
                        leftLevel = leftVuLevel,
                        rightLevel = rightVuLevel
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

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun LibraryHomeSection(
    playlists: List<Playlist>,
    recentTracks: List<Track>,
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
            Text(
                text = "RECENTLY PLAYED",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        itemsIndexed(recentTracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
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
                androidx.compose.material3.TextButton(onClick = onBack) {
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
