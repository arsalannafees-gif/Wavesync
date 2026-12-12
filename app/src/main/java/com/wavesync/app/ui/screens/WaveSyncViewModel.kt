package com.wavesync.app.ui.screens

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.wavesync.app.WaveSyncApplication
import com.wavesync.app.audio.WaveSyncPlaybackService
import com.wavesync.app.data.WaveSyncRepository
import com.wavesync.app.model.PlaybackMetrics
import com.wavesync.app.model.SampleRetroTracks
import com.wavesync.app.model.Track
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

data class WaveSyncUiState(
    val userLabel: String = "GUEST TAPE DECK",
    val tracks: List<Track> = SampleRetroTracks,
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val dolbyNrEnabled: Boolean = true,
    val isShuffle: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = SampleRetroTracks.first().durationMs,
    val vuLeft: Float = 0.08f,
    val vuRight: Float = 0.06f,
    val metrics: PlaybackMetrics = PlaybackMetrics()
) {
    val currentTrack: Track
        get() = tracks.getOrElse(currentIndex) { SampleRetroTracks.first() }
}

class WaveSyncViewModel(application: Application) : AndroidViewModel(application) {

    private val resolver = (application as WaveSyncApplication).audioResolver
    private val repository = WaveSyncRepository()

    private val _uiState = MutableStateFlow(WaveSyncUiState(userLabel = repository.currentUserLabel()))
    val uiState: StateFlow<WaveSyncUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null

    init {
        connectSession()
        viewModelScope.launch {
            val loaded = repository.loadPlaylist()
            _uiState.update { it.copy(tracks = loaded) }
        }
        startMeterAndTickerLoop()
    }

    private fun connectSession() {
        val context = getApplication<Application>()
        val token = SessionToken(context, ComponentName(context, WaveSyncPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching {
                controller = future.get().apply {
                    addListener(object : Player.Listener {
                        override fun onIsPlayingChanged(isPlaying: Boolean) {
                            _uiState.update { it.copy(isPlaying = isPlaying) }
                        }
                    })
                }
                prepareCurrentTrack(autoPlay = false)
            }
        }, MoreExecutors.directExecutor())
    }

    private fun prepareCurrentTrack(autoPlay: Boolean) {
        val track = _uiState.value.currentTrack
        val (mediaItem, metrics) = resolver.resolveTrack(track)
        _uiState.update {
            it.copy(
                metrics = metrics,
                positionMs = 0L,
                durationMs = track.durationMs
            )
        }
        controller?.apply {
            setMediaItem(mediaItem)
            prepare()
            if (autoPlay) play()
        }
    }

    fun togglePlayPause() {
        val player = controller
        if (player == null) {
            _uiState.update { it.copy(isPlaying = !it.isPlaying) }
            return
        }
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) {
                prepareCurrentTrack(autoPlay = true)
            } else {
                player.play()
            }
        }
    }

    fun stopPlayback() {
        controller?.apply {
            pause()
            seekTo(0L)
        }
        _uiState.update { it.copy(isPlaying = false, positionMs = 0L, vuLeft = 0.04f, vuRight = 0.04f) }
    }

    fun selectTrack(index: Int) {
        val bounded = index.coerceIn(0, _uiState.value.tracks.lastIndex)
        _uiState.update { it.copy(currentIndex = bounded) }
        prepareCurrentTrack(autoPlay = true)
    }

    fun nextTrack() {
        val list = _uiState.value.tracks
        val next = (_uiState.value.currentIndex + 1) % list.size
        selectTrack(next)
    }

    fun previousTrack() {
        val list = _uiState.value.tracks
        val prev = (_uiState.value.currentIndex - 1 + list.size) % list.size
        selectTrack(prev)
    }

    fun seekRelative(deltaMs: Long) {
        val dur = _uiState.value.durationMs
        val target = (_uiState.value.positionMs + deltaMs).coerceIn(0L, dur)
        controller?.seekTo(target)
        _uiState.update { it.copy(positionMs = target) }
    }

    fun seekToFraction(fraction: Float) {
        val target = (_uiState.value.durationMs * fraction.coerceIn(0f, 1f)).toLong()
        controller?.seekTo(target)
        _uiState.update { it.copy(positionMs = target) }
    }

    fun toggleDolbyNr() {
        _uiState.update { it.copy(dolbyNrEnabled = !it.dolbyNrEnabled) }
    }

    private fun startMeterAndTickerLoop() {
        viewModelScope.launch {
            var phase = 0.0
            while (isActive) {
                delay(90L)
                val state = _uiState.value
                if (state.isPlaying) {
                    phase += 0.38
                    val pos = controller?.currentPosition?.takeIf { it > 0L }
                        ?: (state.positionMs + 90L).coerceAtMost(state.durationMs)
                    val dur = controller?.duration?.takeIf { it > 0L } ?: state.durationMs

                    val baseL = 0.48f + 0.34f * abs(sin(phase)).toFloat() + Random.nextFloat() * 0.14f
                    val baseR = 0.45f + 0.36f * abs(sin(phase + 0.7)).toFloat() + Random.nextFloat() * 0.14f
                    _uiState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            vuLeft = baseL.coerceIn(0.15f, 0.98f),
                            vuRight = baseR.coerceIn(0.15f, 0.98f)
                        )
                    }
                } else if (state.vuLeft > 0.05f || state.vuRight > 0.05f) {
                    _uiState.update {
                        it.copy(
                            vuLeft = (it.vuLeft * 0.72f).coerceAtLeast(0.04f),
                            vuRight = (it.vuRight * 0.72f).coerceAtLeast(0.04f)
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        controller?.release()
        super.onCleared()
    }
}
