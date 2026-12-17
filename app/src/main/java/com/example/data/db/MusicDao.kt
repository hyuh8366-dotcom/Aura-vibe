package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.model.AlbumEntity
import com.example.data.model.AlbumTrackCrossRef
import com.example.data.model.AlbumWithTracks
import com.example.data.model.DownloadStatus
import com.example.data.model.SavedFolderEntity
import com.example.data.model.TrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM tracks ORDER BY isNewRelease DESC, addedAt DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE isLiked = 1 ORDER BY addedAt DESC")
    fun observeLikedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE downloadStatus = :status ORDER BY addedAt DESC")
    fun observeTracksByDownloadStatus(status: DownloadStatus = DownloadStatus.DOWNLOADED): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 12")
    fun observeRecentlyPlayedTracks(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: Long): TrackEntity?

    @Query("SELECT * FROM tracks WHERE sourceUri = :sourceUri LIMIT 1")
    suspend fun getTrackBySourceUri(sourceUri: String): TrackEntity?

    @Query("SELECT * FROM tracks WHERE externalId = :externalId LIMIT 1")
    suspend fun getTrackByExternalId(externalId: String): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: TrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>): List<Long>

    @Update
    suspend fun updateTrack(track: TrackEntity)

    @Query("UPDATE tracks SET isLiked = :liked WHERE id = :trackId")
    suspend fun setTrackLiked(trackId: Long, liked: Boolean)

    @Query("UPDATE tracks SET downloadStatus = :status, downloadProgress = :progress, offlineFilePath = :filePath, fileSizeBytes = :sizeBytes WHERE id = :trackId")
    suspend fun updateDownloadState(
        trackId: Long,
        status: DownloadStatus,
        progress: Int,
        filePath: String?,
        sizeBytes: Long
    )

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :trackId")
    suspend fun markTrackPlayed(trackId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteTrackById(trackId: Long)

    @Query("DELETE FROM tracks WHERE sourceUri LIKE 'catalog://%'")
    suspend fun deleteLegacySyntheticTracks()

    // Albums
    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt DESC")
    fun observeAlbumsWithTracks(): Flow<List<AlbumWithTracks>>

    @Transaction
    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    fun observeAlbumWithTracks(albumId: Long): Flow<AlbumWithTracks?>

    @Transaction
    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    suspend fun getAlbumWithTracks(albumId: Long): AlbumWithTracks?

    @Query("SELECT * FROM albums WHERE externalPlaylistId = :externalPlaylistId LIMIT 1")
    suspend fun getAlbumByExternalId(externalPlaylistId: String): AlbumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("DELETE FROM albums WHERE id = :albumId")
    suspend fun deleteAlbumById(albumId: Long)

    // Album <-> Track CrossRef
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrackToAlbum(crossRef: AlbumTrackCrossRef)

    @Query("DELETE FROM album_track_cross_ref WHERE albumId = :albumId AND trackId = :trackId")
    suspend fun removeTrackFromAlbum(albumId: Long, trackId: Long)

    @Query("SELECT albumId FROM album_track_cross_ref WHERE trackId = :trackId")
    fun observeAlbumIdsForTrack(trackId: Long): Flow<List<Long>>

    // Saved phone folders for automatic rescan
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSavedFolder(folder: SavedFolderEntity)

    @Query("SELECT * FROM saved_folders")
    suspend fun getSavedFolders(): List<SavedFolderEntity>
}
