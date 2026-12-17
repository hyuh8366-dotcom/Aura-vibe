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
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlbumWithTracks
import com.example.data.model.TrackEntity
import com.example.player.PlaybackUiState
import com.example.ui.components.CoverArtwork
import com.example.ui.components.OfflineSmallBadge
import com.example.ui.components.TrackRowItem
import com.example.ui.theme.AuraIndigo
import com.example.ui.theme.AuraTeal
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SpotifyWhite
import com.example.ui.viewmodel.HomeFilter
import java.util.Calendar

@Composable
fun HomeScreen(
    tracks: List<TrackEntity>,
    likedCount: Int,
    downloadedCount: Int,
    recentlyPlayed: List<TrackEntity>,
    albums: List<AlbumWithTracks>,
    homeFilter: HomeFilter,
    isSyncing: Boolean,
    isGuestMode: Boolean,
    userDisplayName: String?,
    playbackState: PlaybackUiState,
    bottomContentPadding: PaddingValues,
    onSelectFilter: (HomeFilter) -> Unit,
    onRefreshSync: () -> Unit,
    onOpenAccountSheet: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenImportSheet: () -> Unit,
    onOpenCreateAlbum: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onOpenLikedCollection: () -> Unit,
    onOpenOfflineCollection: () -> Unit,
    onPlayTracks: (List<TrackEntity>, Int, String) -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDownloadTrack: (TrackEntity) -> Unit,
    onAddToAlbum: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onDeleteTrack: (TrackEntity) -> Unit
) {
    val primaryAccent = MaterialTheme.colorScheme.primary
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "صباح الخير"
            hour < 18 -> "طاب يومك"
            else -> "مساء الخير"
        }
    }

    val phonkAndViral = remember(tracks) {
        tracks.filter {
            it.genre.equals("Phonk", ignoreCase = true) ||
                it.title.contains("phonk", ignoreCase = true)
        }.take(12)
    }

    val newReleases = remember(tracks) {
        tracks.filter { it.isNewRelease }.take(12)
    }

    LazyColumn(
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(SpotifyBlack, primaryAccent, 0.22f),
                        SpotifyBlack,
                        SpotifyBlack
                    ),
                    startY = 0f,
                    endY = 650f
                )
            )
            .testTag("home_screen")
    ) {
        // Spotify + Spicetify Top Header with Account/Guest Pill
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primaryAccent,
                        onClick = onOpenAccountSheet,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_account_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val initial = userDisplayName?.firstOrNull()?.uppercaseChar()?.toString()
                            if (initial != null && !isGuestMode) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SpotifyDeepBlack
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "الحساب ووضع الضيف",
                                    tint = SpotifyDeepBlack,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineMedium,
                            color = SpotifyWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGuestMode) "وضع الضيف • اضغط للحفظ السحابي" else "مزامنة سحابية مفعّلة",
                            style = MaterialTheme.typography.labelSmall,
                            color = primaryAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(onClick = onOpenAccountSheet)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenThemePicker,
                        modifier = Modifier.testTag("home_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "ألوان Spicetify",
                            tint = primaryAccent
                        )
                    }
                    IconButton(
                        onClick = onRefreshSync,
                        modifier = Modifier.testTag("home_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "تحديث الأغاني الجديدة",
                            tint = SpotifyWhite
                        )
                    }
                    IconButton(
                        onClick = onOpenImportSheet,
                        modifier = Modifier.testTag("home_import_button")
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

        if (isSyncing) {
            item {
                LinearProgressIndicator(
                    color = primaryAccent,
                    trackColor = SpotifyCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }
        }

        // Spotify Filter Pills
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                val filters = listOf(
                    HomeFilter.ALL to "الكل",
                    HomeFilter.NEW_RELEASES to "وصل حديثاً",
                    HomeFilter.PHONE to "أغاني الهاتف",
                    HomeFilter.OFFLINE to "بدون إنترنت"
                )
                items(filters) { (filter, label) ->
                    val selected = homeFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
                        shape = CircleShape,
                        border = null,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SpotifyCard,
                            labelColor = SpotifyWhite,
                            selectedContainerColor = primaryAccent,
                            selectedLabelColor = SpotifyDeepBlack
                        ),
                        modifier = Modifier.testTag("home_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // Spotify Signature 2x3 Quick Access Grid
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickAccessTile(
                        title = "الأغاني التي أعجبتك",
                        subtitle = "$likedCount أغنية",
                        gradient = Brush.linearGradient(listOf(AuraViolet, AuraIndigo)),
                        icon = {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = SpotifyWhite, modifier = Modifier.size(22.dp))
                        },
                        onClick = onOpenLikedCollection,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "التنزيلات بدون نت",
                        subtitle = "$downloadedCount محفوظة",
                        gradient = Brush.linearGradient(listOf(SpotifyGreen, AuraTeal)),
                        icon = {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = SpotifyDeepBlack, modifier = Modifier.size(22.dp))
                        },
                        onClick = onOpenOfflineCollection,
                        modifier = Modifier.weight(1f)
                    )
                }

                val quickAlbums = albums.take(4)
                quickAlbums.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { albumItem ->
                            QuickAlbumTile(
                                albumWithTracks = albumItem,
                                onClick = { onOpenAlbum(albumItem.album.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // TikTok Phonk & Viral Shelf
        if (phonkAndViral.isNotEmpty()) {
            item {
                Text(
                    text = "فونك تيكتوك وترند عالمي",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(phonkAndViral, key = { idx, t -> "phonk_${t.sourceUri}_$idx" }) { index, track ->
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onPlayTracks(phonkAndViral, index, "فونك تيكتوك") }
                        ) {
                            CoverArtwork(
                                artworkUri = track.artworkUri,
                                defaultCoverKey = track.defaultCoverKey,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(136.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (playbackState.currentTrack?.sourceUri == track.sourceUri) primaryAccent else SpotifyWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Auto-Synced New Releases Shelf
        if (newReleases.isNotEmpty()) {
            item {
                Text(
                    text = "وصل حديثاً تلقائياً",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(newReleases, key = { idx, t -> "new_${t.sourceUri}_$idx" }) { index, track ->
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onPlayTracks(newReleases, index, "وصل حديثاً") }
                        ) {
                            CoverArtwork(
                                artworkUri = track.artworkUri,
                                defaultCoverKey = track.defaultCoverKey,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(136.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (playbackState.currentTrack?.sourceUri == track.sourceUri) primaryAccent else SpotifyWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Albums Horizontal Carousel
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "الألبومات وقوائم التشغيل",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite
                )
                TextButton(
                    onClick = onOpenCreateAlbum,
                    modifier = Modifier.testTag("home_create_album_btn")
                ) {
                    Text("+ ألبوم جديد", color = primaryAccent)
                }
            }

            if (albums.isEmpty()) {
                Text(
                    text = "أنشئ ألبوماً خاصاً وأضف أي أغنية لتنزيلها بدون نت",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SpotifyGray,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.album.id }) { albumItem ->
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .clickable { onOpenAlbum(albumItem.album.id) }
                                .testTag("home_album_card_${albumItem.album.id}")
                        ) {
                            Box {
                                CoverArtwork(
                                    artworkUri = albumItem.album.coverUri,
                                    defaultCoverKey = albumItem.album.defaultCoverKey,
                                    contentDescription = albumItem.album.name,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(142.dp)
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
                            val offlineHint = if (albumItem.isFullyDownloaded) " • بدون نت" else ""
                            Text(
                                text = "${albumItem.totalCount} أغاني$offlineHint",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (albumItem.isFullyDownloaded) SpotifyGreen else SpotifyGray,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Recently Played Shelf
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Text(
                    text = "تم تشغيله مؤخراً",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(recentlyPlayed, key = { idx, t -> "recent_${t.sourceUri}_$idx" }) { index, track ->
                        Column(
                            modifier = Modifier
                                .width(120.dp)
                                .clickable { onPlayTracks(recentlyPlayed, index, "تم تشغيله مؤخراً") }
                        ) {
                            CoverArtwork(
                                artworkUri = track.artworkUri,
                                defaultCoverKey = track.defaultCoverKey,
                                contentDescription = track.title,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(120.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (playbackState.currentTrack?.sourceUri == track.sourceUri) primaryAccent else SpotifyWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SpotifyGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // All Songs Header + Quick Play / Shuffle
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 6.dp)
            ) {
                Column {
                    Text(
                        text = when (homeFilter) {
                            HomeFilter.PHONE -> "أغاني الهاتف"
                            HomeFilter.OFFLINE -> "المحفوظة بدون إنترنت"
                            HomeFilter.NEW_RELEASES -> "وصل حديثاً"
                            HomeFilter.ALL -> "جميع الأغاني"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = SpotifyWhite
                    )
                    Text(
                        text = "${tracks.size} أغنية جاهزة للتشغيل",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpotifyGray
                    )
                }

                if (tracks.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = {
                            onPlayTracks(tracks.shuffled(), 0, "تشغيل عشوائي")
                        }) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "تشغيل عشوائي", tint = SpotifyGray)
                        }
                        Surface(
                            shape = CircleShape,
                            color = primaryAccent,
                            onClick = { onPlayTracks(tracks, 0, "جميع الأغاني") },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_play_all")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل الكل",
                                    tint = SpotifyDeepBlack,
                                    modifier = Modifier.size(28.dp)
                                )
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = SpotifyGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = if (isSyncing) "جاري تحميل الأغاني الحقيقية..." else "لا توجد أغاني في هذا القسم بعد",
                        style = MaterialTheme.typography.titleMedium,
                        color = SpotifyWhite
                    )
                    Text(
                        text = "اضغط تحديث لجلب أحدث الأغاني أو استورد أغاني الهاتف مباشرة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SpotifyGray
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRefreshSync,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAccent,
                                contentColor = SpotifyDeepBlack
                            )
                        ) {
                            Text("تحديث الآن")
                        }
                        Button(
                            onClick = onOpenImportSheet,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SpotifyCard,
                                contentColor = SpotifyWhite
                            )
                        ) {
                            Text("من الهاتف")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(tracks, key = { idx, t -> "home_${t.id}_${t.sourceUri}_$idx" }) { index, track ->
                TrackRowItem(
                    track = track,
                    isCurrentTrack = playbackState.currentTrack?.sourceUri == track.sourceUri,
                    isPlaying = playbackState.isPlaying,
                    onPlayClick = { onPlayTracks(tracks, index, "المكتبة") },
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

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    gradient: Brush,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SpotifyCard,
        onClick = onClick,
        modifier = modifier.height(58.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .background(gradient)
            ) {
                icon()
            }
            Column(
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SpotifyWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = SpotifyGray,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun QuickAlbumTile(
    albumWithTracks: AlbumWithTracks,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SpotifyCard,
        onClick = onClick,
        modifier = modifier.height(58.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            CoverArtwork(
                artworkUri = albumWithTracks.album.coverUri,
                defaultCoverKey = albumWithTracks.album.defaultCoverKey,
                contentDescription = albumWithTracks.album.name,
                shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp),
                modifier = Modifier.size(58.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .weight(1f)
            ) {
                Text(
                    text = albumWithTracks.album.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SpotifyWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (albumWithTracks.isFullyDownloaded) {
                    Spacer(Modifier.width(4.dp))
                    OfflineSmallBadge()
                }
            }
        }
    }
}
