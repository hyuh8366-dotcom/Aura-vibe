package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumWithTracks
import com.example.data.model.TrackEntity
import com.example.player.PlaybackUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraBlue
import com.example.ui.theme.AuraIndigo
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyWhite

private data class BrowseCategory(
    val title: String,
    val queryKey: String,
    val color: Color,
    val coverKey: String
)

private val browseCategories = listOf(
    BrowseCategory("فونك تيكتوك", "phonk", Color(0xFF991B1B), "energy"),
    BrowseCategory("ترند تيكتوك", "tiktok viral", Color(0xFF7C3AED), "night"),
    BrowseCategory("أغاني عربية", "arabic hits", Color(0xFF047857), "chill"),
    BrowseCategory("فونك برازيلي", "brazilian phonk", AuraPink, "energy"),
    BrowseCategory("أغاني الهاتف", "أغاني الهاتف", Color(0xFF1E3A8A), "chill"),
    BrowseCategory("بدون نت", "بدون نت", Color(0xFF065F46), "focus"),
    BrowseCategory("Electronic", "Electronic", AuraTeal, "energy"),
    BrowseCategory("Hip-Hop", "Hip-Hop/Rap", AuraIndigo, "night"),
    BrowseCategory("Pop", "Pop", AuraBlue, "chill"),
    BrowseCategory("Lo-Fi", "Lo-Fi", AuraViolet, "focus"),
    BrowseCategory("Rock", "Rock", AuraAmber, "energy"),
    BrowseCategory("Anime OST", "anime ost", Color(0xFFBE185D), "night")
)

@Composable
fun SearchScreen(
    query: String,
    selectedCategory: String?,
    isSearchingOnline: Boolean,
    filteredTracks: List<TrackEntity>,
    albums: List<AlbumWithTracks>,
    playbackState: PlaybackUiState,
    bottomContentPadding: PaddingValues,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenImportSheet: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onPlayTracks: (List<TrackEntity>, Int, String) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDownloadTrack: (TrackEntity) -> Unit,
    onAddToAlbum: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit
) {
    val primaryAccent = MaterialTheme.colorScheme.primary
    val isSearching = query.isNotBlank() || selectedCategory != null
    val matchingAlbums = if (query.isNotBlank()) {
        albums.filter { it.album.name.contains(query, ignoreCase = true) }
    } else emptyList()

    LazyColumn(
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack)
            .testTag("search_screen")
    ) {
        item {
            Text(
                text = "بحث",
                style = MaterialTheme.typography.headlineLarge,
                color = SpotifyWhite,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Classic Spotify White Search Box
        item {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "ابحث عن أي أغنية بالعالم (فونك، عربي، أجنبي…)",
                        color = Color(0xFF535353),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = SpotifyDeepBlack)
                },
                trailingIcon = {
                    if (query.isNotEmpty() || selectedCategory != null) {
                        IconButton(onClick = {
                            onQueryChange("")
                            onSelectCategory(null)
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث", tint = SpotifyDeepBlack)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = SpotifyWhite,
                    unfocusedContainerColor = SpotifyWhite,
                    focusedTextColor = SpotifyDeepBlack,
                    unfocusedTextColor = SpotifyDeepBlack,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("search_input_field")
            )
        }

        if (isSearchingOnline) {
            item {
                LinearProgressIndicator(
                    color = primaryAccent,
                    trackColor = SpotifyCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }

        if (!isSearching) {
            item {
                Text(
                    text = "تصفح كل الأنواع والعالم",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }

            items(browseCategories.chunked(2)) { pair ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    pair.forEach { cat ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = cat.color,
                            onClick = { onSelectCategory(cat.queryKey) },
                            modifier = Modifier
                                .weight(1f)
                                .height(98.dp)
                                .testTag("search_category_${cat.title}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                CoverArtwork(
                                    artworkUri = null,
                                    defaultCoverKey = cat.coverKey,
                                    contentDescription = cat.title,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .size(66.dp)
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 10.dp, y = 8.dp)
                                        .rotate(22f)
                                )
                                Text(
                                    text = cat.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SpotifyWhite,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (selectedCategory != null) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "التصنيف: $selectedCategory",
                            style = MaterialTheme.typography.titleMedium,
                            color = primaryAccent
                        )
                        Text(
                            text = "إظهار الكل",
                            style = MaterialTheme.typography.labelLarge,
                            color = SpotifyGray,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectCategory(null) }
                                .padding(8.dp)
                        )
                    }
                }
            }

            if (matchingAlbums.isNotEmpty()) {
                item {
                    Text(
                        text = "الألبومات",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpotifyWhite,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(matchingAlbums, key = { it.album.id }) { albumItem ->
                            Column(
                                modifier = Modifier
                                    .width(120.dp)
                                    .clickable { onOpenAlbum(albumItem.album.id) }
                            ) {
                                CoverArtwork(
                                    artworkUri = albumItem.album.coverUri,
                                    defaultCoverKey = albumItem.album.defaultCoverKey,
                                    contentDescription = albumItem.album.name,
                                    modifier = Modifier.size(120.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = albumItem.album.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (filteredTracks.isEmpty() && !isSearchingOnline) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    ) {
                        Text(
                            text = "لا توجد نتائج مطابقة حالياً",
                            style = MaterialTheme.typography.titleMedium,
                            color = SpotifyWhite
                        )
                        Text(
                            text = "تأكد من اتصالك بالإنترنت للبحث في الكتالوج العالمي أو استورد من هاتفك",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpotifyGray
                        )
                        Button(
                            onClick = onOpenImportSheet,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent,
                                contentColor = SpotifyDeepBlack
                            )
                        ) {
                            Text("إضافة أغاني")
                        }
                    }
                }
            } else {
                itemsIndexed(filteredTracks, key = { idx, t -> "search_${t.sourceUri}_$idx" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        isCurrentTrack = playbackState.currentTrack?.sourceUri == track.sourceUri,
                        isPlaying = playbackState.isPlaying,
                        onPlayClick = { onPlayTracks(filteredTracks, index, selectedCategory ?: "نتائج البحث") },
                        onLikeClick = { onToggleLike(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onAddToAlbumClick = { onAddToAlbum(track) },
                        onAddToQueueClick = { onAddToQueue(track) }
                    )
                }
            }
        }
    }
}
