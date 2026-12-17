package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ArrowCircleDown
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumWithTracks
import com.example.data.model.TrackEntity
import com.example.player.PlaybackUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.OfflineSmallBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatBytes
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite

@Composable
fun AlbumDetailScreen(
    albumWithTracks: AlbumWithTracks?,
    playbackState: PlaybackUiState,
    bottomContentPadding: PaddingValues,
    onBack: () -> Unit,
    onPlayAlbum: (AlbumWithTracks, Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayTrackInAlbum: (List<TrackEntity>, Int, String) -> Unit,
    onDownloadAlbum: (AlbumWithTracks) -> Unit,
    onRemoveAlbumDownloads: (AlbumWithTracks) -> Unit,
    onAddSongsToAlbum: () -> Unit,
    onDeleteAlbum: (AlbumWithTracks) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDownloadTrack: (TrackEntity) -> Unit,
    onAddTrackToOtherAlbum: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onRemoveTrackFromAlbum: (TrackEntity) -> Unit
) {
    BackHandler(onBack = onBack)

    if (albumWithTracks == null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(SpotifyBlack)
        ) {
            CircularProgressIndicator(color = SpotifyGreen)
        }
        return
    }

    val album = albumWithTracks.album
    val tracks = albumWithTracks.tracks
    val accentColor = Color(album.accentHex)
    val isThisAlbumPlaying = playbackState.isPlaying &&
        playbackState.contextLabel == album.name &&
        tracks.any { it.id == playbackState.currentTrack?.id }

    var menuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = bottomContentPadding.calculateBottomPadding() + 28.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack)
            .testTag("album_detail_screen")
    ) {
        // Spotify Dynamic Aura Header + Artwork
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                lerp(SpotifyBlack, accentColor, 0.65f),
                                lerp(SpotifyBlack, accentColor, 0.25f),
                                SpotifyBlack
                            )
                        )
                    )
                    .padding(top = 8.dp, bottom = 12.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Back Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("album_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                tint = SpotifyWhite
                            )
                        }
                    }

                    // Centered Square Album Cover
                    CoverArtwork(
                        artworkUri = album.coverUri,
                        defaultCoverKey = album.defaultCoverKey,
                        contentDescription = album.name,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(210.dp)
                            .align(Alignment.CenterHorizontally)
                            .shadow(
                                elevation = 24.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = accentColor,
                                spotColor = accentColor
                            )
                    )

                    Spacer(Modifier.height(18.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = album.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = SpotifyWhite
                        )
                        if (album.description.isNotBlank()) {
                            Text(
                                text = album.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (albumWithTracks.isFullyDownloaded) {
                                OfflineSmallBadge()
                            }
                            val offlineSummary = when {
                                albumWithTracks.isFullyDownloaded -> " • متاح بالكامل بدون نت (${formatBytes(albumWithTracks.totalSizeBytes)})"
                                albumWithTracks.isDownloadingAny -> " • جاري تنزيل الألبوم (${albumWithTracks.downloadedCount}/${albumWithTracks.totalCount})"
                                albumWithTracks.downloadedCount > 0 -> " • ${albumWithTracks.downloadedCount}/${albumWithTracks.totalCount} بدون نت"
                                else -> ""
                            }
                            Text(
                                text = "Vibe Aura • ${albumWithTracks.totalCount} أغاني$offlineSummary",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (albumWithTracks.isFullyDownloaded) SpotifyGreen else SpotifyGray
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Spotify Album Action Bar: Download Circle + Add (+) + More | Shuffle + Green Play FAB
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Album Offline Download Button (Spotify exact style)
                            IconButton(
                                onClick = {
                                    if (albumWithTracks.isFullyDownloaded) {
                                        onRemoveAlbumDownloads(albumWithTracks)
                                    } else {
                                        onDownloadAlbum(albumWithTracks)
                                    }
                                },
                                modifier = Modifier.testTag("album_download_button")
                            ) {
                                when {
                                    albumWithTracks.isFullyDownloaded -> {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(SpotifyGreen)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = "الألبوم متاح بدون نت",
                                                tint = SpotifyDeepBlack,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }

                                    albumWithTracks.isDownloadingAny -> {
                                        CircularProgressIndicator(
                                            color = SpotifyGreen,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    else -> {
                                        Icon(
                                            imageVector = Icons.Outlined.ArrowCircleDown,
                                            contentDescription = "تنزيل الألبوم بدون نت",
                                            tint = SpotifyGray,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onAddSongsToAlbum,
                                modifier = Modifier.testTag("album_add_songs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = "إضافة أغاني للألبوم",
                                    tint = SpotifyWhite,
                                    modifier = Modifier.size(27.dp)
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { menuExpanded = true },
                                    modifier = Modifier.testTag("album_more_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "خيارات الألبوم",
                                        tint = SpotifyGray
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false },
                                    containerColor = SpotifyCardElevated
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (albumWithTracks.isFullyDownloaded) "إزالة تنزيلات الألبوم" else "تنزيل الألبوم بدون نت",
                                                color = SpotifyWhite
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = SpotifyGreen)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            if (albumWithTracks.isFullyDownloaded) {
                                                onRemoveAlbumDownloads(albumWithTracks)
                                            } else {
                                                onDownloadAlbum(albumWithTracks)
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("حذف الألبوم", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDeleteAlbum(albumWithTracks)
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { onPlayAlbum(albumWithTracks, true) },
                                modifier = Modifier.testTag("album_shuffle_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "تشغيل عشوائي للألبوم",
                                    tint = SpotifyGreen,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = SpotifyGreen,
                                onClick = {
                                    if (isThisAlbumPlaying) onTogglePlayPause()
                                    else onPlayAlbum(albumWithTracks, false)
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("album_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isThisAlbumPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "تشغيل الألبوم",
                                        tint = SpotifyDeepBlack,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    Text(
                        text = "الألبوم فارغ حالياً",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = SpotifyWhite
                    )
                    Text(
                        text = "أضف أي أغنية من هاتفك أو المكتبة ثم اضغط على زر التنزيل للاستماع بدون نت.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpotifyGray
                    )
                    Button(
                        onClick = onAddSongsToAlbum,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SpotifyGreen,
                            contentColor = SpotifyDeepBlack
                        ),
                        modifier = Modifier.testTag("empty_album_add_songs_button")
                    ) {
                        Text("إضافة أغاني للألبوم")
                    }
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> "album_track_${t.id}" }) { index, track ->
                TrackRowItem(
                    track = track,
                    trackNumber = index + 1,
                    isCurrentTrack = playbackState.currentTrack?.id == track.id,
                    isPlaying = playbackState.isPlaying,
                    onPlayClick = { onPlayTrackInAlbum(tracks, index, album.name) },
                    onLikeClick = { onToggleLike(track) },
                    onDownloadClick = { onDownloadTrack(track) },
                    onAddToAlbumClick = { onAddTrackToOtherAlbum(track) },
                    onAddToQueueClick = { onAddToQueue(track) },
                    onRemoveFromAlbumClick = { onRemoveTrackFromAlbum(track) }
                )
            }
        }
    }
}
