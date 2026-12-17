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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumWithTracks
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.data.model.TrackSource
import com.example.player.PlaybackUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.OfflineSmallBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.components.formatBytes
import com.example.ui.theme.AuraIndigo
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite
import com.example.ui.viewmodel.LibraryFilter

@Composable
fun LibraryScreen(
    allTracks: List<TrackEntity>,
    likedTracks: List<TrackEntity>,
    downloadedTracks: List<TrackEntity>,
    albums: List<AlbumWithTracks>,
    libraryFilter: LibraryFilter,
    isGridMode: Boolean,
    playbackState: PlaybackUiState,
    bottomContentPadding: PaddingValues,
    userDisplayName: String?,
    onOpenAccountSheet: () -> Unit,
    onSelectFilter: (LibraryFilter) -> Unit,
    onToggleGridMode: () -> Unit,
    onOpenImportSheet: () -> Unit,
    onOpenCreateAlbum: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onPlayTracks: (List<TrackEntity>, Int, String) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDownloadTrack: (TrackEntity) -> Unit,
    onAddToAlbum: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit
) {
    val phoneTracks = allTracks.filter { it.sourceType == TrackSource.PHONE_LOCAL }
    val totalOfflineBytes = downloadedTracks.sumOf { it.fileSizeBytes }

    LazyColumn(
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        modifier = Modifier
            .fillMaxSize()
            .background(SpotifyBlack)
            .testTag("library_screen")
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AuraViolet,
                        onClick = onOpenAccountSheet,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("library_account_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val ch = userDisplayName?.firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                            Text(ch, style = MaterialTheme.typography.titleMedium, color = SpotifyWhite)
                        }
                    }
                    Text(
                        text = "مكتبتك",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SpotifyWhite
                    )
                }

                Row {
                    IconButton(
                        onClick = onToggleGridMode,
                        modifier = Modifier.testTag("library_grid_toggle")
                    ) {
                        Icon(
                            imageVector = if (isGridMode) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                            contentDescription = "تبديل العرض",
                            tint = SpotifyWhite
                        )
                    }
                    IconButton(
                        onClick = onOpenImportSheet,
                        modifier = Modifier.testTag("library_add_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "إضافة أغاني أو ألبوم",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                val chips = listOf(
                    LibraryFilter.ALL to "الكل",
                    LibraryFilter.ALBUMS to "الألبومات",
                    LibraryFilter.OFFLINE to "بدون نت (${downloadedTracks.size})",
                    LibraryFilter.PHONE to "أغاني الهاتف (${phoneTracks.size})",
                    LibraryFilter.LIKED to "المفضلة (${likedTracks.size})"
                )
                items(chips) { (filter, label) ->
                    FilterChip(
                        selected = libraryFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        shape = CircleShape,
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SpotifyCard,
                            labelColor = SpotifyWhite,
                            selectedContainerColor = SpotifyGreen,
                            selectedLabelColor = SpotifyDeepBlack
                        ),
                        modifier = Modifier.testTag("library_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Quick action bar
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCreateAlbum,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_create_album_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyGreen)
                    Spacer(Modifier.width(6.dp))
                    Text("إنشاء ألبوم", color = SpotifyWhite)
                }
                OutlinedButton(
                    onClick = onOpenImportSheet,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_import_phone_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = SpotifyGreen)
                    Spacer(Modifier.width(6.dp))
                    Text("استيراد من الهاتف", color = SpotifyWhite)
                }
            }
        }

        // Pinned Collections when ALL
        if (libraryFilter == LibraryFilter.ALL) {
            item {
                Column {
                    PinnedLibraryRow(
                        title = "الأغاني التي أعجبتك",
                        subtitle = "قائمة تشغيل • ${likedTracks.size} أغنية",
                        gradient = Brush.linearGradient(listOf(AuraViolet, AuraIndigo)),
                        icon = { Icon(Icons.Rounded.Favorite, contentDescription = null, tint = SpotifyWhite) },
                        onClick = { onSelectFilter(LibraryFilter.LIKED) }
                    )
                    PinnedLibraryRow(
                        title = "التنزيلات بدون نت",
                        subtitle = "${downloadedTracks.size} أغنية • ${formatBytes(totalOfflineBytes)}",
                        gradient = Brush.linearGradient(listOf(SpotifyGreen, AuraTeal)),
                        icon = { Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = SpotifyDeepBlack) },
                        onClick = { onSelectFilter(LibraryFilter.OFFLINE) }
                    )
                }
            }
        }

        // Albums Section
        if (libraryFilter == LibraryFilter.ALL || libraryFilter == LibraryFilter.ALBUMS) {
            if (isGridMode) {
                items(albums.chunked(2)) { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        pair.forEach { albumItem ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenAlbum(albumItem.album.id) }
                                    .testTag("library_album_grid_${albumItem.album.id}")
                            ) {
                                Box {
                                    CoverArtwork(
                                        artworkUri = albumItem.album.coverUri,
                                        defaultCoverKey = albumItem.album.defaultCoverKey,
                                        contentDescription = albumItem.album.name,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                    )
                                    if (albumItem.isFullyDownloaded) {
                                        OfflineSmallBadge(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(8.dp)
                                                .size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = albumItem.album.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "ألبوم • ${albumItem.totalCount} أغاني",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SpotifyGray
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(albums, key = { "lib_album_${it.album.id}" }) { albumItem ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAlbum(albumItem.album.id) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("library_album_row_${albumItem.album.id}")
                    ) {
                        CoverArtwork(
                            artworkUri = albumItem.album.coverUri,
                            defaultCoverKey = albumItem.album.defaultCoverKey,
                            contentDescription = albumItem.album.name,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = albumItem.album.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = SpotifyWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (albumItem.isFullyDownloaded) {
                                    OfflineSmallBadge()
                                }
                                val dlText = if (albumItem.downloadedCount > 0) {
                                    " • ${albumItem.downloadedCount}/${albumItem.totalCount} بدون نت"
                                } else ""
                                Text(
                                    text = "ألبوم • ${albumItem.totalCount} أغاني$dlText",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (albumItem.isFullyDownloaded) SpotifyGreen else SpotifyGray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Direct Track Lists for specific filters
        val sectionTracks: Pair<String, List<TrackEntity>>? = when (libraryFilter) {
            LibraryFilter.OFFLINE -> "الأغاني المحفوظة بدون نت (${formatBytes(totalOfflineBytes)})" to downloadedTracks
            LibraryFilter.PHONE -> "أغاني الهاتف المستوردة" to phoneTracks
            LibraryFilter.LIKED -> "الأغاني التي أعجبتك" to likedTracks
            else -> null
        }

        if (sectionTracks != null) {
            val (headerTitle, list) = sectionTracks
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(headerTitle, style = MaterialTheme.typography.titleLarge, color = SpotifyWhite, modifier = Modifier.weight(1f))
                    if (list.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = SpotifyGreen,
                            onClick = { onPlayTracks(list, 0, headerTitle) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل الكل", tint = SpotifyDeepBlack)
                            }
                        }
                    }
                }
            }

            if (list.isEmpty()) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    ) {
                        Text(
                            text = when (libraryFilter) {
                                LibraryFilter.OFFLINE -> "لا توجد أغاني منزّلة بعد"
                                LibraryFilter.PHONE -> "لم يتم استيراد أغاني من الهاتف بعد"
                                else -> "لم تضف أغاني للمفضلة بعد"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = SpotifyWhite
                        )
                        Text(
                            text = when (libraryFilter) {
                                LibraryFilter.OFFLINE -> "اضغط على أيقونة التنزيل بجانب أي أغنية أو داخل أي ألبوم للاستماع بدون إنترنت"
                                LibraryFilter.PHONE -> "استورد ملفات أو مجلدات الصوت من جهازك بضغطة واحدة"
                                else -> "اضغط على القلب بجانب أي أغنية لتظهر هنا فوراً"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SpotifyGray
                        )
                        if (libraryFilter == LibraryFilter.PHONE) {
                            Button(
                                onClick = onOpenImportSheet,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SpotifyGreen,
                                    contentColor = SpotifyDeepBlack
                                )
                            ) {
                                Text("استيراد أغاني الهاتف")
                            }
                        }
                    }
                }
            } else {
                if (libraryFilter == LibraryFilter.PHONE && list.any { it.downloadStatus != DownloadStatus.DOWNLOADED }) {
                    item {
                        OutlinedButton(
                            onClick = { list.forEach { onDownloadTrack(it) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = SpotifyGreen)
                            Spacer(Modifier.width(8.dp))
                            Text("حفظ جميع أغاني الهاتف في وضع عدم الاتصال", color = SpotifyWhite)
                        }
                    }
                }
                itemsIndexed(list, key = { _, t -> "lib_track_${t.id}" }) { index, track ->
                    TrackRowItem(
                        track = track,
                        isCurrentTrack = playbackState.currentTrack?.id == track.id,
                        isPlaying = playbackState.isPlaying,
                        onPlayClick = { onPlayTracks(list, index, headerTitle) },
                        onLikeClick = { onToggleLike(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onAddToAlbumClick = { onAddToAlbum(track) },
                        onAddToQueueClick = { onAddToQueue(track) },
                        onDeleteTrackClick = { onDeleteTrack(track) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedLibraryRow(
    title: String,
    subtitle: String,
    gradient: Brush,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(gradient)
        ) {
            icon()
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SpotifyWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SpotifyGray
            )
        }
    }
}
