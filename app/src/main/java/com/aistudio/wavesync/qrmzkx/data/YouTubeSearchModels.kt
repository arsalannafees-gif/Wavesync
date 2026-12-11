package com.aistudio.wavesync.qrmzkx.data

data class YouTubeSearchResult(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationMs: Long,
) {
    fun toTrack(): Track = Track(
        id = "yt_$videoId",
        title = title,
        artist = channelName,
        artworkUrl = thumbnailUrl,
        durationMs = durationMs,
        audioUrl = null,
        youtubeVideoId = videoId,
    )
}

interface YouTubeSearchRepository {
    suspend fun search(query: String): List<YouTubeSearchResult>
}

interface PlaylistRepository {
    suspend fun getUserPlaylists(): List<Playlist>
    suspend fun createPlaylist(title: String, subtitle: String = "Custom Mixtape"): Playlist
    suspend fun addTrackToPlaylist(playlistId: String, track: Track)
}
