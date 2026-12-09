package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TrackStatus(val value: String) {
    READY("ready"),
    PROCESSING("processing"),
    YOUTUBE_ONLY("youtube_only");

    companion object {
        fun fromRaw(raw: String?): TrackStatus {
            return entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: YOUTUBE_ONLY
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val email: String? = null,
    val audioBackendUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val coverUrl: String? = null,
    val coverThumbnails: List<String>? = null,
    val trackCount: Long? = null,
    val isFavorites: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Track(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playlistId: String = "",
    val title: String = "",
    val artist: String? = null,
    val youtubeUrl: String = "",
    val youtubeVideoId: String? = null,
    val audioUrl: String? = null,
    val thumbnailUrl: String? = null,
    val durationSec: Long? = null,
    val orderIndex: Long? = null,
    val status: String? = null,
    val isFavorite: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedVideoId(): String? {
        return youtubeVideoId?.takeIf { it.isNotBlank() } ?: YouTubeUrlParser.extractVideoId(youtubeUrl)
    }

    fun resolvedThumbnailUrl(): String? {
        if (!thumbnailUrl.isNullOrBlank()) return thumbnailUrl
        val vid = resolvedVideoId() ?: return null
        return "https://i.ytimg.com/vi/$vid/hqdefault.jpg"
    }

    fun resolvedAudioUrl(backendTemplate: String?): String? {
        val direct = audioUrl?.trim()?.takeIf { it.isNotEmpty() }
        if (direct != null) return direct
        val template = backendTemplate?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val vid = resolvedVideoId() ?: return null
        return if (template.contains("{videoId}")) {
            template.replace("{videoId}", vid)
        } else {
            val separator = if (template.contains("?")) "&" else if (template.endsWith("/")) "" else "/"
            if (separator == "/") "$template$vid.mp3" else "${template}${separator}videoId=$vid"
        }
    }

    fun trackStatus(): TrackStatus = TrackStatus.fromRaw(status)
}

object YouTubeUrlParser {
    private val patterns = listOf(
        Regex("(?:v=|/v/|embed/|shorts/|live/)([A-Za-z0-9_-]{11})"),
        Regex("youtu\\.be/([A-Za-z0-9_-]{11})")
    )

    fun extractVideoId(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
            return trimmed
        }
        for (pattern in patterns) {
            val match = pattern.find(trimmed)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    fun isValidYouTubeOrAudioUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("http://") || trimmed.startsWith("https://")
    }
}
