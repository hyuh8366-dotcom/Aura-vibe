package com.example.data.remote

import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Multi-source global music search engine combining:
 * 1) Audius Open Music Network (full-length tracks, Phonk, TikTok edits, Electronic, Hip-Hop)
 * 2) Internet Archive Open Audio (full-length public MP3/OGG recordings)
 * 3) Deezer Global Catalog API & iTunes Public Music Catalog (worldwide commercial songs,
 *    TikTok Phonk, Arabic hits, Pop, Rap, Anime OSTs)
 */
class GlobalMusicCatalogClient(
    private val audiusClient: AudiusMusicClient
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val arabicQueryMap = mapOf(
        "فونك" to listOf("phonk", "brazilian phonk", "drift phonk"),
        "تيكتوك" to listOf("tiktok viral", "phonk tiktok", "sped up"),
        "تيك توك" to listOf("tiktok viral", "phonk tiktok"),
        "راب" to listOf("hip hop rap", "arabic rap"),
        "عربي" to listOf("arabic hits", "arabic pop"),
        "عربية" to listOf("arabic hits", "arabic music"),
        "حزين" to listOf("sad slowed reverb", "arabic sad"),
        "هادئ" to listOf("lofi chill", "ambient chill"),
        "انمي" to listOf("anime ost", "japanese rock"),
        "أنمي" to listOf("anime ost", "anime opening"),
        "جيم" to listOf("gym phonk", "workout phonk"),
        "حماس" to listOf("brazilian phonk", "electronic bass"),
        "مصر" to listOf("egyptian pop", "mahraganat")
    )

    fun expandSearchTerms(rawQuery: String): List<String> {
        val clean = rawQuery.trim()
        if (clean.isEmpty()) return emptyList()
        val terms = linkedSetOf(clean)
        val lower = clean.lowercase()
        arabicQueryMap.forEach { (arKey, expansions) ->
            if (lower.contains(arKey)) {
                terms.addAll(expansions)
            }
        }
        return terms.toList()
    }

    suspend fun fetchTikTokPhonkAndViral(limit: Int = 18): List<TrackEntity> =
        withContext(Dispatchers.IO) {
            coroutineScope {
                val audiusPhonk = async {
                    audiusClient.searchTracks("phonk", limit = limit).getOrDefault(emptyList())
                }
                val audiusBrazilian = async {
                    audiusClient.searchTracks("brazilian phonk", limit = 10).getOrDefault(emptyList())
                }
                val deezerPhonk = async {
                    runCatching { searchDeezer("tiktok phonk", limit = 12) }.getOrDefault(emptyList())
                }
                val combined = (audiusPhonk.await() + audiusBrazilian.await() + deezerPhonk.await())
                    .map { it.copy(genre = "Phonk", isNewRelease = true) }
                deduplicateTracks(combined)
            }
        }

    suspend fun searchEverywhere(rawQuery: String): List<TrackEntity> =
        withContext(Dispatchers.IO) {
            val terms = expandSearchTerms(rawQuery)
            if (terms.isEmpty()) return@withContext emptyList()
            val primaryTerm = terms.first()
            val secondaryTerm = terms.getOrNull(1)

            coroutineScope {
                val audiusPrimary = async {
                    audiusClient.searchTracks(primaryTerm, limit = 25).getOrDefault(emptyList())
                }
                val audiusExpanded = async {
                    if (secondaryTerm != null) {
                        audiusClient.searchTracks(secondaryTerm, limit = 15).getOrDefault(emptyList())
                    } else emptyList()
                }
                val archiveJob = async {
                    runCatching { searchInternetArchive(secondaryTerm ?: primaryTerm, limit = 8) }
                        .getOrDefault(emptyList())
                }
                val deezerJob = async {
                    runCatching { searchDeezer(secondaryTerm ?: primaryTerm, limit = 25) }
                        .getOrDefault(emptyList())
                }
                val itunesJob = async {
                    runCatching { searchItunes(primaryTerm, limit = 20) }
                        .getOrDefault(emptyList())
                }

                // Prioritize full-length open streams (Audius + Internet Archive) first,
                // then global commercial catalog (Deezer + iTunes) so every song in the world appears.
                val merged = buildList {
                    addAll(audiusPrimary.await())
                    addAll(audiusExpanded.await())
                    addAll(archiveJob.await())
                    addAll(deezerJob.await())
                    addAll(itunesJob.await())
                }
                deduplicateTracks(merged)
            }
        }

    private fun searchDeezer(query: String, limit: Int = 25): List<TrackEntity> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://api.deezer.com/search?q=$encoded&limit=$limit"
        val json = getJson(url) ?: return emptyList()
        val data = json.optJSONArray("data") ?: return emptyList()
        val result = mutableListOf<TrackEntity>()
        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            val id = obj.optLong("id", 0L)
            val title = obj.optString("title").trim()
            val preview = obj.optString("preview").trim()
            if (id == 0L || title.isBlank() || preview.isBlank()) continue
            val artist = obj.optJSONObject("artist")?.optString("name")?.trim().orEmpty()
                .ifBlank { "فنان عالمي" }
            val albumObj = obj.optJSONObject("album")
            val albumTitle = albumObj?.optString("title")?.trim().orEmpty()
            val cover = albumObj?.optString("cover_xl")
                ?.ifBlank { albumObj.optString("cover_big") }
                ?.ifBlank { albumObj.optString("cover_medium") }
                ?.takeIf { it.isNotBlank() }

            val extId = "dz_$id"
            result.add(
                TrackEntity(
                    title = title,
                    artist = artist,
                    originalAlbum = albumTitle.ifBlank { "Global Catalog" },
                    genre = if (query.contains("phonk", ignoreCase = true)) "Phonk" else "Global",
                    durationMs = 30_000L,
                    sourceType = TrackSource.ONLINE_CATALOG,
                    sourceUri = preview,
                    externalId = extId,
                    artworkUri = cover,
                    defaultCoverKey = pickCoverKey(extId),
                    accentHex = pickAccent(extId),
                    downloadStatus = DownloadStatus.NOT_DOWNLOADED
                )
            )
        }
        return result
    }

    private fun searchItunes(query: String, limit: Int = 20): List<TrackEntity> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=$limit"
        val json = getJson(url) ?: return emptyList()
        val results = json.optJSONArray("results") ?: return emptyList()
        val list = mutableListOf<TrackEntity>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val trackId = obj.optLong("trackId", 0L)
            val title = obj.optString("trackName").trim()
            val preview = obj.optString("previewUrl").trim()
            if (trackId == 0L || title.isBlank() || preview.isBlank()) continue
            val artist = obj.optString("artistName").trim().ifBlank { "Global Artist" }
            val collection = obj.optString("collectionName").trim()
            val genre = obj.optString("primaryGenreName").trim().ifBlank { "Music" }
            val rawArt = obj.optString("artworkUrl100").trim()
            val highArt = rawArt.replace("100x100bb", "600x600bb").takeIf { it.isNotBlank() }

            val extId = "it_$trackId"
            list.add(
                TrackEntity(
                    title = title,
                    artist = artist,
                    originalAlbum = collection.ifBlank { genre },
                    genre = genre,
                    durationMs = 30_000L,
                    sourceType = TrackSource.ONLINE_CATALOG,
                    sourceUri = preview,
                    externalId = extId,
                    artworkUri = highArt,
                    defaultCoverKey = pickCoverKey(extId),
                    accentHex = pickAccent(extId),
                    downloadStatus = DownloadStatus.NOT_DOWNLOADED
                )
            )
        }
        return list
    }

    private fun searchInternetArchive(query: String, limit: Int = 8): List<TrackEntity> {
        val encodedQuery = URLEncoder.encode("($query) AND mediatype:(audio)", "UTF-8")
        val searchUrl =
            "https://archive.org/advancedsearch.php?q=$encodedQuery&fl[]=identifier,title,creator&rows=$limit&output=json"
        val json = getJson(searchUrl) ?: return emptyList()
        val docs = json.optJSONObject("response")?.optJSONArray("docs") ?: return emptyList()
        val list = mutableListOf<TrackEntity>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier").trim()
            val rawTitle = doc.optString("title").trim()
            if (identifier.isBlank() || rawTitle.isBlank()) continue
            val creator = when (val c = doc.opt("creator")) {
                is JSONArray -> c.optString(0)
                is String -> c
                else -> ""
            }.trim().ifBlank { "Archive Audio" }

            val meta = getJson("https://archive.org/metadata/$identifier") ?: continue
            val files = meta.optJSONArray("files") ?: continue
            var mp3File: String? = null
            var durationSec = 0L
            for (j in 0 until files.length()) {
                val f = files.optJSONObject(j) ?: continue
                val name = f.optString("name")
                val format = f.optString("format")
                if (name.endsWith(".mp3", ignoreCase = true) ||
                    format.contains("MP3", ignoreCase = true)
                ) {
                    mp3File = name
                    durationSec = f.optString("length").toDoubleOrNull()?.toLong() ?: 0L
                    break
                }
            }
            if (mp3File.isNullOrBlank()) continue
            val encodedFile = URLEncoder.encode(mp3File, "UTF-8").replace("+", "%20")
            val streamUrl = "https://archive.org/download/$identifier/$encodedFile"
            val extId = "ia_$identifier"
            list.add(
                TrackEntity(
                    title = rawTitle,
                    artist = creator,
                    originalAlbum = "Internet Archive",
                    genre = "Open Audio",
                    durationMs = durationSec * 1000L,
                    sourceType = TrackSource.ONLINE_CATALOG,
                    sourceUri = streamUrl,
                    externalId = extId,
                    artworkUri = "https://archive.org/services/img/$identifier",
                    defaultCoverKey = pickCoverKey(extId),
                    accentHex = pickAccent(extId),
                    downloadStatus = DownloadStatus.NOT_DOWNLOADED
                )
            )
        }
        return list
    }

    private fun getJson(url: String): JSONObject? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "VibeAura/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string() ?: return@use null
                JSONObject(body)
            }
        }.getOrNull()
    }

    private fun deduplicateTracks(tracks: List<TrackEntity>): List<TrackEntity> {
        val seenUri = HashSet<String>()
        val seenTitleArtist = HashSet<String>()
        val out = mutableListOf<TrackEntity>()
        for (t in tracks) {
            val key = "${t.title.lowercase().trim()}|${t.artist.lowercase().trim()}"
            if (seenUri.add(t.sourceUri) && seenTitleArtist.add(key)) {
                out.add(t)
            }
        }
        return out
    }

    private fun pickAccent(seed: String): Long {
        val accents = listOf(0xFF1DB954L, 0xFF8B5CF6L, 0xFF0EA5E9L, 0xFFEC4899L, 0xFFF59E0BL)
        return accents[(seed.hashCode().and(0x7fffffff)) % accents.size]
    }

    private fun pickCoverKey(seed: String): String {
        val coverKeys = listOf("chill", "energy", "focus", "night")
        return coverKeys[(seed.hashCode().and(0x7fffffff)) % coverKeys.size]
    }
}
