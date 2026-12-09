package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.WaveSyncRepository
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    private val repository: WaveSyncRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val selectedPlaylistId = MutableStateFlow<String?>(null)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val playlistsState: StateFlow<UiState<List<Playlist>>> = repository.observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing playlists", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load synced playlists"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val tracksState: StateFlow<UiState<List<Track>>> = selectedPlaylistId
        .flatMapLatest { playlistId ->
            if (playlistId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeTracks(currentUserId, playlistId)
                    .map<List<Track>, UiState<List<Track>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing tracks", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load playlist tracks"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                if (user.uid == currentUserId) {
                    repository.ensureUserProfile(user)
                }
            }
        }
    }

    fun selectPlaylist(playlistId: String?) {
        selectedPlaylistId.value = playlistId
    }

    fun createPlaylist(name: String, description: String?, onCreated: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.createPlaylist(currentUserId, name, description)
                .onSuccess { id ->
                    _events.tryEmit("Playlist created & synced")
                    onCreated(id)
                }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Could not create playlist")
                }
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String?) {
        viewModelScope.launch {
            repository.renamePlaylist(currentUserId, playlistId, name, description)
                .onSuccess { _events.tryEmit("Playlist updated") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not update playlist") }
        }
    }

    fun deletePlaylist(playlistId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deletePlaylist(currentUserId, playlistId)
                .onSuccess {
                    _events.tryEmit("Playlist deleted")
                    onDeleted()
                }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not delete playlist") }
        }
    }

    fun addTrack(
        playlistId: String,
        title: String,
        artist: String?,
        youtubeUrl: String,
        audioUrl: String?,
        nextOrderIndex: Long
    ) {
        viewModelScope.launch {
            repository.addTrack(
                userId = currentUserId,
                playlistId = playlistId,
                title = title,
                artist = artist,
                youtubeUrl = youtubeUrl,
                audioUrl = audioUrl,
                orderIndex = nextOrderIndex
            )
                .onSuccess { _events.tryEmit("Track added & synced") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not add track") }
        }
    }

    fun updateTrackAudioUrl(playlistId: String, trackId: String, audioUrl: String?) {
        viewModelScope.launch {
            repository.updateTrackAudioUrl(currentUserId, playlistId, trackId, audioUrl)
                .onSuccess { _events.tryEmit("MP3 stream URL updated") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not update MP3 URL") }
        }
    }

    fun deleteTrack(playlistId: String, trackId: String) {
        viewModelScope.launch {
            repository.deleteTrack(currentUserId, playlistId, trackId)
                .onSuccess { _events.tryEmit("Track removed") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not remove track") }
        }
    }

    fun updateAudioBackendUrl(backendUrl: String) {
        viewModelScope.launch {
            repository.updateAudioBackendUrl(currentUserId, backendUrl)
                .onSuccess { _events.tryEmit("Web MP3 backend endpoint saved") }
                .onFailure { err -> _events.tryEmit(err.message ?: "Could not save backend endpoint") }
        }
    }

    private companion object {
        const val TAG = "LibraryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
