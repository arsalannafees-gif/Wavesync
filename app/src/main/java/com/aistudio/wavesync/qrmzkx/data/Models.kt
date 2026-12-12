package com.aistudio.wavesync.qrmzkx.data

data class Track(
    val id: String = "",
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String = "",
    val durationMs: Long = 0L,
    // Preserved v1 fields for existing Firestore documents & search models
    val youtubeVideoId: String = "",
    val thumbnailUrl: String = "",
    val channelTitle: String = "",
    val durationSeconds: Long = 0L,
    // New v2 Option A & telemetry fields
    val audioUrl: String? = null,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val isFavorite: Boolean = false,
) {
    val effectiveArtworkUrl: String
        get() = artworkUrl.ifBlank { thumbnailUrl }

    val effectiveArtist: String
        get() = artist.ifBlank { channelTitle }

    val effectiveDurationMs: Long
        get() = if (durationMs > 0L) durationMs else durationSeconds * 1000L
}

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
