package com.example.data

import android.content.Context
import com.aistudio.wavesync.qrmzkx.R
import com.aistudio.wavesync.qrmzkx.model.DefaultRetroTracks
import com.aistudio.wavesync.qrmzkx.model.PlaylistItem
import com.aistudio.wavesync.qrmzkx.model.TrackItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class WaveSyncRepository(private val context: Context) {
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull()

    fun getCurrentUserDisplay(): String {
        val user = auth?.currentUser
        return user?.displayName ?: user?.email ?: context.getString(R.string.guest_mode_label)
    }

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
