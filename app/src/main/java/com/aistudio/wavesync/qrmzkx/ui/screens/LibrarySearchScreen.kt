package com.aistudio.wavesync.qrmzkx.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.aistudio.wavesync.qrmzkx.data.Playlist
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.ui.components.retro.TrackRow
import com.aistudio.wavesync.qrmzkx.ui.components.retro.retroChassisCard
import com.aistudio.wavesync.qrmzkx.ui.theme.WaveSyncTheme

@Composable
fun LibrarySearchSection(
    playlists: List<Playlist>,
    allTracks: List<Track>,
    currentTrackId: String?,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var query by remember { mutableStateOf("") }

    val combinedCatalog = remember(playlists, allTracks) {
        val map = LinkedHashMap<String, Track>()
        allTracks.forEach { map[it.id] = it }
        playlists.flatMap { it.tracks }.forEach { map.putIfAbsent(it.id, it) }
        map.values.toList()
    }

    val filteredTracks = remember(query, combinedCatalog) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) combinedCatalog
        else combinedCatalog.filter {
            it.title.contains(trimmed, ignoreCase = true) ||
                it.effectiveArtist.contains(trimmed, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "TAPE CATALOG SEARCH",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = {
                Text(
                    text = "Search across all mixtapes & tracks...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search catalog",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = RoundedCornerShape(6.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .retroChassisCard(cornerRadius = 6.dp)
        )

        if (filteredTracks.isEmpty()) {
            Text(
                text = "No matching tracks found in your mixtapes.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filteredTracks, key = { idx, t -> "${t.id}_$idx" }) { index, track ->
                    TrackRow(
                        index = index,
                        track = track,
                        isCurrentTrack = track.id == currentTrackId,
                        onClick = { onPlayTrack(track, filteredTracks) },
                        onMoreClick = { onMoreClick(track) }
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF17120F)
@Composable
private fun LibrarySearchSectionPreview() {
    WaveSyncTheme {
        LibrarySearchSection(
            playlists = emptyList(),
            allTracks = listOf(
                Track(id = "1", title = "Sunset Analog FM", artist = "Tape Collective", durationMs = 210_000L),
                Track(id = "2", title = "Velvet Turntable", artist = "Hi-Fi '79", durationMs = 185_000L)
            ),
            currentTrackId = "1",
            onPlayTrack = { _, _ -> },
            onMoreClick = {}
        )
    }
}
