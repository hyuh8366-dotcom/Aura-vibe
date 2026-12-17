package com.example.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata as PlatformMediaMetadata
import android.media.audiofx.Equalizer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.MainActivity
import com.example.R

data class EqBandInfo(
    val bandIndex: Short,
    val centerFreqHz: Int,
    val minLevelMb: Short,
    val maxLevelMb: Short,
    val currentLevelMb: Short
)

data class EqualizerUiState(
    val enabled: Boolean = false,
    val presetIndex: Int = 0,
    val presetNames: List<String> = listOf("عادي", "Bass Boost", "إلكترونيك", "بوب", "روك", "هادئ"),
    val bands: List<EqBandInfo> = emptyList()
)

class VibePlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "vibe_aura_playback_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_PLAY_PAUSE = "com.example.vibe.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.vibe.ACTION_NEXT"
        const val ACTION_PREV = "com.example.vibe.ACTION_PREV"
        const val ACTION_STOP = "com.example.vibe.ACTION_STOP"
    }

    inner class LocalBinder : Binder() {
        fun getService(): VibePlaybackService = this@VibePlaybackService
    }

    private val binder = LocalBinder()

    lateinit var exoPlayer: ExoPlayer
        private set

    private var platformMediaSession: MediaSession? = null
    private var equalizer: Equalizer? = null
    private var currentTitle: String = "Vibe Aura"
    private var currentArtist: String = "جاهز للتشغيل"
    private var isForegroundActive = false

    private var onEqChanged: ((EqualizerUiState) -> Unit)? = null
    private var eqState = EqualizerUiState()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val httpFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
            .setUserAgent("VibeAura/1.0 (Android)")

        val dataSourceFactory = DefaultDataSource.Factory(this, httpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                initOrRebindEqualizer(audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePlatformMediaSession()
                updateNotification(isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                updatePlatformMediaSession()
            }
        })

        initOrRebindEqualizer(exoPlayer.audioSessionId)
        setupPlatformMediaSession()
    }

    private fun setupPlatformMediaSession() {
        val session = MediaSession(this, "VibeAuraMediaSession")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                exoPlayer.play()
            }

            override fun onPause() {
                exoPlayer.pause()
            }

            override fun onSkipToNext() {
                if (exoPlayer.hasNextMediaItem()) {
                    exoPlayer.seekToNextMediaItem()
                    exoPlayer.play()
                }
            }

            override fun onSkipToPrevious() {
                if (exoPlayer.currentPosition > 3500L) {
                    exoPlayer.seekTo(0L)
                } else if (exoPlayer.hasPreviousMediaItem()) {
                    exoPlayer.seekToPreviousMediaItem()
                }
            }

            override fun onSeekTo(pos: Long) {
                exoPlayer.seekTo(pos)
                updatePlatformMediaSession()
            }

            override fun onStop() {
                exoPlayer.pause()
                stopForegroundCompat()
            }
        })
        session.isActive = true
        platformMediaSession = session
    }

    fun setEqualizerListener(listener: (EqualizerUiState) -> Unit) {
        onEqChanged = listener
        listener(eqState)
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        runCatching {
            equalizer?.enabled = enabled
            eqState = eqState.copy(enabled = enabled)
            onEqChanged?.invoke(eqState)
        }
    }

    fun applyEqualizerPreset(presetIdx: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            val count = eq.numberOfBands.toInt()
            val minMb = eq.bandLevelRange[0]
            val maxMb = eq.bandLevelRange[1]
            val mid = ((minMb + maxMb) / 2).toInt()
            val span = (maxMb - mid).coerceAtLeast(300)

            val weights: List<Float> = when (presetIdx) {
                1 -> listOf(0.8f, 0.55f, 0.1f, 0.1f, 0.2f) // Bass Boost
                2 -> listOf(0.6f, 0.2f, -0.15f, 0.45f, 0.65f) // Electronic
                3 -> listOf(-0.1f, 0.35f, 0.55f, 0.3f, -0.1f) // Pop
                4 -> listOf(0.55f, 0.25f, -0.1f, 0.35f, 0.6f) // Rock
                5 -> listOf(-0.25f, 0.15f, 0.45f, 0.45f, 0.1f) // Chill / Vocal
                else -> List(count) { 0f } // Normal
            }

            for (i in 0 until count) {
                val w = weights.getOrElse(i) { 0f }
                val target = (mid + (span * w)).toInt().coerceIn(minMb.toInt(), maxMb.toInt()).toShort()
                eq.setBandLevel(i.toShort(), target)
            }
            eqState = eqState.copy(enabled = true, presetIndex = presetIdx, bands = readEqBands(eq))
            onEqChanged?.invoke(eqState)
        }
    }

    fun setEqualizerBandLevel(bandIndex: Short, levelMb: Short) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            eq.setBandLevel(bandIndex, levelMb)
            eqState = eqState.copy(enabled = true, presetIndex = -1, bands = readEqBands(eq))
            onEqChanged?.invoke(eqState)
        }
    }

    private fun initOrRebindEqualizer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId == 0) return
        runCatching {
            equalizer?.release()
            val eq = Equalizer(0, sessionId)
            eq.enabled = eqState.enabled
            equalizer = eq
            eqState = eqState.copy(bands = readEqBands(eq))
            onEqChanged?.invoke(eqState)
        }
    }

    private fun readEqBands(eq: Equalizer): List<EqBandInfo> {
        val range = eq.bandLevelRange
        val min = range[0]
        val max = range[1]
        val count = eq.numberOfBands.toInt()
        return (0 until count).map { i ->
            val idx = i.toShort()
            EqBandInfo(
                bandIndex = idx,
                centerFreqHz = eq.getCenterFreq(idx) / 1000,
                minLevelMb = min,
                maxLevelMb = max,
                currentLevelMb = eq.getBandLevel(idx)
            )
        }
    }

    fun updateNowPlayingMeta(title: String, artist: String) {
        currentTitle = title
        currentArtist = artist
        updatePlatformMediaSession()
        updateNotification(exoPlayer.isPlaying)
    }

    private fun updatePlatformMediaSession() {
        val session = platformMediaSession ?: return
        val stateCode = when {
            exoPlayer.isPlaying -> PlaybackState.STATE_PLAYING
            exoPlayer.playbackState == Player.STATE_BUFFERING -> PlaybackState.STATE_BUFFERING
            exoPlayer.playbackState == Player.STATE_READY -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_STOPPED
        }
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP

        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .setState(stateCode, exoPlayer.currentPosition, exoPlayer.playbackParameters.speed)
            .build()
        session.setPlaybackState(playbackState)

        val meta = PlatformMediaMetadata.Builder()
            .putString(PlatformMediaMetadata.METADATA_KEY_TITLE, currentTitle)
            .putString(PlatformMediaMetadata.METADATA_KEY_ARTIST, currentArtist)
            .putLong(PlatformMediaMetadata.METADATA_KEY_DURATION, exoPlayer.duration.coerceAtLeast(0L))
            .build()
        session.setMetadata(meta)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
            ACTION_NEXT -> if (exoPlayer.hasNextMediaItem()) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.play()
            }
            ACTION_PREV -> if (exoPlayer.currentPosition > 3500L) exoPlayer.seekTo(0L)
            else if (exoPlayer.hasPreviousMediaItem()) exoPlayer.seekToPreviousMediaItem()
            ACTION_STOP -> {
                exoPlayer.pause()
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun updateNotification(isPlaying: Boolean) {
        if (exoPlayer.mediaItemCount == 0) return
        val notif = buildNotification(isPlaying)
        if (isPlaying) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notif,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notif)
            }
            isForegroundActive = true
        } else if (isForegroundActive) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.notify(NOTIFICATION_ID, notif)
        }
    }

    private fun buildNotification(isPlaying: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionIntent(ACTION_PREV, 1)
        val playPausePending = serviceActionIntent(ACTION_PLAY_PAUSE, 2)
        val nextPending = serviceActionIntent(ACTION_NEXT, 3)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val playPauseIcon = if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val playPauseLabel = if (isPlaying) "إيقاف مؤقت" else "تشغيل"

        @Suppress("DEPRECATION")
        builder
            .setContentTitle(currentTitle)
            .setContentText(currentArtist)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(openIntent)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .addAction(android.R.drawable.ic_media_previous, "السابق", prevPending)
            .addAction(playPauseIcon, playPauseLabel, playPausePending)
            .addAction(android.R.drawable.ic_media_next, "التالي", nextPending)

        platformMediaSession?.let { session ->
            builder.style = Notification.MediaStyle()
                .setMediaSession(session.sessionToken)
                .setShowActionsInCompactView(0, 1, 2)
        }

        return builder.build()
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, VibePlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تشغيل الموسيقى - Vibe Aura",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "إشعار التحكم بالموسيقى أثناء التشغيل بالخلفية"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun stopForegroundCompat() {
        if (isForegroundActive) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForegroundActive = false
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!exoPlayer.playWhenReady || exoPlayer.mediaItemCount == 0) {
            stopForegroundCompat()
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching { equalizer?.release() }
        platformMediaSession?.run {
            isActive = false
            release()
        }
        exoPlayer.release()
        super.onDestroy()
    }
}
