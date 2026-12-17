package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite

@Composable
fun TrackRowItem(
    track: TrackEntity,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToAlbumClick: () -> Unit,
    onAddToQueueClick: () -> Unit,
    onDeleteTrackClick: (() -> Unit)? = null,
    onRemoveFromAlbumClick: (() -> Unit)? = null,
    trackNumber: Int? = null,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlayClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("track_row_${track.id}")
    ) {
        if (trackNumber != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.width(28.dp)
            ) {
                if (isCurrentTrack) {
                    AnimatedEqualizerBars(isPlaying = isPlaying)
                } else {
                    Text(
                        text = trackNumber.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = SpotifyGray
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        CoverArtwork(
            artworkUri = track.artworkUri,
            defaultCoverKey = track.defaultCoverKey,
            contentDescription = track.title,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.size(50.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isCurrentTrack && trackNumber == null) {
                    AnimatedEqualizerBars(isPlaying = isPlaying)
                }
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (isCurrentTrack) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = if (isCurrentTrack) SpotifyGreen else SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (track.downloadStatus == DownloadStatus.DOWNLOADED) {
                    OfflineSmallBadge()
                }
                if (track.sourceType == TrackSource.PHONE_LOCAL) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "من الهاتف",
                        tint = SpotifyGray,
                        modifier = Modifier.size(13.dp)
                    )
                }
                val durText = if (track.durationMs > 0) " • ${formatDuration(track.durationMs)}" else ""
                Text(
                    text = "${track.artist}$durText",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotifyGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        OfflineDownloadButton(
            status = track.downloadStatus,
            progress = track.downloadProgress,
            onClick = onDownloadClick,
            modifier = Modifier.testTag("download_track_${track.id}")
        )

        IconButton(
            onClick = onLikeClick,
            modifier = Modifier.testTag("like_track_${track.id}")
        ) {
            Icon(
                imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (track.isLiked) "إزالة من المفضلة" else "إعجاب",
                tint = if (track.isLiked) SpotifyGreen else SpotifyGray,
                modifier = Modifier.size(21.dp)
            )
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.testTag("track_more_${track.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "خيارات الأغنية",
                    tint = SpotifyGray,
                    modifier = Modifier.size(21.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = SpotifyCardElevated
            ) {
                DropdownMenuItem(
                    text = { Text("إضافة إلى ألبوم", color = SpotifyWhite) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Album, contentDescription = null, tint = SpotifyGreen)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToAlbumClick()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            if (track.downloadStatus == DownloadStatus.DOWNLOADED) "إزالة التنزيل" else "تنزيل بدون نت",
                            color = SpotifyWhite
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = SpotifyGreen)
                    },
                    onClick = {
                        menuExpanded = false
                        onDownloadClick()
                    }
                )
                DropdownMenuItem(
                    text = { Text("إضافة لقائمة الانتظار", color = SpotifyWhite) },
                    leadingIcon = {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = SpotifyGray)
                    },
                    onClick = {
                        menuExpanded = false
                        onAddToQueueClick()
                    }
                )
                if (onRemoveFromAlbumClick != null) {
                    DropdownMenuItem(
                        text = { Text("إزالة من هذا الألبوم", color = SpotifyWhite) },
                        leadingIcon = {
                            Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null, tint = SpotifyGray)
                        },
                        onClick = {
                            menuExpanded = false
                            onRemoveFromAlbumClick()
                        }
                    )
                }
                if (onDeleteTrackClick != null) {
                    DropdownMenuItem(
                        text = { Text("حذف من المكتبة", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDeleteTrackClick()
                        }
                    )
                }
            }
        }
    }
}
