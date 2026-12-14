package com.aistudio.wavesync.qrmzkx.model

data class TrackItem(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUrl: String = "",
    val streamUrl: String = "",
    val audioUrl: String = "",
    val tapeSide: String = "SIDE A • TYPE II CrO2",
    val durationMs: Long = 0L,
    val isFavorite: Boolean = false,
    val accentHex: Long = 0xFFFF9E2C
) {
    val resolvedUrl: String get() = streamUrl.ifBlank { audioUrl }
}

data class PlaylistItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val tracks: List<TrackItem> = emptyList()
)

data class PlaylistPreviewMeta(
    val thumbnails: List<String> = emptyList(),
    val totalCount: Int = 0
)

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val audioBackendUrl: String = ""
)

data class PlaybackMetrics(
    val sourceType: String = "STANDBY",
    val resolveLatencyMs: Long = 0L,
    val cacheHit: Boolean = false,
    val cacheUsedMb: Float = 0f,
    val cacheMaxMb: Float = 250f
)

val DefaultRetroTracks = listOf(
    TrackItem(
        id = "ws_01",
        title = "Midnight FM Tokyo",
        artist = "Koji & The Analog Trio",
        album = "Direct-to-Tape Sessions",
        artworkUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=400",
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
        tapeSide = "SIDE A • TYPE II CrO2",
        durationMs = 214_000L,
        accentHex = 0xFFFF9E2C
    ),
    TrackItem(
        id = "ws_02",
        title = "Brushed Aluminum Dreams",
        artist = "Vanguard 1979",
        album = "Solid State",
        artworkUrl = "https://images.unsplash.com/photo-1470225620780-dba8ba36b745?w=400",
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
        tapeSide = "SIDE A • DOLBY B NR",
        durationMs = 189_000L,
        accentHex = 0xFFE85D2A
    ),
    TrackItem(
        id = "ws_03",
        title = "Warm Phosphor Glow",
        artist = "Sora Takahashi",
        album = "Late Night Reel",
        artworkUrl = "https://images.unsplash.com/photo-1514525253161-7a46d19cd819?w=400",
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
        tapeSide = "SIDE B • METAL IV",
        durationMs = 246_000L,
        accentHex = 0xFFFFB03A
    ),
    TrackItem(
        id = "ws_04",
        title = "Capstan Drive",
        artist = "Circuitry West",
        album = "Stereo Master",
        artworkUrl = "https://images.unsplash.com/photo-1493225457124-a3eb161ffa5f?w=400",
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
        tapeSide = "SIDE B • TYPE II CrO2",
        durationMs = 202_000L,
        accentHex = 0xFF39E75F
    )
)
