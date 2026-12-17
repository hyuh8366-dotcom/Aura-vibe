package com.example.data.model

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class TrackSource {
    PHONE_LOCAL,
    DIRECT_URL,
    ONLINE_AUDIUS,
    ONLINE_CATALOG
}

enum class DownloadStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED
}

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val artist: String,
    val originalAlbum: String = "",
    val genre: String = "Electronic",
    val durationMs: Long = 0L,
    val sourceType: TrackSource = TrackSource.ONLINE_AUDIUS,
    val sourceUri: String,
    val externalId: String? = null,
    val artworkUri: String? = null,
    val defaultCoverKey: String = "chill",
    val accentHex: Long = 0xFF1DB954,
    val downloadStatus: DownloadStatus = DownloadStatus.NOT_DOWNLOADED,
    val downloadProgress: Int = 0,
    val offlineFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val isLiked: Boolean = false,
    val isNewRelease: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val coverUri: String? = null,
    val defaultCoverKey: String = "chill",
    val accentHex: Long = 0xFF1DB954,
    val externalPlaylistId: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "album_track_cross_ref",
    primaryKeys = ["albumId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("albumId"), Index("trackId")]
)
data class AlbumTrackCrossRef(
    val albumId: Long,
    val trackId: Long,
    val addedOrder: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_folders")
data class SavedFolderEntity(
    @PrimaryKey
    val treeUri: String,
    val addedAt: Long = System.currentTimeMillis()
)

data class AlbumWithTracks(
    @Embedded val album: AlbumEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = AlbumTrackCrossRef::class,
            parentColumn = "albumId",
            entityColumn = "trackId"
        )
    )
    val tracks: List<TrackEntity>
) {
    val totalCount: Int get() = tracks.size
    val downloadedCount: Int get() = tracks.count { it.downloadStatus == DownloadStatus.DOWNLOADED }
    val downloadingCount: Int get() = tracks.count { it.downloadStatus == DownloadStatus.DOWNLOADING }
    val isFullyDownloaded: Boolean get() = tracks.isNotEmpty() && downloadedCount == tracks.size
    val isDownloadingAny: Boolean get() = downloadingCount > 0
    val totalSizeBytes: Long get() = tracks.sumOf { it.fileSizeBytes }
}
