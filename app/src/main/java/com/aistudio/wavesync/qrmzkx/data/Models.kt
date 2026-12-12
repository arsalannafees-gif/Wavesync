package com.aistudio.wavesync.qrmzkx.data

data class Track(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val durationMs: Long = 0L,
    val audioUrl: String? = null,
    val youtubeVideoId: String? = null,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val isFavorite: Boolean = false,
)

data class Playlist(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val tracks: List<Track> = emptyList(),
)

data class PlaybackSnapshot(
    val currentTrackId: String? = null,
    val queueTrackIds: List<String> = emptyList(),
    val positionMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
)
