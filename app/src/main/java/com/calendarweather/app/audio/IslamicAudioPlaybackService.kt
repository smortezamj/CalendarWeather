package com.calendarweather.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.calendarweather.app.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Shared playback state bus observed by the Islamic Audio Hub and Audio Settings screens.
 */
object IslamicAudioController {

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    internal fun update(newState: AudioPlaybackState) {
        _state.value = newState
    }

    fun playLocalFile(
        context: Context,
        track: AudioTrack,
        localFile: File,
        volume: Float,
        subtitleFa: String = track.category.labelFa,
        maxDurationMinutes: Int = 0,
        isDemoMode: Boolean = false
    ): Boolean {
        if (isDemoMode) {
            _state.value = AudioPlaybackState(
                status = PlaybackStatus.ERROR,
                trackId = track.id,
                titleFa = track.titleFa,
                errorMessageFa = "در حالت آزمایشی پخش واقعی صدا غیرفعال است."
            )
            return false
        }
        if (!localFile.exists() || localFile.length() <= 0L) {
            _state.value = AudioPlaybackState(
                status = PlaybackStatus.ERROR,
                trackId = track.id,
                titleFa = track.titleFa,
                errorMessageFa = "فایل صوتی این مورد دانلود یا متصل نشده است."
            )
            return false
        }

        val intent = Intent(context, IslamicAudioPlaybackService::class.java).apply {
            action = IslamicAudioPlaybackService.ACTION_PLAY
            putExtra(IslamicAudioPlaybackService.EXTRA_TRACK_ID, track.id)
            putExtra(IslamicAudioPlaybackService.EXTRA_TITLE, track.titleFa)
            putExtra(IslamicAudioPlaybackService.EXTRA_SUBTITLE, subtitleFa)
            putExtra(IslamicAudioPlaybackService.EXTRA_FILE_PATH, localFile.absolutePath)
            putExtra(IslamicAudioPlaybackService.EXTRA_VOLUME, volume.coerceIn(0f, 1f))
            putExtra(IslamicAudioPlaybackService.EXTRA_MAX_DURATION_MIN, maxDurationMinutes)
        }
        return startServiceSafely(context, intent)
    }

    fun togglePauseResume(context: Context) {
        val current = _state.value.status
        val action = when (current) {
            PlaybackStatus.PLAYING -> IslamicAudioPlaybackService.ACTION_PAUSE
            PlaybackStatus.PAUSED -> IslamicAudioPlaybackService.ACTION_RESUME
            else -> return
        }
        context.startService(
            Intent(context, IslamicAudioPlaybackService::class.java).apply { this.action = action }
        )
    }

    fun stop(context: Context) {
        context.startService(
            Intent(context, IslamicAudioPlaybackService::class.java).apply {
                action = IslamicAudioPlaybackService.ACTION_STOP
            }
        )
        _state.value = AudioPlaybackState(status = PlaybackStatus.IDLE)
    }

    fun clearError() {
        if (_state.value.status == PlaybackStatus.ERROR || _state.value.status == PlaybackStatus.COMPLETED) {
            _state.value = AudioPlaybackState(status = PlaybackStatus.IDLE)
        }
    }

    private fun startServiceSafely(context: Context, intent: Intent): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            true
        } catch (e: Exception) {
            _state.value = AudioPlaybackState(
                status = PlaybackStatus.ERROR,
                errorMessageFa = "شروع سرویس پخش صوتی ممکن نشد: محدودیت پس‌زمینه سیستم."
            )
            false
        }
    }
}

/**
 * Foreground mediaPlayback service for offline Adhan, Quran, and Ramadan Dua playback.
 * Handles audio focus, phone call interruptions, notification playback controls,
 * and automatic Quran duration stopping.
 */
class IslamicAudioPlaybackService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var pausedByTransientFocusLoss = false
    private var currentTrackId: String? = null
    private var currentTitle: String = "پخش صوتی اسلامی"
    private var currentSubtitle: String = ""
    private var currentVolume: Float = 0.85f

    private val handler = Handler(Looper.getMainLooper())
    private val autoStopRunnable = Runnable { stopPlaybackAndService() }
    private val progressRunnable = object : Runnable {
        override fun run() {
            val mp = mediaPlayer
            if (mp != null) {
                runCatching {
                    if (mp.isPlaying) {
                        IslamicAudioController.update(
                            IslamicAudioController.state.value.copy(
                                status = PlaybackStatus.PLAYING,
                                positionMs = mp.currentPosition,
                                durationMs = mp.duration.coerceAtLeast(0)
                            )
                        )
                    }
                }
                handler.postDelayed(this, 1000L)
            }
        }
    }

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> stopPlaybackAndService()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (mediaPlayer?.isPlaying == true) {
                    pausedByTransientFocusLoss = true
                    pausePlayback()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                mediaPlayer?.setVolume((currentVolume * 0.25f).coerceIn(0f, 1f), (currentVolume * 0.25f).coerceIn(0f, 1f))
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                mediaPlayer?.setVolume(currentVolume, currentVolume)
                if (pausedByTransientFocusLoss) {
                    pausedByTransientFocusLoss = false
                    resumePlayback()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val trackId = intent.getStringExtra(EXTRA_TRACK_ID)
                val title = intent.getStringExtra(EXTRA_TITLE) ?: "پخش صوتی اسلامی"
                val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
                val filePath = intent.getStringExtra(EXTRA_FILE_PATH)
                val volume = intent.getFloatExtra(EXTRA_VOLUME, 0.85f).coerceIn(0f, 1f)
                val maxDurationMinutes = intent.getIntExtra(EXTRA_MAX_DURATION_MIN, 0)
                startPlayback(trackId, title, subtitle, filePath, volume, maxDurationMinutes)
            }
            ACTION_PAUSE -> pausePlayback()
            ACTION_RESUME -> resumePlayback()
            ACTION_STOP -> stopPlaybackAndService()
        }
        return START_NOT_STICKY
    }

    private fun startPlayback(
        trackId: String?,
        title: String,
        subtitle: String,
        filePath: String?,
        volume: Float,
        maxDurationMinutes: Int
    ) {
        currentTrackId = trackId
        currentTitle = title
        currentSubtitle = subtitle
        currentVolume = volume
        pausedByTransientFocusLoss = false

        val notification = buildNotification(isPlaying = true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val file = filePath?.let { File(it) }
        if (file == null || !file.exists() || file.length() <= 0L) {
            IslamicAudioController.update(
                AudioPlaybackState(
                    status = PlaybackStatus.ERROR,
                    trackId = trackId,
                    titleFa = title,
                    errorMessageFa = "فایل صوتی روی دستگاه موجود نیست."
                )
            )
            stopPlaybackAndService(keepErrorState = true)
            return
        }

        if (!requestAudioFocus()) {
            IslamicAudioController.update(
                AudioPlaybackState(
                    status = PlaybackStatus.ERROR,
                    trackId = trackId,
                    titleFa = title,
                    errorMessageFa = "امکان دریافت تمرکز صوتی (Audio Focus) وجود ندارد."
                )
            )
            stopPlaybackAndService(keepErrorState = true)
            return
        }

        releasePlayerOnly()
        IslamicAudioController.update(
            AudioPlaybackState(
                status = PlaybackStatus.PREPARING,
                trackId = trackId,
                titleFa = title,
                subtitleFa = subtitle,
                isOfflineFile = true
            )
        )

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setVolume(volume, volume)
                setOnPreparedListener { player ->
                    player.start()
                    IslamicAudioController.update(
                        AudioPlaybackState(
                            status = PlaybackStatus.PLAYING,
                            trackId = trackId,
                            titleFa = title,
                            subtitleFa = subtitle,
                            positionMs = 0,
                            durationMs = player.duration.coerceAtLeast(0),
                            isOfflineFile = true
                        )
                    )
                    updateNotification(isPlaying = true)
                    handler.removeCallbacks(progressRunnable)
                    handler.post(progressRunnable)
                    if (maxDurationMinutes > 0) {
                        handler.removeCallbacks(autoStopRunnable)
                        handler.postDelayed(autoStopRunnable, maxDurationMinutes * 60_000L)
                    }
                }
                setOnCompletionListener {
                    IslamicAudioController.update(
                        AudioPlaybackState(
                            status = PlaybackStatus.COMPLETED,
                            trackId = trackId,
                            titleFa = title,
                            subtitleFa = subtitle,
                            isOfflineFile = true
                        )
                    )
                    stopPlaybackAndService(keepCompletedState = true)
                }
                setOnErrorListener { _, _, _ ->
                    IslamicAudioController.update(
                        AudioPlaybackState(
                            status = PlaybackStatus.ERROR,
                            trackId = trackId,
                            titleFa = title,
                            errorMessageFa = "فرمت فایل صوتی قابل پخش نیست یا فایل آسیب دیده است."
                        )
                    )
                    stopPlaybackAndService(keepErrorState = true)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            IslamicAudioController.update(
                AudioPlaybackState(
                    status = PlaybackStatus.ERROR,
                    trackId = trackId,
                    titleFa = title,
                    errorMessageFa = "خطا در آماده‌سازی فایل صوتی."
                )
            )
            stopPlaybackAndService(keepErrorState = true)
        }
    }

    private fun pausePlayback() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                handler.removeCallbacks(progressRunnable)
                IslamicAudioController.update(
                    IslamicAudioController.state.value.copy(
                        status = PlaybackStatus.PAUSED,
                        positionMs = mp.currentPosition
                    )
                )
                updateNotification(isPlaying = false)
            }
        }
    }

    private fun resumePlayback() {
        val mp = mediaPlayer ?: return
        if (!requestAudioFocus()) return
        runCatching {
            mp.start()
            IslamicAudioController.update(
                IslamicAudioController.state.value.copy(status = PlaybackStatus.PLAYING)
            )
            updateNotification(isPlaying = true)
            handler.removeCallbacks(progressRunnable)
            handler.post(progressRunnable)
        }
    }

    private fun stopPlaybackAndService(
        keepErrorState: Boolean = false,
        keepCompletedState: Boolean = false
    ) {
        handler.removeCallbacks(progressRunnable)
        handler.removeCallbacks(autoStopRunnable)
        releasePlayerOnly()
        abandonAudioFocus()
        if (!keepErrorState && !keepCompletedState) {
            IslamicAudioController.update(AudioPlaybackState(status = PlaybackStatus.IDLE))
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releasePlayerOnly() {
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
            focusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
            focusRequest = null
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(audioFocusListener)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "پخش صوتی اذان، قرآن و ادعیه",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "کنترل پخش فایل‌های صوتی مذهبی"
                    setSound(null, null)
                }
            )
        }
    }

    private fun updateNotification(isPlaying: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIFICATION_ID, buildNotification(isPlaying))
    }

    private fun buildNotification(isPlaying: Boolean): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val contentPi = if (launchIntent != null) {
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else {
            null
        }

        val toggleIntent = Intent(this, IslamicAudioPlaybackService::class.java).apply {
            action = if (isPlaying) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePi = PendingIntent.getService(
            this,
            1,
            toggleIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, IslamicAudioPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(currentTitle)
            .setContentText(
                buildString {
                    if (currentSubtitle.isNotBlank()) append(currentSubtitle).append(" • ")
                    append(if (isPlaying) "در حال پخش" else "متوقف شده")
                }
            )
            .setOngoing(isPlaying)
            .setContentIntent(contentPi)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "توقف موقت" else "ادامه",
                togglePi
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "قطع پخش", stopPi)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)
        handler.removeCallbacks(autoStopRunnable)
        releasePlayerOnly()
        abandonAudioFocus()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "islamic_audio_playback_v1"
        const val NOTIFICATION_ID = 53_100

        const val ACTION_PLAY = "com.calendarweather.app.audio.PLAY"
        const val ACTION_PAUSE = "com.calendarweather.app.audio.PAUSE"
        const val ACTION_RESUME = "com.calendarweather.app.audio.RESUME"
        const val ACTION_STOP = "com.calendarweather.app.audio.STOP"

        const val EXTRA_TRACK_ID = "extra_track_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_FILE_PATH = "extra_file_path"
        const val EXTRA_VOLUME = "extra_volume"
        const val EXTRA_MAX_DURATION_MIN = "extra_max_duration_min"
    }
}
