package com.example.data.download

import android.content.Context
import android.net.Uri
import com.example.data.db.MusicDao
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class OfflineDownloadManager(
    private val context: Context,
    private val dao: MusicDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val offlineDir: File
        get() = File(context.filesDir, "offline_tracks").apply { if (!exists()) mkdirs() }

    fun getPlayableUri(track: TrackEntity): Uri {
        val localPath = track.offlineFilePath
        if (track.downloadStatus == DownloadStatus.DOWNLOADED && !localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                return Uri.fromFile(file)
            }
        }
        return Uri.parse(track.sourceUri)
    }

    fun enqueueTrackDownload(trackId: Long) {
        if (activeJobs[trackId]?.isActive == true) return
        val job = scope.launch {
            try {
                val track = dao.getTrackById(trackId) ?: return@launch
                if (track.downloadStatus == DownloadStatus.DOWNLOADED &&
                    !track.offlineFilePath.isNullOrBlank() &&
                    File(track.offlineFilePath).exists()
                ) {
                    return@launch
                }
                dao.updateDownloadState(trackId, DownloadStatus.DOWNLOADING, 5, null, track.fileSizeBytes)
                val targetFile = downloadTrackToOfflineStorage(track) { pct ->
                    scope.launch {
                        dao.updateDownloadState(trackId, DownloadStatus.DOWNLOADING, pct, null, track.fileSizeBytes)
                    }
                }
                dao.updateDownloadState(
                    trackId = trackId,
                    status = DownloadStatus.DOWNLOADED,
                    progress = 100,
                    filePath = targetFile.absolutePath,
                    sizeBytes = targetFile.length()
                )
            } catch (_: Exception) {
                dao.updateDownloadState(trackId, DownloadStatus.FAILED, 0, null, 0L)
            } finally {
                activeJobs.remove(trackId)
            }
        }
        activeJobs[trackId] = job
    }

    suspend fun downloadAlbumTracks(albumId: Long) = withContext(Dispatchers.IO) {
        val albumWithTracks = dao.getAlbumWithTracks(albumId) ?: return@withContext
        albumWithTracks.tracks.forEach { track ->
            if (track.downloadStatus != DownloadStatus.DOWNLOADED) {
                enqueueTrackDownload(track.id)
            }
        }
    }

    suspend fun removeTrackDownload(trackId: Long) = withContext(Dispatchers.IO) {
        activeJobs[trackId]?.cancel()
        activeJobs.remove(trackId)
        val track = dao.getTrackById(trackId) ?: return@withContext
        track.offlineFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.updateDownloadState(trackId, DownloadStatus.NOT_DOWNLOADED, 0, null, 0L)
    }

    suspend fun removeAlbumDownloads(albumId: Long) = withContext(Dispatchers.IO) {
        val albumWithTracks = dao.getAlbumWithTracks(albumId) ?: return@withContext
        albumWithTracks.tracks.forEach { track ->
            removeTrackDownload(track.id)
        }
    }

    private suspend fun downloadTrackToOfflineStorage(
        track: TrackEntity,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val ext = guessExtension(track.sourceUri)
        val targetFile = File(offlineDir, "track_${track.id}.$ext")
        val tmpFile = File(offlineDir, "track_${track.id}.$ext.part")

        if (track.sourceUri.startsWith("http://") || track.sourceUri.startsWith("https://")) {
            val request = Request.Builder().url(track.sourceUri).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body ?: error("Empty body")
                val total = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var copied = 0L
                        var lastPct = 5
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            copied += read
                            val pct = if (total > 0) {
                                ((copied * 95) / total).toInt().coerceIn(5, 99)
                            } else {
                                (lastPct + 4).coerceAtMost(95)
                            }
                            if (pct - lastPct >= 8) {
                                lastPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                }
            }
        } else {
            val uri = Uri.parse(track.sourceUri)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var lastPct = 10
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        val pct = (lastPct + 12).coerceAtMost(95)
                        if (pct > lastPct) {
                            lastPct = pct
                            onProgress(pct)
                        }
                    }
                }
            } ?: error("Cannot open audio URI")
        }

        if (targetFile.exists()) targetFile.delete()
        if (!tmpFile.renameTo(targetFile)) {
            tmpFile.copyTo(targetFile, overwrite = true)
            tmpFile.delete()
        }
        onProgress(100)
        targetFile
    }

    private fun guessExtension(uri: String): String {
        val clean = uri.substringBefore('?').substringAfterLast('.', "").lowercase()
        return if (clean in setOf("mp3", "m4a", "aac", "wav", "ogg", "flac", "opus")) clean else "mp3"
    }
}
