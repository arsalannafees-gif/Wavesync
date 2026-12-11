package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UserProfile
import com.example.data.model.YouTubeUrlParser
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class PlaylistPreviewMeta(
    val thumbnails: List<String>,
    val totalCount: Int
)

class WaveSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val FAVORITES_PLAYLIST_ID = "favorites_playlist"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to user.displayName?.take(80),
                    "email" to user.email?.take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to user.displayName?.take(80),
                    "email" to user.email?.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateAudioBackendUrl(userId: String, backendUrl: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmed = backendUrl.trim()
            require(trimmed.length <= 500) { "Backend URL must be 500 characters or fewer." }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "audioBackendUrl" to trimmed.ifEmpty { null },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Playlist::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Playlist> { it.isFavorites == true || it.id == FAVORITES_PLAYLIST_ID }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTracks(userId: String, playlistId: String): Flow<List<Track>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        require(playlistId.isNotBlank()) { "Playlist ID is required" }
        val path = "users/$uid/playlists/$playlistId/tracks"
        emitAll(
            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .collection("tracks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Track::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<Track> { it.orderIndex ?: Long.MAX_VALUE }
                                .thenBy { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun fetchPlaylistPreviewMeta(userId: String, playlistId: String): PlaylistPreviewMeta {
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val playlistRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            val snap = playlistRef.collection("tracks").get().await()
            val tracks = snap.toObjects(Track::class.java)
                .sortedWith(
                    compareBy<Track> { it.orderIndex ?: Long.MAX_VALUE }
                        .thenBy { it.createdAt ?: Timestamp(0, 0) }
                )
            val thumbs = tracks.mapNotNull { it.resolvedThumbnailUrl() }.take(4)
            val total = tracks.size
            // Backfill playlist metadata in Firestore so trackCount & coverThumbnails stay accurate
            runCatching {
                playlistRef.update(
                    mapOf(
                        "trackCount" to total.toLong(),
                        "coverThumbnails" to thumbs
                    )
                ).await()
            }
            PlaylistPreviewMeta(thumbnails = thumbs, totalCount = total)
        } catch (_: Exception) {
            PlaylistPreviewMeta(thumbnails = emptyList(), totalCount = 0)
        }
    }

    private suspend fun syncPlaylistMetadataFromTracks(uid: String, playlistId: String) {
        try {
            val playlistRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            val tracksSnap = playlistRef.collection("tracks").get().await()
            val tracks = tracksSnap.toObjects(Track::class.java)
                .sortedWith(
                    compareBy<Track> { it.orderIndex ?: Long.MAX_VALUE }
                        .thenBy { it.createdAt ?: Timestamp(0, 0) }
                )
            val thumbs = tracks.mapNotNull { it.resolvedThumbnailUrl() }.take(4)
            playlistRef.update(
                mapOf(
                    "trackCount" to tracks.size.toLong(),
                    "coverThumbnails" to thumbs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            Log.w("WaveSyncRepository", "syncPlaylistMetadataFromTracks failed: ${e.message}")
        }
    }

    suspend fun createPlaylist(
        userId: String,
        name: String,
        description: String?
    ): Result<String> {
        var docPath = "users/$userId/playlists"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanName = name.trim()
            val cleanDesc = description?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanName.length in 1..80) { "Playlist name must be 1 to 80 characters." }
            require(cleanDesc == null || cleanDesc.length <= 300) { "Description must be 300 characters or fewer." }

            val docRef = db.collection("users").document(uid).collection("playlists").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "description" to cleanDesc,
                "trackCount" to 0L,
                "coverThumbnails" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(
        userId: String,
        playlistId: String,
        name: String,
        description: String?
    ): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(playlistId.isNotBlank()) { "Playlist ID required" }
            val cleanName = name.trim()
            val cleanDesc = description?.trim()
            require(cleanName.length in 1..80) { "Playlist name must be 1 to 80 characters." }
            require(cleanDesc == null || cleanDesc.length <= 300) { "Description must be 300 characters or fewer." }

            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "description" to cleanDesc?.ifEmpty { null },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(playlistId.isNotBlank()) { "Playlist ID required" }

            val playlistRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            val tracksSnap = playlistRef.collection("tracks").get().await()
            val batch = db.batch()
            tracksSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(playlistRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTrackFavorite(userId: String, track: Track): Result<Boolean> {
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val nextFav = !(track.isFavorite == true)

            val favPlaylistRef = db.collection("users").document(uid)
                .collection("playlists").document(FAVORITES_PLAYLIST_ID)

            val videoKey = track.resolvedVideoId()
                ?: track.id.removePrefix("fav_").ifBlank { track.title.hashCode().toString() }
            val safeKey = videoKey.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "track" }
            val favTrackId = "fav_$safeKey".take(120)
            val favTrackRef = favPlaylistRef.collection("tracks").document(favTrackId)

            if (nextFav) {
                val favPlaylistSnap = favPlaylistRef.get().await()
                if (!favPlaylistSnap.exists()) {
                    // Create with baseline fields first so both legacy and updated Firestore rules accept it
                    favPlaylistRef.set(
                        mapOf(
                            "userId" to uid,
                            "name" to "Favorites",
                            "description" to "Liked tracks",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    runCatching {
                        favPlaylistRef.update(
                            mapOf(
                                "isFavorites" to true,
                                "trackCount" to 1L,
                                "coverThumbnails" to listOfNotNull(track.resolvedThumbnailUrl()),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }

                val baseTrackPayload = mapOf(
                    "userId" to uid,
                    "playlistId" to FAVORITES_PLAYLIST_ID,
                    "title" to track.title.take(160),
                    "artist" to track.artist?.take(120),
                    "youtubeUrl" to track.youtubeUrl.ifBlank { "https://youtube.com" }.take(500),
                    "youtubeVideoId" to track.resolvedVideoId(),
                    "audioUrl" to track.audioUrl?.take(1000),
                    "thumbnailUrl" to track.resolvedThumbnailUrl()?.take(500),
                    "durationSec" to track.durationSec,
                    "orderIndex" to 0L,
                    "status" to (track.status ?: "youtube_only"),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                favTrackRef.set(baseTrackPayload).await()
                runCatching {
                    favTrackRef.update(
                        mapOf(
                            "isFavorite" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                syncPlaylistMetadataFromTracks(uid, FAVORITES_PLAYLIST_ID)
            } else {
                runCatching { favTrackRef.delete().await() }
                if (track.playlistId == FAVORITES_PLAYLIST_ID && track.id.isNotBlank() && track.id != favTrackId) {
                    runCatching {
                        favPlaylistRef.collection("tracks").document(track.id).delete().await()
                    }
                }
                syncPlaylistMetadataFromTracks(uid, FAVORITES_PLAYLIST_ID)
            }

            // Update `isFavorite` on the source track document (and any matching videoId tracks)
            if (track.playlistId.isNotBlank() &&
                track.playlistId != FAVORITES_PLAYLIST_ID &&
                track.id.isNotBlank()
            ) {
                runCatching {
                    db.collection("users").document(uid)
                        .collection("playlists").document(track.playlistId)
                        .collection("tracks").document(track.id)
                        .set(
                            mapOf(
                                "isFavorite" to nextFav,
                                "updatedAt" to FieldValue.serverTimestamp()
                            ),
                            SetOptions.merge()
                        )
                        .await()
                }
            }

            // Also sync matching tracks in user's other playlists if un-favoriting from Favorites playlist
            if (track.playlistId == FAVORITES_PLAYLIST_ID) {
                runCatching {
                    val playlistsSnap = db.collection("users").document(uid).collection("playlists").get().await()
                    for (plDoc in playlistsSnap.documents) {
                        if (plDoc.id == FAVORITES_PLAYLIST_ID) continue
                        val tracksSnap = plDoc.reference.collection("tracks").get().await()
                        for (tDoc in tracksSnap.documents) {
                            val tObj = tDoc.toObject(Track::class.java) ?: continue
                            val sameVid = track.resolvedVideoId() != null && tObj.resolvedVideoId() == track.resolvedVideoId()
                            val sameUrl = track.youtubeUrl.isNotBlank() && tObj.youtubeUrl == track.youtubeUrl
                            if (sameVid || sameUrl) {
                                tDoc.reference.update(
                                    mapOf(
                                        "isFavorite" to nextFav,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }
                        }
                    }
                }
            }

            Result.success(nextFav)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("WaveSyncRepository", "toggleTrackFavorite failed", e)
            Result.failure(e)
        }
    }

    suspend fun addTrack(
        userId: String,
        playlistId: String,
        title: String,
        artist: String?,
        youtubeUrl: String,
        audioUrl: String?,
        orderIndex: Long
    ): Result<Unit> {
        var docPath = "users/$userId/playlists/$playlistId/tracks"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(playlistId.isNotBlank()) { "Playlist ID required" }

            val cleanTitle = title.trim()
            val cleanArtist = artist?.trim()?.takeIf { it.isNotEmpty() }
            val cleanYoutubeUrl = youtubeUrl.trim()
            val cleanAudioUrl = audioUrl?.trim()?.takeIf { it.isNotEmpty() }

            require(cleanTitle.length in 1..160) { "Track title must be 1 to 160 characters." }
            require(cleanArtist == null || cleanArtist.length <= 120) { "Artist must be 120 characters or fewer." }
            require(cleanYoutubeUrl.length in 1..500 && YouTubeUrlParser.isValidYouTubeOrAudioUrl(cleanYoutubeUrl)) {
                "Enter a valid http/https YouTube link."
            }
            require(cleanAudioUrl == null || (cleanAudioUrl.length <= 1000 && YouTubeUrlParser.isValidYouTubeOrAudioUrl(cleanAudioUrl))) {
                "Audio stream URL must be a valid http/https URL."
            }

            val videoId = YouTubeUrlParser.extractVideoId(cleanYoutubeUrl)
            val thumbnailUrl = videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
            val status = if (cleanAudioUrl != null) "ready" else "youtube_only"

            val playlistRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            val trackRef = playlistRef.collection("tracks").document()
            docPath = trackRef.path

            val payload = mapOf(
                "userId" to uid,
                "playlistId" to playlistId,
                "title" to cleanTitle,
                "artist" to cleanArtist,
                "youtubeUrl" to cleanYoutubeUrl,
                "youtubeVideoId" to videoId,
                "audioUrl" to cleanAudioUrl,
                "thumbnailUrl" to thumbnailUrl,
                "orderIndex" to orderIndex.coerceIn(0L, 100000L),
                "status" to status,
                "isFavorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            trackRef.set(payload).await()
            syncPlaylistMetadataFromTracks(uid, playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTrackAudioUrl(
        userId: String,
        playlistId: String,
        trackId: String,
        audioUrl: String?
    ): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId/tracks/$trackId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(playlistId.isNotBlank() && trackId.isNotBlank()) { "IDs must not be blank" }
            val cleanAudioUrl = audioUrl?.trim()?.takeIf { it.isNotEmpty() }
            require(cleanAudioUrl == null || (cleanAudioUrl.length <= 1000 && YouTubeUrlParser.isValidYouTubeOrAudioUrl(cleanAudioUrl))) {
                "Audio stream URL must be a valid http/https URL."
            }

            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .collection("tracks").document(trackId)
                .update(
                    mapOf(
                        "audioUrl" to cleanAudioUrl,
                        "status" to if (cleanAudioUrl != null) "ready" else "youtube_only",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTrack(userId: String, playlistId: String, trackId: String): Result<Unit> {
        val docPath = "users/$userId/playlists/$playlistId/tracks/$trackId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(playlistId.isNotBlank() && trackId.isNotBlank()) { "IDs must not be blank" }

            val playlistRef = db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
            val trackRef = playlistRef.collection("tracks").document(trackId)
            trackRef.delete().await()
            syncPlaylistMetadataFromTracks(uid, playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
