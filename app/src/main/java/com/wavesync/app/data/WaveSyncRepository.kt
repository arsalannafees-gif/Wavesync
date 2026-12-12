package com.wavesync.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.wavesync.app.model.SampleRetroTracks
import com.wavesync.app.model.Track
import kotlinx.coroutines.tasks.await

class WaveSyncRepository {
    private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firestore: FirebaseFirestore? = runCatching { FirebaseFirestore.getInstance() }.getOrNull()

    fun currentUserLabel(): String {
        val user = auth?.currentUser
        return user?.displayName ?: user?.email ?: "GUEST TAPE DECK"
    }

    suspend fun loadPlaylist(): List<Track> {
        val uid = auth?.currentUser?.uid
        val db = firestore
        if (uid != null && db != null) {
            val remote = runCatching {
                db.collection("users")
                    .document(uid)
                    .collection("playlist")
                    .get()
                    .await()
                    .toObjects(Track::class.java)
            }.getOrNull()
            if (!remote.isNullOrEmpty()) return remote
        }
        return SampleRetroTracks
    }
}
