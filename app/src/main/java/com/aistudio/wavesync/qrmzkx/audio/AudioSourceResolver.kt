package com.aistudio.wavesync.qrmzkx.audio

import android.net.Uri
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.metrics.PlaybackMetricsLogger

sealed interface PlayableSource {
    val uri: Uri
    val cacheKey: String
    val isCacheable: Boolean

    data class DirectStream(
        override val uri: Uri,
        override val cacheKey: String,
        override val isCacheable: Boolean = true,
    ) : PlayableSource

    data class LocalFile(
        override val uri: Uri,
        override val cacheKey: String,
        override val isCacheable: Boolean = false,
    ) : PlayableSource
}

interface AudioSourceResolver {
    suspend fun resolve(track: Track): PlayableSource
}

class LicensedAudioSourceResolver : AudioSourceResolver {
    override suspend fun resolve(track: Track): PlayableSource {
        val rawUrl = track.audioUrl?.takeIf { it.isNotBlank() }
            ?: error("Track '${track.id}' has no licensed or local audioUrl")

        val parsedUri = Uri.parse(rawUrl)
        val isLocal = parsedUri.scheme == "content" || parsedUri.scheme == "file"

        val source = if (isLocal) {
            PlayableSource.LocalFile(
                uri = parsedUri,
                cacheKey = "local_${track.id}",
                isCacheable = false,
            )
        } else {
            PlayableSource.DirectStream(
                uri = parsedUri,
                cacheKey = "licensed_${track.id}",
                isCacheable = true,
            )
        }

        PlaybackMetricsLogger.onSourceResolved(track.id)
        return source
    }
}
