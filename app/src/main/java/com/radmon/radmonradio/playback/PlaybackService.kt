/**
 * Foreground service managing radio stream playback.
 * Handles MediaSession, notifications, and listening time tracking.
 */
package com.radmon.radmonradio.playback
import android.net.Uri
import androidx.media3.common.MediaMetadata
import android.content.Intent
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.radmon.radmonradio.data.repository.ListeningStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

@UnstableApi
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null
    private var notificationManager: CustomNotificationManager? = null
    private var player: ExoPlayer? = null
    private var statsRepository: ListeningStatsRepository? = null
    private var listeningTracker: ListeningTracker? = null
    // the show on air, for listening statistics
    private var listeningShow: ListeningTracker.Show? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var isServiceStarted = false
    // reconnecting, like iOS's RadioStream: only a stream that was playing retries
    private var wasPlaying = false
    private var reconnectAttempts = 0
    private var reconnectJob: Job? = null
    @Volatile
    private var isDestroyed = false
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service initialization started")
        initializeStatsRepository()
        initializeMediaPlayer()
        initializeMediaSession()
        initializeNotificationManager()
        watchSleepTimer()
        watchNowPlaying()
    }

    // puts the Live page's now playing on the stream item, so the notification and lock screen
    // show the song's cover (or the station image during a show) instead of the stream's own tags
    private fun watchNowPlaying() {
        serviceScope.launch {
            NowPlayingInfo.entry.collect { track ->
                val player = player ?: return@collect
                if (track == null || player.mediaItemCount == 0) return@collect
                val item = player.getMediaItemAt(0)
                val metadata = MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.subtitle)
                    .setStation(NowPlayingInfo.STATION_NAME)
                    .setArtworkUri(Uri.parse(track.artworkUrl))
                    .build()
                if (item.mediaMetadata == metadata) return@collect
                // same uri and live settings, so the player updates it in place without rebuffering
                player.replaceMediaItem(0, item.buildUpon().setMediaMetadata(metadata).build())
            }
        }
    }

    // pauses the stream when the sleep timer set on the Live page runs out
    private fun watchSleepTimer() {
        serviceScope.launch {
            SleepTimer.endsAtMillis.collectLatest { endsAt ->
                if (endsAt == null) return@collectLatest
                delay((endsAt - System.currentTimeMillis()).coerceAtLeast(0L))
                player?.pause()
                SleepTimer.cancel()
            }
        }
    }
    
    private fun initializeStatsRepository() {
        val repository = ListeningStatsRepository.getInstance(applicationContext)
        statsRepository = repository
        listeningTracker = ListeningTracker(repository, serviceScope)
        serviceScope.launch {
            NowPlayingInfo.listeningShow.collect { show ->
                listeningShow = show
                trackListening()
            }
        }
        // resetting on the statistics screen starts the count again from now
        serviceScope.launch {
            repository.resets.drop(1).collect { listeningTracker?.onReset() }
        }
    }
    
    private fun initializeMediaPlayer() {
        player = createConfiguredPlayer().apply {
            addListener(createPlayerListener())
            setMediaItem(createStreamMediaItem())
            // ready but paused: the app plays on launch only with "Resume on Launch" on,
            // and the tile, shortcuts and notification send their own play command
            playWhenReady = false
            prepare()
        }
    }
    
    private fun createConfiguredPlayer(): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(DefaultAllocator(true, ALLOCATOR_TRIM_THRESHOLD))
            .setBufferDurationsMs(
                MIN_BUFFER_MS,
                MAX_BUFFER_MS,
                BUFFER_FOR_PLAYBACK_MS,
                BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
            )
            .setTargetBufferBytes(C.LENGTH_UNSET)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        return ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setHandleAudioBecomingNoisy(true)
            // Lets the session (and the in-app volume slider) read and set the device media
            // volume, and report hardware volume-key changes back to controllers.
            .setDeviceVolumeControlEnabled(true)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus= */ true
            )
            .build()
    }
    
    private fun createPlayerListener(): Player.Listener {
        return object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Playback error encountered: ${error.message}", error)
                streamDropped()
            }
            override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
                logPlaybackStateChange(playbackState)
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                trackListening()
                if (isPlaying) {
                    wasPlaying = true
                    reconnectAttempts = 0
                    StreamStatus.clear()
                }
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                trackListening()
                if (playWhenReady) {
                    startFresh()
                } else {
                    // paused: stop any reconnect and forget the old connection's history
                    reconnectJob?.cancel()
                    reconnectJob = null
                    reconnectAttempts = 0
                    wasPlaying = false
                    StreamStatus.clear()
                }
            }
        }
    }
    
    // playing, waiting on the stream (a reconnect carries on the same session), or stopped; as iOS's StreamState
    private fun trackListening() {
        val player = player ?: return
        val state = when {
            player.isPlaying -> ListeningTracker.State.PLAYING
            player.playWhenReady -> ListeningTracker.State.CONNECTING
            else -> ListeningTracker.State.STOPPED
        }
        listeningTracker?.update(state, listeningShow)
    }
    
    private fun createStreamMediaItem(): MediaItem {
        return MediaItem.Builder()
            .setUri(STREAM_URL)
            .setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setMaxPlaybackSpeed(MAX_LIVE_PLAYBACK_SPEED)
                    .build()
            )
            .build()
    }
    
    private fun initializeMediaSession() {
        val contentIntent = android.app.PendingIntent.getActivity(
            this,
            0,
            android.content.Intent(this, com.radmon.radmonradio.MainActivity::class.java),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        mediaSession = MediaSession.Builder(this, requireNotNull(player))
            .setSessionActivity(contentIntent)
            .build()
    }
    
    private fun initializeNotificationManager() {
notificationManager = CustomNotificationManager(
            this,
            requireNotNull(player),
            requireNotNull(mediaSession)
        )
    }

    /**
     * CustomNotificationManager builds its own notification and manages this service's
     * foreground state directly (via its own Player.Listener). Without this override, Media3's
     * built-in default notification system also runs in parallel, producing a second,
     * generic-looking "player" for this app alongside the custom one.
     */
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
    }

    // MARK: - Connecting and reconnecting, mirroring iOS's RadioStream

    /** Play pressed (in the app, notification, tile or shortcut): a failed or stopped stream connects again, at live. */
    private fun startFresh() {
        val player = player ?: return
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
        StreamStatus.clear()
        if (player.playbackState == Player.STATE_IDLE) {
            player.seekToDefaultPosition()
            player.prepare()
        }
    }

    /**
     * The connection failed or dropped. A stream that was playing reconnects with longer waits each time
     * (1, 2, 4, 8, 16, 16 seconds); a first connection fails straight away. Failing shows no message:
     * the play button goes back to play and the badge reads OFFLINE, as on iOS.
     */
    private fun streamDropped() {
        val player = player ?: return
        if (isDestroyed || !player.playWhenReady) return
        val isRecovering = wasPlaying || reconnectAttempts > 0
        if (!isRecovering || reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            fail()
            return
        }
        reconnectAttempts++
        val delayMs = minOf(16_000L, 1_000L shl (reconnectAttempts - 1))
        Log.w(TAG, "Stream dropped, reconnect $reconnectAttempts in ${delayMs}ms")
        StreamStatus.reconnecting()
        reconnectJob?.cancel()
        reconnectJob = serviceScope.launch {
            delay(delayMs)
            val current = this@PlaybackService.player ?: return@launch
            // paused while waiting: leave it
            if (!current.playWhenReady) return@launch
            current.seekToDefaultPosition()
            current.prepare()
        }
    }

    private fun fail() {
        reconnectJob?.cancel()
        reconnectJob = null
        reconnectAttempts = 0
        wasPlaying = false
        StreamStatus.failed()
        // back to paused, so the next play starts a fresh connection
        player?.pause()
        // pause() clears the status via onPlayWhenReadyChanged; keep the failure showing
        StreamStatus.failed()
    }
    
    private fun logPlaybackStateChange(@Player.State state: Int) {
        val stateDescription = when (state) {
            Player.STATE_IDLE -> "IDLE"
            Player.STATE_BUFFERING -> "BUFFERING"
            Player.STATE_READY -> "READY"
            Player.STATE_ENDED -> "ENDED"
            else -> "UNKNOWN"
        }
        Log.d(TAG, "Playback state: $stateDescription")
    }
    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        super.onStartCommand(intent, flags, startId)

        isServiceStarted = true
        // answer the startForegroundService() that may have started us, before anything can fail
        notificationManager?.onServiceStarted()
        handleIntentAction(intent?.action)

        return START_STICKY
    }
    
    private fun handleIntentAction(action: String?) {
        when (action) {
            ACTION_PLAY -> {
                Log.d(TAG, "Play action received")
                mediaSession?.player?.play()
            }
            ACTION_PAUSE -> {
                Log.d(TAG, "Pause action received")
                mediaSession?.player?.pause()
            }
            ACTION_TOGGLE_MUTE -> {
                mediaSession?.player?.toggleDeviceMute()
            }
        }
    }
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }
    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        handleTaskRemoval()
    }

    private fun handleTaskRemoval() {
        // the app doesn't support background playback. stopSelf() alone isn't enough here:
        // it only takes effect once every bound client (e.g. MainActivity's MediaController)
        // has unbound, which can lag behind the task being swiped away. So release everything
        // - stream, media session, notification - immediately instead of waiting for that.
        mediaSession?.player?.apply {
            pause()
            stop()
        }
        releaseResources()
        stopSelf()
    }
    override fun onDestroy() {
        Log.d(TAG, "Service cleanup initiated")
        isDestroyed = true
        releaseResources()
        super.onDestroy()
    }

    @Volatile
    private var hasReleasedResources = false
    private fun releaseResources() {
        if (hasReleasedResources) return
        hasReleasedResources = true
        recordFinalSessionEnd()
        releaseNotificationManager()
        releaseMediaSession()
        releaseMediaPlayer()
        releaseCoroutineScope()
    }
    
    private fun recordFinalSessionEnd() {
        try {
            kotlinx.coroutines.runBlocking {
                listeningTracker?.finish()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record final session", e)
        }
    }
    
    private fun releaseCoroutineScope() {
        serviceScope.cancel()
    }
    
    private fun releaseNotificationManager() {
notificationManager?.hideNotification()
notificationManager = null
    }
    
    private fun releaseMediaSession() {
        mediaSession?.run {
            release()
        }
        mediaSession = null
    }
    
    private fun releaseMediaPlayer() {
        player?.release()
        player = null
    }
    companion object {
        private const val TAG = "PlaybackService"
        private const val ACTION_PLAY = "com.radmon.radmonradio.PLAY"
        private const val ACTION_PAUSE = "com.radmon.radmonradio.PAUSE"
        const val ACTION_TOGGLE_MUTE = "com.radmon.radmonradio.TOGGLE_MUTE"
        private const val STREAM_URL = "https://radio-monash.radiocult.fm/stream"
        private const val MAX_RECONNECT_ATTEMPTS = 6
        private const val ALLOCATOR_TRIM_THRESHOLD = 16
        private const val MIN_BUFFER_MS = 15000
        private const val MAX_BUFFER_MS = 50000
        private const val BUFFER_FOR_PLAYBACK_MS = 2500
        private const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 5000
        private const val MAX_LIVE_PLAYBACK_SPEED = 1.02f
    }
}
