package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.data.model.AlbumEntity
import com.example.data.model.AlbumTrackCrossRef
import com.example.data.model.DownloadStatus
import com.example.data.model.SavedFolderEntity
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource

class MusicTypeConverters {
    @TypeConverter
    fun fromTrackSource(value: TrackSource): String = value.name

    @TypeConverter
    fun toTrackSource(value: String): TrackSource =
        runCatching { TrackSource.valueOf(value) }.getOrDefault(TrackSource.ONLINE_AUDIUS)

    @TypeConverter
    fun fromDownloadStatus(value: DownloadStatus): String = value.name

    @TypeConverter
    fun toDownloadStatus(value: String): DownloadStatus =
        runCatching { DownloadStatus.valueOf(value) }.getOrDefault(DownloadStatus.NOT_DOWNLOADED)
}

@Database(
    entities = [
        TrackEntity::class,
        AlbumEntity::class,
        AlbumTrackCrossRef::class,
        SavedFolderEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(MusicTypeConverters::class)
abstract class VibeAuraDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao

    companion object {
        @Volatile
        private var INSTANCE: VibeAuraDatabase? = null

        fun getInstance(context: Context): VibeAuraDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VibeAuraDatabase::class.java,
                    "vibe_aura.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
