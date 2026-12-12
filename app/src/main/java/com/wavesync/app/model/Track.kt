package com.wavesync.app.model

data class Track(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val tapeSide: String = "SIDE A • CrO2 70µs",
    val durationMs: Long = 0L,
    val streamUrl: String = "",
    val accentHex: Long = 0xFFFF8C24
)

data class PlaybackMetrics(
    val sourceType: String = "STANDBY",
    val resolveLatencyMs: Long = 0L,
    val cacheHit: Boolean = false,
    val cacheUsedMb: Float = 0f,
    val cacheMaxMb: Float = 250f,
    val bitrateKbps: Int = 320
)

val SampleRetroTracks = listOf(
    Track(
        id = "ws_01",
        title = "Midnight FM Tokyo",
        artist = "Koji & The Analog Trio",
        album = "Direct-to-Tape Sessions",
        tapeSide = "SIDE A • TYPE II CrO2",
        durationMs = 214_000L,
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
        accentHex = 0xFFFF8C24
    ),
    Track(
        id = "ws_02",
        title = "Brushed Aluminum Dreams",
        artist = "Vanguard 1979",
        album = "Solid State",
        tapeSide = "SIDE A • DOLBY B NR",
        durationMs = 189_000L,
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3",
        accentHex = 0xFFE85D2A
    ),
    Track(
        id = "ws_03",
        title = "Warm Phosphor Glow",
        artist = "Sora Takahashi",
        album = "Late Night Reel",
        tapeSide = "SIDE B • METAL IV",
        durationMs = 246_000L,
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3",
        accentHex = 0xFFFFB03A
    ),
    Track(
        id = "ws_04",
        title = "Capstan Drive",
        artist = "Circuitry West",
        album = "Stereo Master",
        tapeSide = "SIDE B • TYPE II CrO2",
        durationMs = 202_000L,
        streamUrl = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3",
        accentHex = 0xFF4ADE80
    )
)
