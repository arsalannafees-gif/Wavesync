# WaveSync v2 (Hi-Fi '79) — Option A Complete Implementation Guide

## Overview
This package implements **Phases 0–4** of the WaveSync v2 specification using **Option A** (own/licensed `audioUrl` streams and local device audio files via `LicensedAudioSourceResolver`, with zero YouTube stream extraction) and the complete **Hi-Fi '79 Retro UI** (`WaveSyncTheme`, all 10 retro components with `@Preview` states, and `WaveSyncApp`).

## Package Structure
- `metrics/PlaybackMetricsLogger.kt` — Phase 0 baseline & post-optimization latency tracking (`tap`, `source_resolved`, `player_ready`, `first_audio` with median & p95 reporting).
- `audio/AudioSourceResolver.kt` — Phase 1 Option A `LicensedAudioSourceResolver` supporting HTTPS licensed streams (`DirectStream`) and local `content://` / `file://` audio (`LocalFile`).
- `service/AudioCacheProvider.kt` — Phase 1 250 MB Media3 `SimpleCache` + `CacheDataSource.Factory` for instant offline/repeat playback of licensed tracks.
- `service/WaveSyncPlayerFactory.kt` — Phase 1 single `ExoPlayer` builder with `bufferForPlaybackMs = 1000`, `PreloadConfiguration`, and audio session ID callback for `VuMeter`.
- `service/SleepTimerController.kt` — Phase 4 "tape runs out" sleep timer (10-second smooth volume + playback speed wind-down fade).
- `data/Models.kt` — Phase 4 `Track`, `Playlist`, and `PlaybackSnapshot` models with `playCount`, `lastPlayedAt`, `isFavorite`, and `audioUrl`.
- `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` — Phase 2 Hi-Fi '79 palette, self-contained typography (zero external font certificate dependencies), 6 dp / 12 dp shapes, and `LocalReduceMotion` accessibility detection.
- `ui/components/retro/` — Phase 3 stateless retro components (`RetroModifiers.kt`, `CassetteDeck.kt`, `PianoKeyTransport.kt`, `TunerScrubber.kt`, `TapeCounterAndMeters.kt`, `StereoListAndQueueComponents.kt`) with `@Preview` coverage for playing, paused, loading, and error states.
- `ui/screens/LibrarySearchScreen.kt` — Phase 4 search across all mixtapes and tracks.
- `ui/WaveSyncApp.kt` — Complete drop-in Compose root host connecting Mixtapes, Search, Up Next Queue, Mini Player, Full Cassette Deck Sheet, Recently Played, Most Played, and Sleep Timer.

## Wiring in `MainActivity.kt`
```kotlin
WaveSyncApp(
    playlists = playlistsState,
    allTracks = allTracksState,
    currentTrack = currentTrackState,
    queue = queueState,
    isPlaying = isPlayingState,
    isBuffering = isBufferingState,
    playbackError = playbackErrorState,
    positionMs = positionMsState,
    durationMs = durationMsState,
    shuffleEnabled = shuffleState,
    repeatMode = repeatModeState,
    sleepTimerRemainingMs = sleepTimerRemainingMsState,
    onPlayTrack = { track, contextQueue -> viewModel.playTrack(track, contextQueue) },
    onPlayPause = { viewModel.togglePlayPause() },
    onNext = { viewModel.skipNext() },
    onPrevious = { viewModel.skipPrevious() },
    onSeekTo = { ms -> viewModel.seekTo(ms) },
    onToggleShuffle = { viewModel.toggleShuffle() },
    onCycleRepeat = { viewModel.cycleRepeat() },
    onMoveQueueItem = { from, to -> viewModel.moveQueueItem(from, to) },
    onRemoveQueueItem = { index -> viewModel.removeQueueItem(index) },
    onToggleFavorite = { track -> viewModel.toggleFavorite(track) },
    onStartSleepTimer = { minutes -> viewModel.startSleepTimer(minutes) },
    onCancelSleepTimer = { viewModel.cancelSleepTimer() },
)
```

## Required `firestore.rules` Update
If you persist `audioUrl`, `playCount`, `lastPlayedAt`, or `isFavorite` on Firestore track documents, include them in your `hasOnly([...])` allow-list:
```javascript
request.resource.data.keys().hasOnly([
  'id', 'title', 'artist', 'artworkUrl', 'durationMs',
  'audioUrl', 'playCount', 'lastPlayedAt', 'isFavorite'
])
```
