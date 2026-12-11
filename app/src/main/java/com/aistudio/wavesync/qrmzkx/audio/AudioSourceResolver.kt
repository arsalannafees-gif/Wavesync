package com.aistudio.wavesync.qrmzkx.audio

import android.net.Uri
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.metrics.PlaybackMetricsLogger

sealed interface PlayableSource {
    val uri: Uri
    val cacheKey: String
    val isCacheable: Boolean
    val headers: Map<String, String>

    data class DirectStream(
        override val uri: Uri,
        override val cacheKey: String,
        override val isCacheable: Boolean = true,
        override val headers: Map<String, String> = emptyMap(),
    ) : PlayableSource

    data class ExtractedYouTubeStream(
        override val uri: Uri,
        override val cacheKey: String,
        override val isCacheable: Boolean = false,
        override val headers: Map<String, String> = emptyMap(),
    ) : PlayableSource
}

interface AudioSourceResolver {
    suspend fun resolve(track: Track): PlayableSource
}

/**
 * Option A primary resolver with legacy YouTube extraction fallback when audioUrl is absent.
 */
class HybridAudioSourceResolver(
    private val legacyYouTubeExtractor: suspend (videoId: String) -> Pair<Uri, Map<String, String>>,
) : AudioSourceResolver {

    override suspend fun resolve(track: Track): PlayableSource {
        val directUrl = track.audioUrl?.takeIf { it.isNotBlank() }
        if (directUrl != null) {
            val source = PlayableSource.DirectStream(
                uri = Uri.parse(directUrl),
                cacheKey = "direct_${track.id}",
                isCacheable = true,
            )
            PlaybackMetricsLogger.onSourceResolved(track.id)
            return source
        }

        val videoId = track.youtubeVideoId?.takeIf { it.isNotBlank() }
            ?: error("Track ${track.id} has neither audioUrl nor youtubeVideoId")

        val (extractedUri, headers) = legacyYouTubeExtractor(videoId)
        val source = PlayableSource.ExtractedYouTubeStream(
            uri = extractedUri,
            cacheKey = "yt_$videoId",
            isCacheable = false,
            headers = headers,
        )
        PlaybackMetricsLogger.onSourceResolved(track.id)
        return source
    }
}
