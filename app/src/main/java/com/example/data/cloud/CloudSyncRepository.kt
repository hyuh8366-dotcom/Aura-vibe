package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.model.AlbumWithTracks
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import com.google.firebase.Firebase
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
import java.security.MessageDigest

class CloudSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedTracks(userId: String): Flow<List<SavedTrackDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val colRef = db.collection("users").document(uid).collection("saved_tracks")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedTrackDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudAlbums(userId: String): Flow<List<CloudAlbumDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user changed." }
        val colRef = db.collection("users").document(uid).collection("albums")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudAlbumDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, colRef.path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(displayName: String, themePreset: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "مستمع Vibe Aura" }.take(100)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "themePreset" to themePreset,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "themePreset" to themePreset,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSavedTrack(track: TrackEntity): Result<Unit> {
        val trackKey = stableTrackKey(track)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_tracks/$trackKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("saved_tracks").document(trackKey)
            docPath = docRef.path

            val title = track.title.trim().ifBlank { "أغنية" }.take(200)
            val artist = track.artist.trim().ifBlank { "فنان" }.take(150)
            val genre = track.genre.trim().ifBlank { "Music" }.take(80)
            val durationMs = track.durationMs.coerceIn(0L, 86_400_000L)
            val sourceUri = track.sourceUri.trim().take(1000)
            if (sourceUri.isEmpty()) return Result.failure(IllegalArgumentException("Empty sourceUri"))

            val externalId = track.externalId?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val artworkUri = track.artworkUri?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }
            val coverKey = track.defaultCoverKey.trim().ifBlank { "chill" }.take(40)

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "title" to title,
                    "artist" to artist,
                    "genre" to genre,
                    "durationMs" to durationMs,
                    "sourceType" to track.sourceType.name,
                    "sourceUri" to sourceUri,
                    "externalId" to externalId,
                    "artworkUri" to artworkUri,
                    "defaultCoverKey" to coverKey,
                    "accentHex" to track.accentHex,
                    "liked" to track.isLiked,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to title,
                    "artist" to artist,
                    "genre" to genre,
                    "durationMs" to durationMs,
                    "sourceType" to track.sourceType.name,
                    "sourceUri" to sourceUri,
                    "externalId" to externalId,
                    "artworkUri" to artworkUri,
                    "defaultCoverKey" to coverKey,
                    "accentHex" to track.accentHex,
                    "liked" to track.isLiked,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedTrack(track: TrackEntity): Result<Unit> {
        val trackKey = stableTrackKey(track)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_tracks/$trackKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("saved_tracks").document(trackKey)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertCloudAlbum(albumWithTracks: AlbumWithTracks): Result<Unit> {
        val album = albumWithTracks.album
        val albumKey = stableAlbumKey(album.name, album.externalPlaylistId, album.id)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/albums/$albumKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("albums").document(albumKey)
            docPath = docRef.path

            val name = album.name.trim().ifBlank { "ألبوم" }.take(120)
            val description = album.description.trim().take(300)
            val coverUri = album.coverUri?.trim()?.take(1000)?.takeIf {
                it.startsWith("http://") || it.startsWith("https://")
            }
            val coverKey = album.defaultCoverKey.trim().ifBlank { "chill" }.take(40)
            val extId = album.externalPlaylistId?.trim()?.take(200)?.takeIf { it.isNotEmpty() }
            val trackKeys = albumWithTracks.tracks.take(200).map { stableTrackKey(it) }

            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "name" to name,
                    "description" to description,
                    "coverUri" to coverUri,
                    "defaultCoverKey" to coverKey,
                    "accentHex" to album.accentHex,
                    "externalPlaylistId" to extId,
                    "trackKeys" to trackKeys,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to name,
                    "description" to description,
                    "coverUri" to coverUri,
                    "defaultCoverKey" to coverKey,
                    "accentHex" to album.accentHex,
                    "externalPlaylistId" to extId,
                    "trackKeys" to trackKeys,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudAlbum(
        albumName: String,
        externalPlaylistId: String?,
        localAlbumId: Long
    ): Result<Unit> {
        val albumKey = stableAlbumKey(albumName, externalPlaylistId, localAlbumId)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/albums/$albumKey"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("albums").document(albumKey)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun stableTrackKey(track: TrackEntity): String {
            val rawSeed = track.externalId?.takeIf { it.isNotBlank() } ?: track.sourceUri
            return "trk_${sha256Prefix(rawSeed)}"
        }

        fun stableAlbumKey(name: String, externalPlaylistId: String?, localId: Long): String {
            val seed = externalPlaylistId?.takeIf { it.isNotBlank() } ?: "${name.trim()}_$localId"
            return "alb_${sha256Prefix(seed)}"
        }

        fun parseTrackSource(raw: String): TrackSource {
            return enumValues<TrackSource>().firstOrNull { it.name == raw } ?: TrackSource.ONLINE_AUDIUS
        }

        private fun sha256Prefix(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }
}
