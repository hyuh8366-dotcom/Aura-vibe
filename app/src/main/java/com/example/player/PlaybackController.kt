package com.example.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.model.TrackEntity
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RepeatUiMode {
    OFF,
    ALL,
    ONE
}

data class PlaybackUiState(
    val currentTrack: TrackEntity? = null,
    val queue: List<TrackEntity> = emptyList(),
    val currentIndex: Int = -1,
    val contextLabel: String = "Vibe Aura",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatUiMode = RepeatUiMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0,
    val equalizer: EqualizerUiState = EqualizerUiState(),
    val errorMessage: String? = null
)

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var boundService: VibePlaybackService? = null
    private var isBound = false
    private var pendingAction: ((VibePlaybackService) -> Unit)? = null

    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = boundService?.exoPlayer
            _state.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = player?.duration?.takeIf { d -> d > 0 }
                        ?: it.currentTrack?.durationMs
                        ?: it.durationMs
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncCurrentTrackFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatUiMode.ONE
                Player.REPEAT_MODE_ALL -> RepeatUiMode.ALL
                else -> RepeatUiMode.OFF
            }
            _state.update { it.copy(repeatMode = mapped) }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "تعذر تشغيل المقطع الصوتي: ${error.localizedMessage ?: "تحقق من الاتصال أو الملف"}"
                )
            }
        }
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val localBinder = service as? VibePlaybackService.LocalBinder ?: return
            val svc = localBinder.getService()
            boundService = svc
            svc.exoPlayer.addListener(playerListener)
            svc.setEqualizerListener { eqUi ->
                _state.update { it.copy(equalizer = eqUi) }
            }
            syncCurrentTrackFromPlayer()
            pendingAction?.invoke(svc)
            pendingAction = null
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            boundService = null
        }
    }

    fun connect() {
        if (isBound) return
        val intent = Intent(context, VibePlaybackService::class.java)
        isBound = context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun playQueue(
        tracks: List<TrackEntity>,
        startIndex: Int = 0,
        contextLabel: String = "المكتبة"
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)

        scope.launch {
            val persistedList = tracks.mapIndexed { idx, t ->
                if (idx == safeIndex || t.id > 0L) repository.ensureTrackPersisted(t) else t
            }
            val activeTrack = persistedList[safeIndex]

            _state.update {
                it.copy(
                    queue = persistedList,
                    currentIndex = safeIndex,
                    currentTrack = activeTrack,
                    contextLabel = contextLabel,
                    durationMs = activeTrack.durationMs,
                    errorMessage = null
                )
            }

            val mediaItems = persistedList.map { track ->
                buildMediaItem(track, repository.getPlayableUri(track))
            }

            ensureForegroundServiceStarted()
            executeOrQueue { svc ->
                val player = svc.exoPlayer
                player.setMediaItems(mediaItems, safeIndex, 0L)
                player.prepare()
                player.play()
                svc.updateNowPlayingMeta(activeTrack.title, activeTrack.artist)
            }
            repository.markPlayed(activeTrack.id)
        }
    }

    fun addToQueue(track: TrackEntity) {
        scope.launch {
            val saved = repository.ensureTrackPersisted(track)
            val uri = repository.getPlayableUri(saved)
            val item = buildMediaItem(saved, uri)
            if (_state.value.queue.isEmpty()) {
                playQueue(listOf(saved), 0, "قائمة الانتظار")
            } else {
                _state.update { it.copy(queue = it.queue + saved) }
                executeOrQueue { svc ->
                    svc.exoPlayer.addMediaItem(item)
                }
            }
        }
    }

    fun syncTrackMetadata(updatedTracks: List<TrackEntity>) {
        val byId = updatedTracks.associateBy { it.id }
        _state.update { current ->
            val newQueue = current.queue.map { if (it.id > 0L) byId[it.id] ?: it else it }
            val newCurrent = current.currentTrack?.let { if (it.id > 0L) byId[it.id] ?: it else it }
            current.copy(queue = newQueue, currentTrack = newCurrent)
        }
    }

    fun togglePlayPause() {
        val svc = boundService ?: run {
            connect()
            return
        }
        val player = svc.exoPlayer
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE && _state.value.queue.isNotEmpty()) {
                playQueue(_state.value.queue, _state.value.currentIndex.coerceAtLeast(0), _state.value.contextLabel)
            } else {
                ensureForegroundServiceStarted()
                player.play()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        boundService?.exoPlayer?.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun skipNext() {
        val player = boundService?.exoPlayer ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNextMediaItem()
            player.play()
        } else if (_state.value.queue.isNotEmpty()) {
            player.seekTo(0, 0L)
            player.play()
        }
    }

    fun skipPrevious() {
        val player = boundService?.exoPlayer ?: return
        if (player.currentPosition > 3500L) {
            player.seekTo(0L)
        } else if (player.hasPreviousMediaItem()) {
            player.seekToPreviousMediaItem()
        }
    }

    fun toggleShuffle() {
        val player = boundService?.exoPlayer ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val player = boundService?.exoPlayer ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        boundService?.exoPlayer?.setPlaybackParameters(PlaybackParameters(clamped))
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        boundService?.setEqualizerEnabled(enabled)
    }

    fun applyEqualizerPreset(presetIndex: Int) {
        boundService?.applyEqualizerPreset(presetIndex)
    }

    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) {
        boundService?.setEqualizerBandLevel(bandIndex, levelMb)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = 0) }
            return
        }
        val totalSeconds = minutes * 60
        _state.update { it.copy(sleepTimerRemainingSec = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining--
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            boundService?.exoPlayer?.pause()
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        stopTicker()
        sleepTimerJob?.cancel()
        boundService?.exoPlayer?.removeListener(playerListener)
        if (isBound) {
            runCatching { context.unbindService(serviceConnection) }
            isBound = false
        }
        boundService = null
    }

    private fun ensureForegroundServiceStarted() {
        val intent = Intent(context, VibePlaybackService::class.java)
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun executeOrQueue(action: (VibePlaybackService) -> Unit) {
        val svc = boundService
        if (svc != null) {
            action(svc)
        } else {
            pendingAction = action
            connect()
        }
    }

    private fun syncCurrentTrackFromPlayer() {
        val svc = boundService ?: return
        val player: ExoPlayer = svc.exoPlayer
        val idx = player.currentMediaItemIndex
        val queue = _state.value.queue
        val track = queue.getOrNull(idx)
        val duration = player.duration.takeIf { it > 0 } ?: track?.durationMs ?: 0L
        _state.update {
            it.copy(
                currentIndex = if (track != null) idx else it.currentIndex,
                currentTrack = track ?: it.currentTrack,
                isPlaying = player.isPlaying,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = duration
            )
        }
        if (track != null) {
            svc.updateNowPlayingMeta(track.title, track.artist)
            scope.launch { repository.markPlayed(track.id) }
        }
    }

    private fun startTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (true) {
                val player = boundService?.exoPlayer
                if (player != null) {
                    val dur = player.duration.takeIf { it > 0 } ?: _state.value.durationMs
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                            durationMs = dur,
                            isPlaying = player.isPlaying
                        )
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun buildMediaItem(track: TrackEntity, playableUri: Uri): MediaItem {
        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.originalAlbum.ifBlank { "Vibe Aura" })
        track.artworkUri?.let { art ->
            runCatching { metadataBuilder.setArtworkUri(Uri.parse(art)) }
        }
        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(playableUri)
            .setMediaMetadata(metadataBuilder.build())
            .build()
    }
}
