package com.calendarweather.app.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.notify.SmartReminderWorker

/**
 * Internal receiver triggered by scheduled Adhan and Quran-before-Adhan alarms.
 * Enforces duplicate prevention and falls back honestly to a prayer-time notification
 * when no real local audio file is configured/downloaded.
 */
class IslamicAudioReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AudioAlarmScheduler.ACTION_TRIGGER_AUDIO) return

        val store = AudioStore(context)
        val settings = store.loadSettings()
        if (!settings.masterAdhanEnabled) return

        val eventKey = intent.getStringExtra(AudioAlarmScheduler.EXTRA_EVENT_KEY) ?: return
        if (!store.markEventPlayed(eventKey)) {
            // Duplicate trigger guard: already handled.
            return
        }

        val slot = PrayerAudioSlot.entries.firstOrNull {
            it.name == intent.getStringExtra(AudioAlarmScheduler.EXTRA_SLOT)
        } ?: return
        val kind = ScheduledAudioKind.entries.firstOrNull {
            it.name == intent.getStringExtra(AudioAlarmScheduler.EXTRA_KIND)
        } ?: return
        val trackId = intent.getStringExtra(AudioAlarmScheduler.EXTRA_TRACK_ID)
        val maxDurationMin = intent.getIntExtra(AudioAlarmScheduler.EXTRA_MAX_DURATION_MIN, 5)
        val prayerTimeText = intent.getStringExtra(AudioAlarmScheduler.EXTRA_PRAYER_TIME).orEmpty()

        val catalog = store.loadCachedCatalog()
        val track = trackId?.let { id -> catalog.tracks.firstOrNull { it.id == id } }
        val downloadManager = AudioDownloadManager(context)
        val hasLocal = track != null && downloadManager.hasLocalFile(track.id)

        if (track != null && hasLocal) {
            val localFile = downloadManager.localFileFor(track.id)
            val volume = if (kind == ScheduledAudioKind.ADHAN) settings.adhanVolume else settings.quranVolume
            IslamicAudioController.playLocalFile(
                context = context,
                track = track,
                localFile = localFile,
                volume = volume,
                subtitleFa = "${kind.labelFa} ${slot.labelFa} • ${PersianDate.faTime(prayerTimeText)}",
                maxDurationMinutes = if (kind == ScheduledAudioKind.QURAN_BEFORE) maxDurationMin else 0,
                isDemoMode = false
            )
        } else {
            // Honest fallback notification instead of simulating audio playback
            postPrayerNotification(
                context = context,
                id = AudioScheduleCalculator.requestCodeFor(slot, kind),
                title = if (kind == ScheduledAudioKind.ADHAN) {
                    "وقت اذان ${slot.labelFa}"
                } else {
                    "زمان تلاوت پیش از اذان ${slot.labelFa}"
                },
                body = if (prayerTimeText.isNotBlank()) {
                    "ساعت ${PersianDate.faTime(prayerTimeText)} • فایل صوتی انتخاب‌شده هنوز دانلود یا متصل نشده است."
                } else {
                    "فایل صوتی انتخاب‌شده هنوز دانلود یا متصل نشده است."
                }
            )
        }

        // Schedule next day's occurrences strictly after handling the current trigger.
        AudioAlarmScheduler.reconcile(context, isDemoMode = false)
    }

    private fun postPrayerNotification(context: Context, id: Int, title: String, body: String) {
        if (!SmartReminderWorker.hasNotificationPermission(context)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "اطلاع‌رسانی اوقات اذان",
                    NotificationManager.IMPORTANCE_HIGH
                )
            )
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pi = PendingIntent.getActivity(
            context,
            id,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "prayer_adhan_alerts_v1"
    }
}

/**
 * System broadcast receiver that recalculates Adhan & Quran alarms after device reboot,
 * clock changes, or timezone/DST updates.
 */
class IslamicAudioRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                AudioAlarmScheduler.reconcile(context, isDemoMode = false)
            }
        }
    }
}
