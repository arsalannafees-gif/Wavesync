package com.wavesync.app.audio

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.wavesync.app.model.PlaybackMetrics
import com.wavesync.app.model.Track
import java.io.File

@OptIn(UnstableApi::class)
class HybridAudioResolver(context: Context) {

    companion object {
        const val MAX_CACHE_BYTES: Long = 250L * 1024L * 1024L // 250MB Disk Cache
    }

    private val cacheDir = File(context.cacheDir, "wavesync_audio_250mb")
    private val databaseProvider = StandaloneDatabaseProvider(context)
    val simpleCache: SimpleCache = SimpleCache(
        cacheDir,
        LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
        databaseProvider
    )

    private val upstreamFactory = DefaultHttpDataSource.Factory()
        .setUserAgent("WaveSync-HiFi79/1.0")
        .setConnectTimeoutMs(8_000)
        .setReadTimeoutMs(8_000)

    val cacheDataSourceFactory: CacheDataSource.Factory = CacheDataSource.Factory()
        .setCache(simpleCache)
        .setUpstreamDataSourceFactory(upstreamFactory)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    val mediaSourceFactory = DefaultMediaSourceFactory(cacheDataSourceFactory)

    fun resolveTrack(track: Track): Pair<MediaItem, PlaybackMetrics> {
        val startMs = SystemClock.elapsedRealtime()
        val uri = Uri.parse(track.streamUrl)
        val cachedBytes = simpleCache.getCachedBytes(track.streamUrl, 0L, 1024L * 64L)
        val isCacheHit = cachedBytes > 0L

        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setCustomCacheKey(track.streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .build()
            )
            .build()

        val latency = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
        val usedMb = simpleCache.cacheSpace / (1024f * 1024f)

        val metrics = PlaybackMetrics(
            sourceType = if (isCacheHit) "DISK CACHE" else "LICENSED STREAM",
            resolveLatencyMs = latency,
            cacheHit = isCacheHit,
            cacheUsedMb = usedMb,
            cacheMaxMb = 250f,
            bitrateKbps = 320
        )
        return mediaItem to metrics
    }
}
