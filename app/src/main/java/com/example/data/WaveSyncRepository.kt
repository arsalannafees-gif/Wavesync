package com.example.data

import android.content.Context
import com.aistudio.wavesync.qrmzkx.R
import com.aistudio.wavesync.qrmzkx.model.DefaultRetroTracks
import com.aistudio.wavesync.qrmzkx.model.PlaylistItem
import com.aistudio.wavesync.qrmzkx.model.PlaylistPreviewMeta
import com.aistudio.wavesync.qrmzkx.model.TrackItem
import com.aistudio.wavesync.qrmzkx.model.UserProfile
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

class WaveSyncRepository(private val context: Context) {

    companion object {
        const val FAVORITES_PLAYLIST_ID = "favorites"
    }

    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull()

    fun getCurrentUserDisplay(): String {
        val user = auth?.currentUser
        return user?.displayName ?: user?.email ?: context.getString(R.string.guest_mode_label)
    }

    fun observeUserProfile(): Flow<UserProfile?> {
        val user = auth?.currentUser
        return flowOf(
            user?.let {
                UserProfile(
                    uid = it.uid,
                    displayName = it.displayName ?: "Tape Enthusiast",
                    email = it.email ?: ""
                )
            }
        )
    }

    fun observePlaylists(): Flow<List<PlaylistItem>> = flowOf(
        listOf(
            PlaylistItem(
                id = "pl_hifi79",
                name = "Hi-Fi '79 Master Reels",
                description = "Direct-to-tape stereo analog masters",
                tracks = DefaultRetroTracks
            )
        )
    )

    fun observeTracks(playlistId: String): Flow<List<TrackItem>> = flowOf(DefaultRetroTracks)

    suspend fun fetchPlaylistPreviewMeta(playlistId: String): PlaylistPreviewMeta {
        return PlaylistPreviewMeta(
            thumbnails = DefaultRetroTracks.take(4).map { it.artworkUrl },
            totalCount = DefaultRetroTracks.size
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> = Result.success(Unit)
    suspend fun createPlaylist(name: String): Result<String> = Result.success("pl_${System.currentTimeMillis()}")
    suspend fun renamePlaylist(playlistId: String, newName: String): Result<Unit> = Result.success(Unit)
    suspend fun deletePlaylist(playlistId: String): Result<Unit> = Result.success(Unit)
    suspend fun toggleTrackFavorite(playlistId: String, trackId: String): Result<Unit> = Result.success(Unit)
    suspend fun addTrack(playlistId: String, track: TrackItem): Result<String> = Result.success(track.id)
    suspend fun updateTrackAudioUrl(playlistId: String, trackId: String, audioUrl: String): Result<Unit> = Result.success(Unit)
    suspend fun deleteTrack(playlistId: String, trackId: String): Result<Unit> = Result.success(Unit)
    suspend fun updateAudioBackendUrl(url: String): Result<Unit> = Result.success(Unit)

    suspend fun fetchPlaylists(): List<PlaylistItem> {
        val uid = auth?.currentUser?.uid
        val db = firestore
        if (uid != null && db != null) {
            val remote = runCatching {
                db.collection("users").document(uid).collection("playlists")
                    .get().await().toObjects(PlaylistItem::class.java)
            }.getOrNull()
            if (!remote.isNullOrEmpty()) return remote
        }
        return listOf(
            PlaylistItem(
                id = "pl_hifi79",
                name = "Hi-Fi '79 Master Reels",
                description = "Direct-to-tape stereo analog masters",
                tracks = DefaultRetroTracks
            )
        )
    }

    suspend fun searchCatalog(query: String): List<TrackItem> {
        if (query.isBlank()) return DefaultRetroTracks
        return DefaultRetroTracks.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true)
        }
    }
}
