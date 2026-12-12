package com.aistudio.wavesync.qrmzkx.service

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.aistudio.wavesync.qrmzkx.audio.PlayableSource
import com.aistudio.wavesync.qrmzkx.data.Track
import com.aistudio.wavesync.qrmzkx.metrics.PlaybackMetricsLogger

@OptIn(UnstableApi::class)
object WaveSyncPlayerFactory {

    fun create(
        context: Context,
        currentTrackIdProvider: () -> String?,
        onAudioSessionIdReady: (Int) -> Unit,
    ): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                1_000,
                2_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val cacheDataSourceFactory = AudioCacheProvider.buildCacheDataSourceFactory(context)
        val mediaSourceFactory = DefaultMediaSourceFactory(context)
            .setDataSourceFactory(cacheDataSourceFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                preloadConfiguration = ExoPlayer.PreloadConfiguration(5_000_000L)
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val trackId = currentTrackIdProvider() ?: return
                        if (playbackState == Player.STATE_READY) {
                            PlaybackMetricsLogger.onPlayerReady(trackId)
                        }
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        val trackId = currentTrackIdProvider() ?: return
                        if (isPlaying) {
                            PlaybackMetricsLogger.onFirstAudio(trackId)
                        }
                    }

                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                            onAudioSessionIdReady(audioSessionId)
                        }
                    }
                })
            }
    }

    fun buildMediaItem(track: Track, source: PlayableSource): MediaItem {
        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(source.uri)
            .setCustomCacheKey(source.cacheKey)
            .build()
    }
}
