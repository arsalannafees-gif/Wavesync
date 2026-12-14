package com.aistudio.wavesync.qrmzkx.ui

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aistudio.wavesync.qrmzkx.WaveSyncApplication
import com.aistudio.wavesync.qrmzkx.model.DefaultRetroTracks
import com.aistudio.wavesync.qrmzkx.model.PlaybackMetrics
import com.aistudio.wavesync.qrmzkx.model.PlaylistItem
import com.aistudio.wavesync.qrmzkx.model.TrackItem
import com.example.auth.GoogleAuthHelper
import com.example.data.WaveSyncRepository
import com.example.player.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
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

enum class RetroTab { DECK, PLAYLISTS, SEARCH, SYNC }

data class WaveSyncUiState(
    val activeTab: RetroTab = RetroTab.DECK,
    val userLabel: String = "GUEST TAPE DECK",
    val authStatusMessage: String? = null,
    val tracks: List<TrackItem> = DefaultRetroTracks,
    val playlists: List<PlaylistItem> = emptyList(),
    val searchResults: List<TrackItem> = DefaultRetroTracks,
    val searchQuery: String = "",
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val dolbyNrEnabled: Boolean = true,
    val positionMs: Long = 0L,
    val durationMs: Long = DefaultRetroTracks.first().durationMs,
    val vuLeft: Float = 0.06f,
    val vuRight: Float = 0.06f,
    val metrics: PlaybackMetrics = PlaybackMetrics()
) {
    val currentTrack: TrackItem
        get() = tracks.getOrElse(currentIndex) { DefaultRetroTracks.first() }
}

class WaveSyncViewModel(application: Application) : AndroidViewModel(application) {
    private val resolver = (application as WaveSyncApplication).audioResolver
    private val repository = WaveSyncRepository(application)
    private val authHelper = GoogleAuthHelper(application)

    private val _uiState = MutableStateFlow(WaveSyncUiState(userLabel = repository.getCurrentUserDisplay()))
    val uiState: StateFlow<WaveSyncUiState> = _uiState.asStateFlow()

    private var controller: MediaController? = null

    init {
        connectMediaSession()
        viewModelScope.launch {
            val loadedPlaylists = repository.fetchPlaylists()
            val tracks = loadedPlaylists.firstOrNull()?.tracks?.ifEmpty { DefaultRetroTracks } ?: DefaultRetroTracks
            _uiState.update { it.copy(playlists = loadedPlaylists, tracks = tracks) }
        }
        startMeterLoop()
    }

    private fun connectMediaSession() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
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
            it.copy(metrics = metrics, positionMs = 0L, durationMs = track.durationMs)
        }
        controller?.apply {
            setMediaItem(mediaItem)
            prepare()
            if (autoPlay) play()
        }
    }

    fun setTab(tab: RetroTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun togglePlayPause() {
        val player = controller
        if (player == null) {
            _uiState.update { it.copy(isPlaying = !it.isPlaying) }
            return
        }
        if (player.isPlaying) player.pause()
        else if (player.playbackState == Player.STATE_IDLE) prepareCurrentTrack(autoPlay = true)
        else player.play()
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
        _uiState.update { it.copy(currentIndex = bounded, activeTab = RetroTab.DECK) }
        prepareCurrentTrack(autoPlay = true)
    }

    fun loadPlaylist(playlist: PlaylistItem) {
        val tracks = playlist.tracks.ifEmpty { DefaultRetroTracks }
        _uiState.update {
            it.copy(tracks = tracks, currentIndex = 0, activeTab = RetroTab.DECK)
        }
        prepareCurrentTrack(autoPlay = true)
    }

    fun playExternalTrack(track: TrackItem) {
        val updated = listOf(track) + _uiState.value.tracks.filterNot { it.id == track.id }
        _uiState.update { it.copy(tracks = updated, currentIndex = 0, activeTab = RetroTab.DECK) }
        prepareCurrentTrack(autoPlay = true)
    }

    fun nextTrack() {
        val size = _uiState.value.tracks.size
        if (size > 0) selectTrack((_uiState.value.currentIndex + 1) % size)
    }

    fun previousTrack() {
        val size = _uiState.value.tracks.size
        if (size > 0) selectTrack((_uiState.value.currentIndex - 1 + size) % size)
    }

    fun seekRelative(deltaMs: Long) {
        val target = (_uiState.value.positionMs + deltaMs).coerceIn(0L, _uiState.value.durationMs)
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

    fun updateSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        viewModelScope.launch {
            val results = repository.searchCatalog(query)
            _uiState.update { it.copy(searchResults = results) }
        }
    }

    fun triggerGoogleSignIn() {
        viewModelScope.launch {
            val res = authHelper.signInWithGoogle()
            res.onSuccess { name ->
                _uiState.update { it.copy(userLabel = name, authStatusMessage = "Synced as $name") }
            }.onFailure { err ->
                _uiState.update { it.copy(authStatusMessage = err.localizedMessage ?: "Guest mode active") }
            }
        }
    }

    fun signOut() {
        authHelper.signOut()
        _uiState.update {
            it.copy(
                userLabel = repository.getCurrentUserDisplay(),
                authStatusMessage = "Signed out to Guest Tape Deck"
            )
        }
    }

    private fun startMeterLoop() {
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
                    val left = 0.48f + 0.34f * abs(sin(phase)).toFloat() + Random.nextFloat() * 0.14f
                    val right = 0.45f + 0.36f * abs(sin(phase + 0.7)).toFloat() + Random.nextFloat() * 0.14f
                    _uiState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = dur,
                            vuLeft = left.coerceIn(0.15f, 0.98f),
                            vuRight = right.coerceIn(0.15f, 0.98f)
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
