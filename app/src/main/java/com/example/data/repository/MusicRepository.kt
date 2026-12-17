package com.example.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.cloud.CloudAlbumDoc
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.SavedTrackDoc
import com.example.data.db.MusicDao
import com.example.data.download.OfflineDownloadManager
import com.example.data.download.PhoneAudioImporter
import com.example.data.model.AlbumEntity
import com.example.data.model.AlbumTrackCrossRef
import com.example.data.model.AlbumWithTracks
import com.example.data.model.DownloadStatus
import com.example.data.model.SavedFolderEntity
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import com.example.data.remote.AudiusMusicClient
import com.example.data.remote.GlobalMusicCatalogClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

data class SyncResult(
    val newOnlineTracks: Int = 0,
    val newPhoneTracks: Int = 0,
    val onlineError: String? = null
)

class MusicRepository(
    private val context: Context,
    private val dao: MusicDao,
    val downloadManager: OfflineDownloadManager,
    private val phoneImporter: PhoneAudioImporter,
    private val audiusClient: AudiusMusicClient,
    private val globalClient: GlobalMusicCatalogClient
) {
    val allTracks: Flow<List<TrackEntity>> = dao.observeAllTracks()
    val likedTracks: Flow<List<TrackEntity>> = dao.observeLikedTracks()
    val downloadedTracks: Flow<List<TrackEntity>> = dao.observeTracksByDownloadStatus(DownloadStatus.DOWNLOADED)
    val recentlyPlayedTracks: Flow<List<TrackEntity>> = dao.observeRecentlyPlayedTracks()
    val albumsWithTracks: Flow<List<AlbumWithTracks>> = dao.observeAlbumsWithTracks()

    fun observeAlbum(albumId: Long): Flow<AlbumWithTracks?> = dao.observeAlbumWithTracks(albumId)

    fun observeAlbumIdsForTrack(trackId: Long): Flow<List<Long>> = dao.observeAlbumIdsForTrack(trackId)

    suspend fun getAlbumSnapshot(albumId: Long): AlbumWithTracks? = withContext(Dispatchers.IO) {
        dao.getAlbumWithTracks(albumId)
    }

    suspend fun getLikedTracksSnapshot(): List<TrackEntity> = withContext(Dispatchers.IO) {
        dao.observeLikedTracks().first()
    }

    suspend fun getAlbumsSnapshot(): List<AlbumWithTracks> = withContext(Dispatchers.IO) {
        dao.observeAlbumsWithTracks().first()
    }

    /**
     * Cleans legacy synthetic entries, rescans saved phone folders for newly added songs,
     * and fetches Audius trending, underground new releases, TikTok Phonk, and trending playlists.
     */
    suspend fun syncAllSources(): SyncResult = withContext(Dispatchers.IO) {
        dao.deleteLegacySyntheticTracks()

        val newPhoneCount = rescanSavedPhoneFolders()

        var newOnlineCount = 0
        var errorMessage: String? = null

        val trendingResult = audiusClient.fetchTrendingTracks(time = "week", limit = 25)
        val undergroundResult = audiusClient.fetchUndergroundNewReleases(limit = 15)
        val phonkTracks = runCatching { globalClient.fetchTikTokPhonkAndViral(limit = 18) }
            .getOrDefault(emptyList())

        val fetchedTracks = mutableListOf<TrackEntity>()
        fetchedTracks.addAll(phonkTracks)
        trendingResult.onSuccess { fetchedTracks.addAll(it) }
            .onFailure { errorMessage = it.localizedMessage }
        undergroundResult.onSuccess { fetchedTracks.addAll(it) }
            .onFailure { if (errorMessage == null) errorMessage = it.localizedMessage }

        for (track in fetchedTracks) {
            val inserted = upsertOnlineTrackIfNew(track)
            if (inserted.second) newOnlineCount++
        }

        // Sync trending playlists from Audius as discoverable Albums if not already synced
        audiusClient.fetchTrendingPlaylists(limit = 4).onSuccess { playlists ->
            for (playlist in playlists) {
                if (dao.getAlbumByExternalId(playlist.id) == null) {
                    val albumId = dao.insertAlbum(
                        AlbumEntity(
                            name = playlist.name,
                            description = playlist.description,
                            coverUri = playlist.coverUrl,
                            defaultCoverKey = "night",
                            accentHex = 0xFF1DB954L,
                            externalPlaylistId = playlist.id
                        )
                    )
                    audiusClient.fetchPlaylistTracks(playlist.id).onSuccess { pTracks ->
                        pTracks.forEachIndexed { idx, track ->
                            val (savedId, wasNew) = upsertOnlineTrackIfNew(track)
                            if (wasNew) newOnlineCount++
                            dao.addTrackToAlbum(AlbumTrackCrossRef(albumId, savedId, idx.toLong()))
                        }
                    }
                }
            }
        }

        SyncResult(
            newOnlineTracks = newOnlineCount,
            newPhoneTracks = newPhoneCount,
            onlineError = if (fetchedTracks.isEmpty()) errorMessage else null
        )
    }

    suspend fun searchOnlineTracks(query: String): Result<List<TrackEntity>> {
        return runCatching {
            val tracks = globalClient.searchEverywhere(query)
            tracks.map { track ->
                val existing = track.externalId?.let { dao.getTrackByExternalId(it) }
                    ?: dao.getTrackBySourceUri(track.sourceUri)
                existing ?: track
            }
        }
    }

    suspend fun mergeCloudLibrary(
        savedTracks: List<SavedTrackDoc>,
        cloudAlbums: List<CloudAlbumDoc>
    ) = withContext(Dispatchers.IO) {
        val keyToLocalTrackId = HashMap<String, Long>()

        for (doc in savedTracks) {
            if (doc.sourceUri.isBlank() || doc.title.isBlank()) continue
            val existing = doc.externalId?.takeIf { it.isNotBlank() }?.let { dao.getTrackByExternalId(it) }
                ?: dao.getTrackBySourceUri(doc.sourceUri)

            val localTrack = if (existing != null) {
                if (existing.isLiked != doc.liked) {
                    dao.setTrackLiked(existing.id, doc.liked)
                }
                existing.copy(isLiked = doc.liked)
            } else {
                val insertedId = dao.insertTrack(
                    TrackEntity(
                        title = doc.title,
                        artist = doc.artist.ifBlank { "فنان" },
                        genre = doc.genre.ifBlank { "Music" },
                        durationMs = doc.durationMs,
                        sourceType = CloudSyncRepository.parseTrackSource(doc.sourceType),
                        sourceUri = doc.sourceUri,
                        externalId = doc.externalId,
                        artworkUri = doc.artworkUri,
                        defaultCoverKey = doc.defaultCoverKey.ifBlank { "chill" },
                        accentHex = doc.accentHex,
                        isLiked = doc.liked
                    )
                )
                dao.getTrackById(insertedId) ?: continue
            }
            val key = doc.id.ifBlank { CloudSyncRepository.stableTrackKey(localTrack) }
            keyToLocalTrackId[key] = localTrack.id
        }

        val currentAlbums = dao.observeAlbumsWithTracks().first()
        for (cAlbum in cloudAlbums) {
            if (cAlbum.name.isBlank()) continue
            val matchingLocal = currentAlbums.firstOrNull {
                (!cAlbum.externalPlaylistId.isNullOrBlank() &&
                    it.album.externalPlaylistId == cAlbum.externalPlaylistId) ||
                    it.album.name.equals(cAlbum.name, ignoreCase = true)
            }
            val albumId = matchingLocal?.album?.id ?: dao.insertAlbum(
                AlbumEntity(
                    name = cAlbum.name,
                    description = cAlbum.description,
                    coverUri = cAlbum.coverUri,
                    defaultCoverKey = cAlbum.defaultCoverKey.ifBlank { "chill" },
                    accentHex = cAlbum.accentHex,
                    externalPlaylistId = cAlbum.externalPlaylistId
                )
            )
            cAlbum.trackKeys.forEachIndexed { idx, tKey ->
                val localTrackId = keyToLocalTrackId[tKey]
                if (localTrackId != null) {
                    dao.addTrackToAlbum(AlbumTrackCrossRef(albumId, localTrackId, idx.toLong()))
                }
            }
        }
    }

    suspend fun ensureTrackPersisted(track: TrackEntity): TrackEntity = withContext(Dispatchers.IO) {
        if (track.id > 0L) {
            val found = dao.getTrackById(track.id)
            if (found != null) return@withContext found
        }
        val existing = track.externalId?.let { dao.getTrackByExternalId(it) }
            ?: dao.getTrackBySourceUri(track.sourceUri)
        if (existing != null) return@withContext existing
        val newId = dao.insertTrack(track)
        dao.getTrackById(newId) ?: track.copy(id = newId)
    }

    private suspend fun upsertOnlineTrackIfNew(track: TrackEntity): Pair<Long, Boolean> {
        val existing = track.externalId?.let { dao.getTrackByExternalId(it) }
            ?: dao.getTrackBySourceUri(track.sourceUri)
        return if (existing != null) {
            existing.id to false
        } else {
            val newId = dao.insertTrack(track)
            newId to true
        }
    }

    private suspend fun rescanSavedPhoneFolders(): Int {
        var added = 0
        val folders = dao.getSavedFolders()
        for (folder in folders) {
            runCatching {
                val uri = Uri.parse(folder.treeUri)
                val extracted = phoneImporter.importFolderTree(uri)
                for (track in extracted) {
                    if (dao.getTrackBySourceUri(track.sourceUri) == null) {
                        dao.insertTrack(track)
                        added++
                    }
                }
            }
        }
        return added
    }

    suspend fun importPhoneAudioFiles(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        val extracted = phoneImporter.importFileUris(uris)
        var addedCount = 0
        for (track in extracted) {
            if (dao.getTrackBySourceUri(track.sourceUri) == null) {
                dao.insertTrack(track)
                addedCount++
            }
        }
        addedCount
    }

    suspend fun importPhoneAudioFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        dao.insertSavedFolder(SavedFolderEntity(treeUri = treeUri.toString()))
        val extracted = phoneImporter.importFolderTree(treeUri)
        var addedCount = 0
        for (track in extracted) {
            if (dao.getTrackBySourceUri(track.sourceUri) == null) {
                dao.insertTrack(track)
                addedCount++
            }
        }
        addedCount
    }

    suspend fun addDirectUrlTrack(
        title: String,
        artist: String,
        url: String,
        genre: String = "رابط مباشر"
    ): Long = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val existing = dao.getTrackBySourceUri(cleanUrl)
        if (existing != null) return@withContext existing.id

        var durationMs = 0L
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(cleanUrl, emptyMap())
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
        }

        val coverKeys = listOf("chill", "energy", "focus", "night")
        val coverKey = coverKeys[(title.hashCode().and(0x7fffffff)) % coverKeys.size]

        dao.insertTrack(
            TrackEntity(
                title = title.trim().ifBlank { "أغنية عبر رابط" },
                artist = artist.trim().ifBlank { "مصدر خارجي" },
                genre = genre,
                durationMs = durationMs,
                sourceType = TrackSource.DIRECT_URL,
                sourceUri = cleanUrl,
                defaultCoverKey = coverKey,
                accentHex = 0xFF8B5CF6,
                downloadStatus = DownloadStatus.NOT_DOWNLOADED
            )
        )
    }

    suspend fun createAlbum(
        name: String,
        description: String,
        coverUri: String?,
        defaultCoverKey: String = "chill",
        initialTrack: TrackEntity? = null
    ): Long = withContext(Dispatchers.IO) {
        val accent = when (defaultCoverKey) {
            "energy" -> 0xFFEC4899
            "focus" -> 0xFF0EA5E9
            "night" -> 0xFF8B5CF6
            else -> 0xFF1DB954
        }
        val albumId = dao.insertAlbum(
            AlbumEntity(
                name = name.trim(),
                description = description.trim(),
                coverUri = coverUri,
                defaultCoverKey = defaultCoverKey,
                accentHex = accent
            )
        )
        if (initialTrack != null) {
            val saved = ensureTrackPersisted(initialTrack)
            dao.addTrackToAlbum(AlbumTrackCrossRef(albumId, saved.id))
        }
        albumId
    }

    suspend fun addTrackToAlbum(albumId: Long, track: TrackEntity) = withContext(Dispatchers.IO) {
        val saved = ensureTrackPersisted(track)
        dao.addTrackToAlbum(AlbumTrackCrossRef(albumId, saved.id))
    }

    suspend fun addTracksToAlbum(albumId: Long, trackIds: List<Long>) = withContext(Dispatchers.IO) {
        trackIds.forEach { id ->
            dao.addTrackToAlbum(AlbumTrackCrossRef(albumId, id))
        }
    }

    suspend fun removeTrackFromAlbum(albumId: Long, trackId: Long) = withContext(Dispatchers.IO) {
        dao.removeTrackFromAlbum(albumId, trackId)
    }

    suspend fun deleteAlbum(albumId: Long) = withContext(Dispatchers.IO) {
        dao.deleteAlbumById(albumId)
    }

    suspend fun deleteTrack(trackId: Long) = withContext(Dispatchers.IO) {
        downloadManager.removeTrackDownload(trackId)
        dao.deleteTrackById(trackId)
    }

    suspend fun toggleLike(track: TrackEntity): TrackEntity = withContext(Dispatchers.IO) {
        val saved = ensureTrackPersisted(track)
        dao.setTrackLiked(saved.id, !saved.isLiked)
        saved.copy(isLiked = !saved.isLiked)
    }

    suspend fun markPlayed(trackId: Long) = withContext(Dispatchers.IO) {
        if (trackId > 0L) {
            dao.markTrackPlayed(trackId)
        }
    }

    suspend fun downloadTrack(track: TrackEntity) = withContext(Dispatchers.IO) {
        val saved = ensureTrackPersisted(track)
        downloadManager.enqueueTrackDownload(saved.id)
    }

    suspend fun downloadAlbum(albumId: Long) {
        downloadManager.downloadAlbumTracks(albumId)
    }

    suspend fun removeTrackDownload(trackId: Long) {
        downloadManager.removeTrackDownload(trackId)
    }

    suspend fun removeAlbumDownloads(albumId: Long) {
        downloadManager.removeAlbumDownloads(albumId)
    }

    fun getPlayableUri(track: TrackEntity): Uri = downloadManager.getPlayableUri(track)
}
