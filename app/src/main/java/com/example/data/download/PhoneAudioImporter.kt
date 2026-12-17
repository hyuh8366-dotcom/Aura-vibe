package com.example.data.download

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Imports local audio files and folders from the phone using zero-permission SAF (Storage Access Framework)
 * and extracts ID3 metadata + embedded cover art via MediaMetadataRetriever.
 */
class PhoneAudioImporter(private val context: Context) {

    private val artworkDir: File
        get() = File(context.filesDir, "artwork").apply { if (!exists()) mkdirs() }

    private val supportedExtensions = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac", "opus", "webm")

    suspend fun importFileUris(uris: List<Uri>): List<TrackEntity> = withContext(Dispatchers.IO) {
        val result = mutableListOf<TrackEntity>()
        for (uri in uris) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            extractTrackFromUri(uri)?.let { result.add(it) }
        }
        result
    }

    suspend fun importFolderTree(treeUri: Uri): List<TrackEntity> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val audioUris = mutableListOf<Uri>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        collectAudioUrisRecursive(treeUri, rootDocId, audioUris, maxDepth = 4)
        audioUris.mapNotNull { extractTrackFromUri(it) }
    }

    private fun collectAudioUrisRecursive(
        treeUri: Uri,
        parentDocId: String,
        out: MutableList<Uri>,
        maxDepth: Int
    ) {
        if (maxDepth < 0 || out.size >= 200) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext() && out.size < 200) {
                    val docId = cursor.getString(idCol)
                    val mime = cursor.getString(mimeCol).orEmpty()
                    val name = cursor.getString(nameCol).orEmpty()
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        collectAudioUrisRecursive(treeUri, docId, out, maxDepth - 1)
                    } else if (mime.startsWith("audio/") || hasAudioExtension(name)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(docUri)
                    }
                }
            }
        }
    }

    private fun hasAudioExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in supportedExtensions
    }

    private fun extractTrackFromUri(uri: Uri): TrackEntity? {
        val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "أغنية محلية"
        val cleanFallbackTitle = displayName.substringBeforeLast('.').ifBlank { "أغنية من الهاتف" }
        val fileSize = queryFileSize(uri)

        var title = cleanFallbackTitle
        var artist = "ملفات الهاتف"
        var album = ""
        var durationMs = 0L
        var savedArtworkPath: String? = null

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)

            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()
            if (!metaAlbum.isNullOrBlank()) album = metaAlbum.trim()
            durationMs = metaDuration?.toLongOrNull() ?: 0L

            val embeddedArt = retriever.embeddedPicture
            if (embeddedArt != null && embeddedArt.isNotEmpty()) {
                val artFile = File(artworkDir, "art_${uri.toString().hashCode().toUInt()}.jpg")
                if (!artFile.exists()) {
                    FileOutputStream(artFile).use { it.write(embeddedArt) }
                }
                savedArtworkPath = Uri.fromFile(artFile).toString()
            }
        }
        runCatching { retriever.release() }

        val coverKeys = listOf("chill", "energy", "focus", "night")
        val coverKey = coverKeys[(title.hashCode().and(0x7fffffff)) % coverKeys.size]

        return TrackEntity(
            title = title,
            artist = artist,
            originalAlbum = album,
            genre = "أغاني الهاتف",
            durationMs = durationMs,
            sourceType = TrackSource.PHONE_LOCAL,
            sourceUri = uri.toString(),
            artworkUri = savedArtworkPath,
            defaultCoverKey = coverKey,
            accentHex = 0xFF1DB954,
            downloadStatus = DownloadStatus.NOT_DOWNLOADED,
            fileSizeBytes = fileSize
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
        }.getOrNull()
    }

    private fun queryFileSize(uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { c ->
                    if (c.moveToFirst()) c.getLong(0) else 0L
                }
        }.getOrNull() ?: 0L
    }
}
