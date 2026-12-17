package com.example.data.remote

import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OnlinePlaylistSummary(
    val id: String,
    val name: String,
    val description: String,
    val coverUrl: String?,
    val creatorName: String
)

/**
 * Connects to the Audius Open Music API with multi-host failover for full-length
 * streaming tracks, TikTok Phonk / underground new releases, playlists, and search.
 */
class AudiusMusicClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val fallbackHosts = listOf(
        "https://discoveryprovider.audius.co",
        "https://discoveryprovider2.audius.co",
        "https://discoveryprovider3.audius.co",
        "https://api.audius.co"
    )

    @Volatile
    private var cachedHost: String? = null

    private fun resolveHost(): String {
        cachedHost?.let { return it }
        val discovered = runCatching {
            val req = Request.Builder()
                .url("https://api.audius.co")
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                val arr = JSONObject(body).optJSONArray("data") ?: return@use null
                for (i in 0 until arr.length()) {
                    val candidate = arr.optString(i).trimEnd('/')
                    if (candidate.startsWith("https://")) return@use candidate
                }
                null
            }
        }.getOrNull()

        val host = discovered ?: fallbackHosts.first()
        cachedHost = host
        return host
    }

    suspend fun fetchTrendingTracks(
        time: String = "week",
        genre: String? = null,
        limit: Int = 25
    ): Result<List<TrackEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val host = resolveHost()
            val genrePart = if (!genre.isNullOrBlank()) {
                "&genre=${URLEncoder.encode(genre, "UTF-8")}"
            } else ""
            val url = "$host/v1/tracks/trending?time=$time&limit=$limit$genrePart&app_name=VibeAura"
            fetchTrackListFromUrl(url, host, isNewRelease = false)
        }
    }

    suspend fun fetchUndergroundNewReleases(limit: Int = 15): Result<List<TrackEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val host = resolveHost()
                val url = "$host/v1/tracks/trending/underground?limit=$limit&app_name=VibeAura"
                fetchTrackListFromUrl(url, host, isNewRelease = true)
            }
        }

    suspend fun searchTracks(query: String, limit: Int = 30): Result<List<TrackEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val clean = query.trim()
                if (clean.isEmpty()) return@runCatching emptyList()
                val host = resolveHost()
                val encoded = URLEncoder.encode(clean, "UTF-8")
                val url = "$host/v1/tracks/search?query=$encoded&limit=$limit&app_name=VibeAura"
                fetchTrackListFromUrl(url, host, isNewRelease = false)
            }
        }

    suspend fun fetchTrendingPlaylists(limit: Int = 6): Result<List<OnlinePlaylistSummary>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val host = resolveHost()
                val url = "$host/v1/playlists/trending?time=week&limit=$limit&app_name=VibeAura"
                val json = getJsonWithFailover(url)
                val data = json.optJSONArray("data") ?: JSONArray()
                val list = mutableListOf<OnlinePlaylistSummary>()
                for (i in 0 until data.length()) {
                    val obj = data.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("playlist_name").ifBlank { obj.optString("name") }
                    if (id.isBlank() || name.isBlank()) continue
                    val desc = obj.optString("description", "")
                    val user = obj.optJSONObject("user")?.optString("name").orEmpty()
                    val artObj = obj.optJSONObject("artwork")
                    val cover = artObj?.optString("480x480")
                        ?.ifBlank { artObj.optString("150x150") }
                        ?.takeIf { it.isNotBlank() }
                    list.add(
                        OnlinePlaylistSummary(
                            id = id,
                            name = name,
                            description = desc.ifBlank { "قائمة من $user" },
                            coverUrl = cover,
                            creatorName = user.ifBlank { "Audius" }
                        )
                    )
                }
                list
            }
        }

    suspend fun fetchPlaylistTracks(playlistId: String): Result<List<TrackEntity>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val host = resolveHost()
                val url = "$host/v1/playlists/$playlistId/tracks?app_name=VibeAura"
                fetchTrackListFromUrl(url, host, isNewRelease = false)
            }
        }

    private fun fetchTrackListFromUrl(
        url: String,
        host: String,
        isNewRelease: Boolean
    ): List<TrackEntity> {
        val json = getJsonWithFailover(url)
        val data = json.optJSONArray("data") ?: JSONArray()
        val tracks = mutableListOf<TrackEntity>()
        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            parseTrack(obj, cachedHost ?: host, isNewRelease)?.let { tracks.add(it) }
        }
        return tracks
    }

    private fun getJsonWithFailover(primaryUrl: String): JSONObject {
        val pathPart = primaryUrl.substringAfter("/v1/", "")
        val attempts = buildList {
            add(primaryUrl)
            if (pathPart.isNotBlank()) {
                fallbackHosts.forEach { fallback ->
                    val candidate = "$fallback/v1/$pathPart"
                    if (candidate != primaryUrl) add(candidate)
                }
            }
        }

        var lastError: Throwable? = null
        for (attemptUrl in attempts) {
            try {
                val req = Request.Builder()
                    .url(attemptUrl)
                    .header("Accept", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string()
                        if (!body.isNullOrBlank()) {
                            val newHost = attemptUrl.substringBefore("/v1/")
                            if (newHost.startsWith("https://")) cachedHost = newHost
                            return JSONObject(body)
                        }
                    }
                    lastError = IllegalStateException("Audius HTTP ${resp.code}")
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        cachedHost = null
        throw lastError ?: IllegalStateException("Audius unavailable")
    }

    private fun parseTrack(obj: JSONObject, host: String, isNewRelease: Boolean): TrackEntity? {
        val id = obj.optString("id")
        val title = obj.optString("title").trim()
        if (id.isBlank() || title.isBlank()) return null

        val user = obj.optJSONObject("user")
        val artist = user?.optString("name")?.trim().orEmpty().ifBlank { "فنان مستقل" }
        val durationSec = obj.optLong("duration", 0L)
        val genre = obj.optString("genre").trim().ifBlank { "Music" }
        val mood = obj.optString("mood").trim()
        val artObj = obj.optJSONObject("artwork")
        val artworkUrl = artObj?.optString("480x480")
            ?.ifBlank { artObj.optString("150x150") }
            ?.ifBlank { artObj.optString("1000x1000") }
            ?.takeIf { it.isNotBlank() }

        val streamUrl = "$host/v1/tracks/$id/stream?app_name=VibeAura"
        val accents = listOf(0xFF1DB954L, 0xFF8B5CF6L, 0xFF0EA5E9L, 0xFFEC4899L, 0xFFF59E0BL)
        val accent = accents[(id.hashCode().and(0x7fffffff)) % accents.size]
        val coverKeys = listOf("chill", "energy", "focus", "night")
        val coverKey = coverKeys[(id.hashCode().and(0x7fffffff)) % coverKeys.size]

        return TrackEntity(
            title = title,
            artist = artist,
            originalAlbum = mood.ifBlank { genre },
            genre = genre,
            durationMs = durationSec * 1000L,
            sourceType = TrackSource.ONLINE_AUDIUS,
            sourceUri = streamUrl,
            externalId = id,
            artworkUri = artworkUrl,
            defaultCoverKey = coverKey,
            accentHex = accent,
            downloadStatus = DownloadStatus.NOT_DOWNLOADED,
            isNewRelease = isNewRelease
        )
    }
}
