package com.example.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.model.Track
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PlaybackEngineMode {
    IDLE,
    MP3_EXOPLAYER,
    YOUTUBE_EMBED
}

data class PlayerUiState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val playlistName: String = "",
    val engineMode: PlaybackEngineMode = PlaybackEngineMode.IDLE,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val seekTriggerMs: Long? = null,
    val shuffleEnabled: Boolean = false,
    val repeatOne: Boolean = false,
    val activeAudioUrl: String? = null,
    val activeYouTubeVideoId: String? = null,
    val playbackError: String? = null
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)
}

class PlayerController(context: Context) : PlaybackMediaBridge.TransportListener {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var positionTickerJob: Job? = null
    private var resolveJob: Job? = null
    private var prefetchJob: Job? = null
    private var audioBackendTemplate: String? = null
    private var pendingTrackAfterConnect: Pair<Track, String>? = null
    private var lastUserPlayRequestMs: Long = 0L
    private var lastNotificationSyncMs: Long = 0L

    init {
        PlaybackMediaBridge.listener = this
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (_state.value.engineMode == PlaybackEngineMode.MP3_EXOPLAYER) {
                _state.update { it.copy(isPlaying = isPlaying) }
                syncMediaNotification(force = true)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (_state.value.engineMode != PlaybackEngineMode.MP3_EXOPLAYER) return
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val dur = mediaController?.duration?.coerceAtLeast(0L) ?: 0L
                    _state.update { it.copy(isBuffering = false, durationMs = dur, playbackError = null) }
                    syncMediaNotification(force = true)
                }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(isBuffering = false, isPlaying = false) }
                    onTrackEnded()
                }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e("PlayerController", "ExoPlayer playback error", error)
            val current = _state.value.currentTrack
            val fallbackVid = current?.resolvedVideoId()
            if (fallbackVid != null) {
                lastUserPlayRequestMs = System.currentTimeMillis()
                _state.update {
                    it.copy(
                        engineMode = PlaybackEngineMode.YOUTUBE_EMBED,
                        activeYouTubeVideoId = fallbackVid,
                        isBuffering = true,
                        isPlaying = true,
                        playbackError = null
                    )
                }
                syncMediaNotification(force = true)
            } else {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        playbackError = error.localizedMessage ?: "Unable to play audio stream."
                    )
                }
                syncMediaNotification(force = true)
            }
        }
    }

    override fun onPlayRequested() {
        if (!_state.value.isPlaying) togglePlayPause()
    }

    override fun onPauseRequested() {
        if (_state.value.isPlaying) togglePlayPause()
    }

    override fun onSkipNextRequested() {
        skipNext()
    }

    override fun onSkipPreviousRequested() {
        skipPrevious()
    }

    override fun onSeekToRequested(posMs: Long) {
        seekTo(posMs)
    }

    private fun syncMediaNotification(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastNotificationSyncMs) < 1500L) return
        val s = _state.value
        val track = s.currentTrack ?: return
        lastNotificationSyncMs = now

        try {
            val intent = Intent(appContext, PlaybackService::class.java).apply {
                action = PlaybackService.ACTION_UPDATE_MEDIA_STATE
                putExtra(PlaybackService.EXTRA_TITLE, track.title)
                putExtra(PlaybackService.EXTRA_ARTIST, track.artist ?: "WaveSync")
                putExtra(PlaybackService.EXTRA_PLAYLIST, s.playlistName.ifBlank { "WaveSync" })
                putExtra(PlaybackService.EXTRA_ARTWORK_URL, track.resolvedThumbnailUrl())
                putExtra(PlaybackService.EXTRA_IS_PLAYING, s.isPlaying)
                putExtra(PlaybackService.EXTRA_POSITION_MS, s.positionMs)
                putExtra(PlaybackService.EXTRA_DURATION_MS, s.durationMs)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appContext.startForegroundService(intent)
            } else {
                appContext.startService(intent)
            }
        } catch (e: Exception) {
            Log.w("PlayerController", "Could not update media notification: ${e.message}")
        }
    }

    private fun stopMediaNotification() {
        try {
            val intent = Intent(appContext, PlaybackService::class.java).apply {
                action = PlaybackService.ACTION_STOP_KEEP_ALIVE
            }
            appContext.startService(intent)
        } catch (e: Exception) {
            Log.w("PlayerController", "Could not stop media notification: ${e.message}")
        }
    }

    fun updateAudioBackendTemplate(template: String?) {
        audioBackendTemplate = template?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun connect() {
        PlaybackMediaBridge.listener = this
        if (controllerFuture != null) return
        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                controller.addListener(playerListener)
                startPositionTicker()
                pendingTrackAfterConnect?.let { (track, resolvedAudio) ->
                    pendingTrackAfterConnect = null
                    startExoPlayerTrack(track, resolvedAudio)
                }
            } catch (e: Exception) {
                Log.e("PlayerController", "Failed to connect MediaController", e)
            }
        }, MoreExecutors.directExecutor())
    }

    fun playPlaylist(
        playlistName: String,
        tracks: List<Track>,
        startIndex: Int
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                playlistName = playlistName,
                playbackError = null
            )
        }
        playIndex(safeIndex)
    }

    private fun prefetchUpcomingTracks(startIndex: Int) {
        prefetchJob?.cancel()
        val queue = _state.value.queue
        if (queue.size <= 1) return
        prefetchJob = scope.launch(Dispatchers.IO) {
            val indicesToWarm = listOf(
                (startIndex + 1) % queue.size,
                (startIndex + 2) % queue.size
            ).distinct().filter { it != startIndex }
            for (idx in indicesToWarm) {
                val nextTrack = queue.getOrNull(idx) ?: continue
                if (nextTrack.resolvedAudioUrl(audioBackendTemplate) != null) continue
                val vid = nextTrack.resolvedVideoId() ?: continue
                if (YouTubeAudioResolver.getCachedUrl(vid) == null) {
                    YouTubeAudioResolver.resolveAudioStreamUrl(vid)
                }
            }
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val currentState = _state.value
        val list = currentState.queue.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return

        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)

        val currentIdx = currentState.currentIndex
        val updatedCurrentIdx = when {
            currentIdx == fromIndex -> toIndex
            fromIndex < currentIdx && toIndex >= currentIdx -> currentIdx - 1
            fromIndex > currentIdx && toIndex <= currentIdx -> currentIdx + 1
            else -> currentIdx
        }

        _state.update {
            it.copy(
                queue = list,
                currentIndex = updatedCurrentIdx
            )
        }
    }

    fun removeFromQueue(index: Int) {
        val currentState = _state.value
        val list = currentState.queue.toMutableList()
        if (index !in list.indices) return
        if (list.size == 1) {
            stopAndClear()
            return
        }
        list.removeAt(index)
        val currentIdx = currentState.currentIndex
        if (index == currentIdx) {
            val nextIdx = index.coerceIn(0, list.lastIndex)
            _state.update { it.copy(queue = list, currentIndex = nextIdx) }
            playIndex(nextIdx)
        } else {
            val updatedIdx = if (index < currentIdx) currentIdx - 1 else currentIdx
            _state.update { it.copy(queue = list, currentIndex = updatedIdx) }
        }
    }

    fun updateTrackFavoriteInQueue(trackId: String, isFavorite: Boolean) {
        _state.update { current ->
            current.copy(
                queue = current.queue.map { track ->
                    if (track.id == trackId) track.copy(isFavorite = isFavorite) else track
                }
            )
        }
    }

    fun playIndex(index: Int) {
        val currentQueue = _state.value.queue
        if (index !in currentQueue.indices) return
        val track = currentQueue[index]
        val resolvedAudio = track.resolvedAudioUrl(audioBackendTemplate)
        val videoId = track.resolvedVideoId()

        resolveJob?.cancel()

        _state.update {
            it.copy(
                currentIndex = index,
                positionMs = 0L,
                durationMs = (track.durationSec ?: 0L) * 1000L,
                seekTriggerMs = null,
                playbackError = null
            )
        }

        prefetchUpcomingTracks(index)

        if (resolvedAudio != null) {
            launchExoPlayerWithUrl(track, resolvedAudio, videoId)
            syncMediaNotification(force = true)
        } else if (videoId != null) {
            val cachedUrl = YouTubeAudioResolver.getCachedUrl(videoId)
            if (cachedUrl != null) {
                launchExoPlayerWithUrl(track, cachedUrl, videoId)
                syncMediaNotification(force = true)
                return
            }

            _state.update {
                it.copy(
                    engineMode = PlaybackEngineMode.MP3_EXOPLAYER,
                    activeAudioUrl = null,
                    activeYouTubeVideoId = videoId,
                    isBuffering = true,
                    isPlaying = true
                )
            }
            syncMediaNotification(force = true)

            resolveJob = scope.launch {
                val extractedStreamUrl = YouTubeAudioResolver.resolveAudioStreamUrl(videoId)
                if (extractedStreamUrl != null) {
                    launchExoPlayerWithUrl(track, extractedStreamUrl, videoId)
                    syncMediaNotification(force = true)
                } else {
                    mediaController?.pause()
                    mediaController?.clearMediaItems()
                    lastUserPlayRequestMs = System.currentTimeMillis()
                    _state.update {
                        it.copy(
                            engineMode = PlaybackEngineMode.YOUTUBE_EMBED,
                            activeAudioUrl = null,
                            activeYouTubeVideoId = videoId,
                            isBuffering = true,
                            isPlaying = true
                        )
                    }
                    syncMediaNotification(force = true)
                }
            }
        } else {
            _state.update {
                it.copy(
                    engineMode = PlaybackEngineMode.IDLE,
                    isBuffering = false,
                    isPlaying = false,
                    playbackError = "Track does not have a valid link."
                )
            }
        }
    }

    private fun launchExoPlayerWithUrl(track: Track, audioUrl: String, videoId: String?) {
        _state.update {
            it.copy(
                engineMode = PlaybackEngineMode.MP3_EXOPLAYER,
                activeAudioUrl = audioUrl,
                activeYouTubeVideoId = videoId,
                isBuffering = true,
                isPlaying = true
            )
        }
        val controller = mediaController
        if (controller != null) {
            startExoPlayerTrack(track, audioUrl)
        } else {
            pendingTrackAfterConnect = track to audioUrl
            connect()
        }
    }

    private fun startExoPlayerTrack(track: Track, audioUrl: String) {
        val controller = mediaController ?: return
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist ?: "WaveSync")
            .setArtworkUri(track.resolvedThumbnailUrl()?.let { Uri.parse(it) })
            .build()
        val mediaItem = MediaItem.Builder()
            .setMediaId(track.id.ifBlank { audioUrl })
            .setUri(audioUrl)
            .setMediaMetadata(metadata)
            .build()
        controller.setMediaItem(mediaItem)
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        when (_state.value.engineMode) {
            PlaybackEngineMode.MP3_EXOPLAYER -> {
                val controller = mediaController ?: return
                if (controller.isPlaying) controller.pause() else controller.play()
                syncMediaNotification(force = true)
            }
            PlaybackEngineMode.YOUTUBE_EMBED -> {
                val nextPlaying = !_state.value.isPlaying
                if (nextPlaying) {
                    lastUserPlayRequestMs = System.currentTimeMillis()
                }
                _state.update {
                    it.copy(
                        isPlaying = nextPlaying,
                        isBuffering = nextPlaying
                    )
                }
                syncMediaNotification(force = true)
            }
            PlaybackEngineMode.IDLE -> {
                val idx = _state.value.currentIndex
                if (idx >= 0) playIndex(idx)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        if (_state.value.engineMode == PlaybackEngineMode.MP3_EXOPLAYER) {
            mediaController?.seekTo(clamped)
        }
        _state.update {
            it.copy(
                positionMs = clamped,
                seekTriggerMs = if (it.engineMode == PlaybackEngineMode.YOUTUBE_EMBED) clamped else null
            )
        }
        syncMediaNotification(force = true)
    }

    fun skipNext() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        val nextIndex = if (s.shuffleEnabled && s.queue.size > 1) {
            val candidates = s.queue.indices.filter { it != s.currentIndex }
            candidates.random()
        } else {
            (s.currentIndex + 1) % s.queue.size
        }
        playIndex(nextIndex)
    }

    fun skipPrevious() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (s.currentIndex <= 0) s.queue.lastIndex else s.currentIndex - 1
        playIndex(prevIndex)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun toggleRepeatOne() {
        _state.update { it.copy(repeatOne = !it.repeatOne) }
    }

    fun onYouTubeProgressUpdate(positionSec: Float, durationSec: Float, stateCode: Int) {
        if (_state.value.engineMode != PlaybackEngineMode.YOUTUBE_EMBED) return
        val posMs = (positionSec * 1000f).toLong().coerceAtLeast(0L)
        val durMs = (durationSec * 1000f).toLong().coerceAtLeast(0L)
        val withinGraceWindow = (System.currentTimeMillis() - lastUserPlayRequestMs) < 2500L
        val wasPlaying = _state.value.isPlaying

        _state.update { current ->
            when (stateCode) {
                1 -> current.copy(
                    positionMs = posMs,
                    durationMs = durMs,
                    isPlaying = true,
                    isBuffering = false,
                    playbackError = null
                )
                2 -> current.copy(
                    positionMs = posMs,
                    durationMs = durMs,
                    isPlaying = if (withinGraceWindow) current.isPlaying else false,
                    isBuffering = false
                )
                3 -> current.copy(
                    positionMs = posMs,
                    durationMs = durMs,
                    isBuffering = true
                )
                else -> current.copy(
                    positionMs = posMs,
                    durationMs = durMs
                )
            }
        }
        val nowPlaying = _state.value.isPlaying
        syncMediaNotification(force = (wasPlaying != nowPlaying))
    }

    fun onYouTubeError(errorCode: Int) {
        _state.update {
            it.copy(
                isBuffering = false,
                isPlaying = false,
                playbackError = "Playback unavailable ($errorCode). Skipping may resolve."
            )
        }
        syncMediaNotification(force = true)
    }

    fun onTrackEnded() {
        val s = _state.value
        if (s.queue.isEmpty()) return
        if (s.repeatOne) {
            playIndex(s.currentIndex)
        } else if (s.currentIndex < s.queue.lastIndex || s.shuffleEnabled) {
            skipNext()
        } else {
            _state.update { it.copy(isPlaying = false) }
            syncMediaNotification(force = true)
        }
    }

    fun stopAndClear() {
        resolveJob?.cancel()
        prefetchJob?.cancel()
        stopMediaNotification()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        _state.value = PlayerUiState()
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = scope.launch {
            while (isActive) {
                if (_state.value.engineMode == PlaybackEngineMode.MP3_EXOPLAYER) {
                    val controller = mediaController
                    if (controller != null) {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = controller.duration.coerceAtLeast(0L)
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                        if (controller.isPlaying) {
                            syncMediaNotification(force = false)
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    fun release() {
        resolveJob?.cancel()
        prefetchJob?.cancel()
        positionTickerJob?.cancel()
        if (PlaybackMediaBridge.listener === this) {
            PlaybackMediaBridge.listener = null
        }
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }
}
