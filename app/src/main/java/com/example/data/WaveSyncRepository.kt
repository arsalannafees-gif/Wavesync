package com.example.data

import android.content.Context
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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WaveSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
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
                "MP3 stream URL must be a valid http/https URL."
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
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            trackRef.set(payload).await()
            playlistRef.update(
                mapOf(
                    "trackCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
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
                "MP3 stream URL must be a valid http/https URL."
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
            playlistRef.update(
                mapOf(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
