package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DownloadStatus
import com.example.data.model.TrackEntity
import com.example.player.PlaybackUiState
import com.example.player.RepeatUiMode
import com.example.ui.theme.SpotifyBlack
import com.example.ui.theme.SpotifyCard
import com.example.ui.theme.SpotifyCardElevated
import com.example.ui.theme.SpotifyDeepBlack
import com.example.ui.theme.SpotifyGray
import com.example.ui.theme.SpotifyWhite

@Composable
fun SpotifyFloatingMiniPlayer(
    playbackState: PlaybackUiState,
    onExpandClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val accentColor = Color(track.accentHex)
    val tintedSurface = lerp(SpotifyCardElevated, accentColor, 0.28f)
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tintedSurface,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clickable(onClick = onExpandClick)
            .testTag("mini_player")
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 4.dp)
            ) {
                CoverArtwork(
                    artworkUri = track.artworkUri,
                    defaultCoverKey = track.defaultCoverKey,
                    contentDescription = track.title,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.size(42.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = SpotifyWhite,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (track.downloadStatus == DownloadStatus.DOWNLOADED) {
                            OfflineSmallBadge()
                        }
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE0E0E0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onToggleLike(track) },
                    modifier = Modifier.testTag("mini_player_like")
                ) {
                    Icon(
                        imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "إعجاب",
                        tint = if (track.isLiked) MaterialTheme.colorScheme.primary else SpotifyWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_player_play_pause")
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            color = SpotifyWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = SpotifyWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = SpotifyWhite,
                trackColor = Color.White.copy(alpha = 0.22f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenNowPlayingSheet(
    playbackState: PlaybackUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (TrackEntity) -> Unit,
    onDownloadClick: (TrackEntity) -> Unit,
    onAddToAlbumClick: (TrackEntity) -> Unit,
    onSelectQueueItem: (Int) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onSetEqEnabled: (Boolean) -> Unit,
    onSelectEqPreset: (Int) -> Unit,
    onSetEqBand: (Short, Short) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val track = playbackState.currentTrack ?: return
    val accentColor = Color(track.accentHex)
    val primaryAccent = MaterialTheme.colorScheme.primary

    var showQueueSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }

    var isDragging by remember { mutableStateOf(false) }
    var sliderDragMs by remember { mutableFloatStateOf(0f) }

    val totalMs = playbackState.durationMs.coerceAtLeast(1L)
    val displayPosMs = if (isDragging) sliderDragMs.toLong() else playbackState.positionMs.coerceIn(0L, totalMs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(SpotifyBlack, accentColor, 0.55f),
                        lerp(SpotifyBlack, accentColor, 0.22f),
                        SpotifyDeepBlack
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("now_playing_screen")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("now_playing_collapse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "تصغير المشغل",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "التشغيل من",
                        style = MaterialTheme.typography.labelSmall,
                        color = SpotifyGray
                    )
                    Text(
                        text = playbackState.contextLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = SpotifyWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { showToolsSheet = true },
                    modifier = Modifier.testTag("now_playing_tools")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "المعادل والمؤقت والسرعة",
                        tint = if (playbackState.equalizer.enabled || playbackState.sleepTimerRemainingSec > 0 || playbackState.playbackSpeed != 1.0f) {
                            primaryAccent
                        } else SpotifyWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            CoverArtwork(
                artworkUri = track.artworkUri,
                defaultCoverKey = track.defaultCoverKey,
                contentDescription = track.title,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = accentColor,
                        spotColor = accentColor
                    )
            )

            Spacer(modifier = Modifier.weight(0.6f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = SpotifyWhite,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (track.downloadStatus == DownloadStatus.DOWNLOADED) {
                            OfflineSmallBadge()
                        }
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = SpotifyGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onToggleLike(track) },
                    modifier = Modifier.testTag("now_playing_like")
                ) {
                    Icon(
                        imageVector = if (track.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "إعجاب",
                        tint = if (track.isLiked) primaryAccent else SpotifyWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Slider(
                value = displayPosMs.toFloat(),
                onValueChange = {
                    isDragging = true
                    sliderDragMs = it
                },
                onValueChangeFinished = {
                    isDragging = false
                    onSeekTo(sliderDragMs.toLong())
                },
                valueRange = 0f..totalMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = SpotifyWhite,
                    activeTrackColor = SpotifyWhite,
                    inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("now_playing_seekbar")
            )

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formatDuration(displayPosMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = SpotifyGray
                )
                Text(
                    text = formatDuration(totalMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = SpotifyGray
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("now_playing_shuffle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "تشغيل عشوائي",
                        tint = if (playbackState.shuffleEnabled) primaryAccent else SpotifyWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(
                    onClick = onSkipPrevious,
                    modifier = Modifier.testTag("now_playing_prev")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "السابق",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SpotifyWhite,
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(68.dp)
                        .testTag("now_playing_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = SpotifyDeepBlack,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(30.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = SpotifyDeepBlack,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.testTag("now_playing_next")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "التالي",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(38.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("now_playing_repeat")
                ) {
                    Icon(
                        imageVector = if (playbackState.repeatMode == RepeatUiMode.ONE) {
                            Icons.Rounded.RepeatOne
                        } else Icons.Rounded.Repeat,
                        contentDescription = "التكرار",
                        tint = if (playbackState.repeatMode != RepeatUiMode.OFF) primaryAccent else SpotifyWhite,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OfflineDownloadButton(
                        status = track.downloadStatus,
                        progress = track.downloadProgress,
                        onClick = { onDownloadClick(track) },
                        modifier = Modifier.testTag("now_playing_download")
                    )
                    Text(
                        text = when (track.downloadStatus) {
                            DownloadStatus.DOWNLOADED -> "بدون نت"
                            DownloadStatus.DOWNLOADING -> "${track.downloadProgress}%"
                            else -> "تنزيل"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (track.downloadStatus == DownloadStatus.DOWNLOADED) primaryAccent else SpotifyGray
                    )
                }

                IconButton(
                    onClick = { showToolsSheet = true },
                    modifier = Modifier.testTag("now_playing_eq_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = "معادل الصوت",
                        tint = if (playbackState.equalizer.enabled) primaryAccent else SpotifyWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = { onAddToAlbumClick(track) },
                    modifier = Modifier.testTag("now_playing_add_album")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddCircleOutline,
                        contentDescription = "إضافة إلى ألبوم",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = { showQueueSheet = true },
                    modifier = Modifier.testTag("now_playing_queue")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "قائمة الانتظار",
                        tint = SpotifyWhite,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SpotifyCard
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "قائمة الانتظار (${playbackState.queue.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = SpotifyWhite,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    itemsIndexed(playbackState.queue, key = { idx, t -> "${t.sourceUri}_$idx" }) { idx, item ->
                        val active = idx == playbackState.currentIndex
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectQueueItem(idx)
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            CoverArtwork(
                                artworkUri = item.artworkUri,
                                defaultCoverKey = item.defaultCoverKey,
                                contentDescription = item.title,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) primaryAccent else SpotifyWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SpotifyGray,
                                    maxLines = 1
                                )
                            }
                            if (active) {
                                AnimatedEqualizerBars(isPlaying = playbackState.isPlaying)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showToolsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = SpotifyCard
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 28.dp)
            ) {
                // Spicetify / Pro Equalizer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = primaryAccent)
                        Text("معادل الصوت (Equalizer)", style = MaterialTheme.typography.titleMedium, color = SpotifyWhite)
                    }
                    Switch(
                        checked = playbackState.equalizer.enabled,
                        onCheckedChange = onSetEqEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SpotifyDeepBlack,
                            checkedTrackColor = primaryAccent
                        )
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(playbackState.equalizer.presetNames) { idx, name ->
                        FilterChip(
                            selected = playbackState.equalizer.enabled && playbackState.equalizer.presetIndex == idx,
                            onClick = { onSelectEqPreset(idx) },
                            label = { Text(name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryAccent,
                                selectedLabelColor = SpotifyDeepBlack
                            )
                        )
                    }
                }

                if (playbackState.equalizer.bands.isNotEmpty()) {
                    playbackState.equalizer.bands.forEach { band ->
                        val freqLabel = if (band.centerFreqHz >= 1000) {
                            "${band.centerFreqHz / 1000} kHz"
                        } else {
                            "${band.centerFreqHz} Hz"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = freqLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = SpotifyGray,
                                modifier = Modifier.width(56.dp)
                            )
                            Slider(
                                value = band.currentLevelMb.toFloat(),
                                onValueChange = { onSetEqBand(band.bandIndex, it.toInt().toShort()) },
                                valueRange = band.minLevelMb.toFloat()..band.maxLevelMb.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = primaryAccent,
                                    activeTrackColor = primaryAccent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Speed, contentDescription = null, tint = primaryAccent)
                    Text("سرعة التشغيل", style = MaterialTheme.typography.titleMedium, color = SpotifyWhite)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                        FilterChip(
                            selected = playbackState.playbackSpeed == speed,
                            onClick = { onSetSpeed(speed) },
                            label = { Text("${speed}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryAccent,
                                selectedLabelColor = SpotifyDeepBlack
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = primaryAccent)
                    val timerLabel = if (playbackState.sleepTimerRemainingSec > 0) {
                        "مؤقت النوم (متبقي ${playbackState.sleepTimerRemainingSec / 60} د)"
                    } else "مؤقت النوم"
                    Text(timerLabel, style = MaterialTheme.typography.titleMedium, color = SpotifyWhite)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "إيقاف", 15 to "15 د", 30 to "30 د", 60 to "60 د").forEach { (mins, label) ->
                        val active = (mins == 0 && playbackState.sleepTimerRemainingSec == 0) ||
                            (mins > 0 && playbackState.sleepTimerRemainingSec > 0 &&
                                playbackState.sleepTimerRemainingSec <= mins * 60 &&
                                playbackState.sleepTimerRemainingSec > (mins - 15) * 60)
                        FilterChip(
                            selected = active,
                            onClick = { onSetSleepTimer(mins) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = primaryAccent,
                                selectedLabelColor = SpotifyDeepBlack
                            )
                        )
                    }
                }
            }
        }
    }
}
