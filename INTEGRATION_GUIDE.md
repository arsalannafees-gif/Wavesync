# WaveSync v2 (Hi-Fi '79) Full Implementation & Wiring Guide

## Why "Nothing Changed" If You Only Copied the Folder
In the previous ZIPs, the new retro theme, components, search screen, and player factory were placed in standalone files (`ui/theme/`, `ui/components/retro/`, `ui/screens/`), so your existing `MainActivity` and screens were still rendering v1 UI until wired in.

This **v4** package includes **`ui/WaveSyncApp.kt`**, a complete, drop-in top-level Compose host (`WaveSyncApp`) that:
1. Wraps your app in `WaveSyncTheme` (Hi-Fi '79 colors, shapes, typography, zero external Google Fonts dependencies).
2. Connects **Home (Mixtapes & Tracks)**, **Tuner Search (YouTube Search + Add to Playlist)**, **Full Cassette Deck Screen** (`CassetteDeck`, `TapeCounter`, `VuMeter`, `TunerScrubber`, `PianoKeyTransport`), **StereoMiniPlayer**, and **QueueTray**.
3. Keeps your existing YouTube playback working via `HybridAudioSourceResolver` without removing YouTube support.

## Quick 2-Step Wiring in `MainActivity.kt`
Inside your `MainActivity.onCreate` `setContent { ... }`:
```kotlin
WaveSyncApp(
    playlists = playlistsState,
    recentTracks = recentTracksState,
    currentTrack = currentTrackState,
    queue = queueState,
    isPlaying = isPlayingState,
    positionMs = positionMsState,
    durationMs = durationMsState,
    shuffleEnabled = shuffleState,
    repeatMode = repeatModeState,
    onPlayTrack = { track, contextQueue -> viewModel.playTrack(track, contextQueue) },
    onPlayPause = { viewModel.togglePlayPause() },
    onNext = { viewModel.skipNext() },
    onPrevious = { viewModel.skipPrevious() },
    onSeekTo = { ms -> viewModel.seekTo(ms) },
    onToggleShuffle = { viewModel.toggleShuffle() },
    onCycleRepeat = { viewModel.cycleRepeat() },
    onSearchYouTube = { query -> viewModel.searchYouTube(query) },
    onAddTrackToPlaylist = { playlistId, track -> viewModel.addTrackToPlaylist(playlistId, track) },
    onCreatePlaylistAndAdd = { title, track -> viewModel.createPlaylistAndAdd(title, track) },
    onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
    onRemoveQueueItem = { index -> viewModel.removeQueueItem(index) },
    onToggleFavorite = { track -> viewModel.toggleFavorite(track) },
)
```

## Required `firestore.rules` Update
If you persist `audioUrl`, `playCount`, `lastPlayedAt`, or `isFavorite` on track documents, include them in your `hasOnly([...])` list:
```javascript
request.resource.data.keys().hasOnly([
  'id', 'title', 'artist', 'artworkUrl', 'durationMs',
  'audioUrl', 'youtubeVideoId', 'playCount', 'lastPlayedAt', 'isFavorite'
])
```
