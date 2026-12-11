# WaveSync v2 (Hi-Fi '79) Drop-In Implementation Guide

## Included Files (Phases 0–4)
1. **Phase 0 (`metrics/PlaybackMetricsLogger.kt`)**: Logs `tap`, `source_resolved`, `player_ready`, and `first_audio` with median & p95 statistics.
2. **Phase 1 (`audio/AudioSourceResolver.kt`, `service/AudioCacheProvider.kt`, `service/WaveSyncPlayerFactory.kt`)**:
   - `HybridAudioSourceResolver` prioritizes direct `audioUrl` streams (Option A) with zero extraction overhead and falls back to your existing YouTube stream extractor when `audioUrl` is null.
   - `WaveSyncPlayerFactory` configures `DefaultLoadControl` (`bufferForPlaybackMs = 1000`), `ExoPlayer.PreloadConfiguration`, and `SimpleCache` (`250 MB` LRU disk cache) for direct streams.
3. **Phase 2 (`ui/theme/Color.kt`, `Type.kt`, `Theme.kt`)**: Complete Hi-Fi '79 color scheme, Google Fonts (`Righteous`, `Space Grotesk`, `VT323`), 6 dp / 12 dp shapes, and `LocalReduceMotion` accessibility check.
4. **Phase 3 (`ui/components/retro/`)**: Stateless components (`CassetteDeck`, `PianoKeyTransport`, `TunerScrubber`, `TapeCounter`, `VuMeter`, `VinylLoader`, `StereoMiniPlayer`, `MixtapeCard`, `TrackRow`, `QueueTray`) with TalkBack semantics and `@Preview` states.
5. **Phase 4 (`service/SleepTimerController.kt`, `data/Models.kt`)**: Sleep timer with 10-second volume & speed tape-wind-down fade, plus `playCount` and `lastPlayedAt` fields for Recently Played / Most Played sorting.

## Required `firestore.rules` Update
If you persist `audioUrl`, `playCount`, or `lastPlayedAt` on track documents, add them to your `hasOnly([...])` list in `firestore.rules`:
```javascript
request.resource.data.keys().hasOnly([
  'id', 'title', 'artist', 'artworkUrl', 'durationMs',
  'audioUrl', 'youtubeVideoId', 'playCount', 'lastPlayedAt'
])
```
