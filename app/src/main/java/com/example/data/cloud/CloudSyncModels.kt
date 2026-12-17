package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val themePreset: String = "SPOTIFY_GREEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTrackDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val artist: String = "",
    val genre: String = "Music",
    val durationMs: Long = 0L,
    val sourceType: String = "ONLINE_AUDIUS",
    val sourceUri: String = "",
    val externalId: String? = null,
    val artworkUri: String? = null,
    val defaultCoverKey: String = "chill",
    val accentHex: Long = 0xFF1DB954L,
    val liked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudAlbumDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String = "",
    val coverUri: String? = null,
    val defaultCoverKey: String = "chill",
    val accentHex: Long = 0xFF1DB954L,
    val externalPlaylistId: String? = null,
    val trackKeys: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
