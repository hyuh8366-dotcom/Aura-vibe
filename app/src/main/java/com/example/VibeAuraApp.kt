package com.example

import android.app.Application
import com.example.data.db.VibeAuraDatabase
import com.example.data.download.OfflineDownloadManager
import com.example.data.download.PhoneAudioImporter
import com.example.data.remote.AudiusMusicClient
import com.example.data.remote.GlobalMusicCatalogClient
import com.example.data.repository.MusicRepository
import com.example.player.PlaybackController

class VibeAuraApp : Application() {

    lateinit var database: VibeAuraDatabase
        private set

    lateinit var repository: MusicRepository
        private set

    lateinit var playbackController: PlaybackController
        private set

    override fun onCreate() {
        super.onCreate()
        database = VibeAuraDatabase.getInstance(this)
        val dao = database.musicDao()
        val downloadManager = OfflineDownloadManager(this, dao)
        val phoneImporter = PhoneAudioImporter(this)
        val audiusClient = AudiusMusicClient()
        val globalClient = GlobalMusicCatalogClient(audiusClient)
        repository = MusicRepository(this, dao, downloadManager, phoneImporter, audiusClient, globalClient)
        playbackController = PlaybackController(this, repository)
    }
}
