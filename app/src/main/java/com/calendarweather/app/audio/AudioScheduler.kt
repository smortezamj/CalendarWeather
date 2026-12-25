package com.calendarweather.app.audio

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.calendarweather.app.weather.Timings
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Pure JVM calculator converting prayer timings + user settings into deduplicated
 * upcoming Adhan and Quran-before-Adhan trigger timestamps across timezone/DST changes.
 */
object AudioScheduleCalculator {

    private val timeRegex = Regex("^(\\d{1,2}):(\\d{2})$")

    fun parseHourMinute(cleanTime: String?): Pair<Int, Int>? {
        if (cleanTime.isNullOrBlank()) return null
        val match = timeRegex.matchEntire(cleanTime.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    /**
     * Generates a deterministic key per date, prayer, kind, and timezone so the same
     * event can never be played or notified twice.
     */
    fun eventKey(
        cal: Calendar,
        slot: PrayerAudioSlot,
        kind: ScheduledAudioKind,
        timeZoneId: String
    ): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d_%s_%s_%s", y, m, d, slot.name, kind.name, timeZoneId)
    }

    fun requestCodeFor(slot: PrayerAudioSlot, kind: ScheduledAudioKind): Int =
        52_000 + slot.ordinal * 10 + kind.ordinal

    /**
     * Computes the next valid trigger for each enabled Adhan and Quran-before-Adhan slot.
     *
     * Rules:
     * - Returns empty list when [isDemoMode] is true (strict Demo Mode isolation).
     * - Respects [timeZone] and rolls past slots to the following day so wall-clock times
     *   survive DST transitions accurately.
     * - Skips any occurrence already present in [IslamicAudioSettings.playedEventKeys].
     */
    fun computeUpcomingEvents(
        timings: Timings?,
        settings: IslamicAudioSettings,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        isDemoMode: Boolean = false
    ): List<ScheduledAudioEvent> {
        if (isDemoMode || timings == null || !settings.masterAdhanEnabled) return emptyList()

        val events = mutableListOf<ScheduledAudioEvent>()

        for (slot in PrayerAudioSlot.entries) {
            val cleanTime = slot.cleanTimeFrom(timings) ?: continue
            val (prayerHour, prayerMinute) = parseHourMinute(cleanTime) ?: continue
            val cfg = settings.settingFor(slot)

            if (cfg.adhanEnabled) {
                val triggerCal = nextWallClockOccurrence(
                    nowMillis = nowMillis,
                    hour = prayerHour,
                    minute = prayerMinute,
                    offsetMinutes = 0,
                    timeZone = timeZone
                )
                val key = eventKey(triggerCal, slot, ScheduledAudioKind.ADHAN, timeZone.id)
                if (key !in settings.playedEventKeys) {
                    events += ScheduledAudioEvent(
                        eventKey = key,
                        slot = slot,
                        kind = ScheduledAudioKind.ADHAN,
                        triggerAtMillis = triggerCal.timeInMillis,
                        trackId = settings.resolvedAdhanTrackId(slot),
                        maxDurationMinutes = 10,
                        prayerTimeText = cleanTime,
                        requestCode = requestCodeFor(slot, ScheduledAudioKind.ADHAN)
                    )
                }
            }

            if (cfg.quranBeforeEnabled) {
                val lead = if (cfg.quranLeadMinutes in QuranLeadInterval.allowedMinutes) {
                    cfg.quranLeadMinutes
                } else {
                    QuranLeadInterval.MIN_10.minutes
                }
                val triggerCal = nextWallClockOccurrence(
                    nowMillis = nowMillis,
                    hour = prayerHour,
                    minute = prayerMinute,
                    offsetMinutes = -lead,
                    timeZone = timeZone
                )
                val key = eventKey(triggerCal, slot, ScheduledAudioKind.QURAN_BEFORE, timeZone.id)
                if (key !in settings.playedEventKeys) {
                    events += ScheduledAudioEvent(
                        eventKey = key,
                        slot = slot,
                        kind = ScheduledAudioKind.QURAN_BEFORE,
                        triggerAtMillis = triggerCal.timeInMillis,
                        trackId = cfg.quranTrackId,
                        maxDurationMinutes = cfg.quranMaxDurationMinutes.coerceIn(1, lead),
                        prayerTimeText = cleanTime,
                        requestCode = requestCodeFor(slot, ScheduledAudioKind.QURAN_BEFORE)
                    )
                }
            }
        }

        return events.sortedBy { it.triggerAtMillis }
    }

    private fun nextWallClockOccurrence(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        offsetMinutes: Int,
        timeZone: TimeZone
    ): Calendar {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, offsetMinutes)
        }
        // Roll forward by one calendar day in the target timezone if already passed
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.timeInMillis = nowMillis
            cal.add(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.add(Calendar.MINUTE, offsetMinutes)
        }
        return cal
    }
}

data class AlarmScheduleReport(
    val scheduledCount: Int,
    val usedExactAlarms: Boolean,
    val exactAlarmPermissionGranted: Boolean
)

/**
 * Android AlarmManager scheduler respecting exact-alarm permissions on Android 12+
 * with graceful fallback to inexact Doze-aware alarms when exact alarms are not granted.
 */
object AudioAlarmScheduler {

    const val ACTION_TRIGGER_AUDIO = "com.calendarweather.app.action.TRIGGER_ISLAMIC_AUDIO"
    const val EXTRA_EVENT_KEY = "event_key"
    const val EXTRA_SLOT = "slot"
    const val EXTRA_KIND = "kind"
    const val EXTRA_TRACK_ID = "track_id"
    const val EXTRA_MAX_DURATION_MIN = "max_duration_min"
    const val EXTRA_PRAYER_TIME = "prayer_time"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return am.canScheduleExactAlarms()
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (slot in PrayerAudioSlot.entries) {
            for (kind in ScheduledAudioKind.entries) {
                val rc = AudioScheduleCalculator.requestCodeFor(slot, kind)
                val intent = Intent(context, IslamicAudioReceiver::class.java).apply {
                    action = ACTION_TRIGGER_AUDIO
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    rc,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE
                )
                if (pi != null) {
                    am.cancel(pi)
                    pi.cancel()
                }
            }
        }
    }

    /**
     * Reconciles all Adhan & Quran-before-Adhan alarms from stored settings and timings.
     * Refuses to schedule anything in Demo Mode.
     */
    fun reconcile(
        context: Context,
        timingsOverride: Timings? = null,
        isDemoMode: Boolean = false
    ): AlarmScheduleReport {
        if (isDemoMode) {
            return AlarmScheduleReport(0, false, canScheduleExactAlarms(context))
        }
        val store = AudioStore(context)
        val settings = store.loadSettings()
        val timings = timingsOverride ?: store.loadLastPrayerTimings()
        val exactAllowed = canScheduleExactAlarms(context)

        cancelAll(context)

        val events = AudioScheduleCalculator.computeUpcomingEvents(
            timings = timings,
            settings = settings,
            nowMillis = System.currentTimeMillis(),
            timeZone = TimeZone.getDefault(),
            isDemoMode = false
        )
        if (events.isEmpty()) {
            return AlarmScheduleReport(0, exactAllowed, exactAllowed)
        }

        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return AlarmScheduleReport(0, false, exactAllowed)

        var scheduled = 0
        for (event in events) {
            val intent = Intent(context, IslamicAudioReceiver::class.java).apply {
                action = ACTION_TRIGGER_AUDIO
                putExtra(EXTRA_EVENT_KEY, event.eventKey)
                putExtra(EXTRA_SLOT, event.slot.name)
                putExtra(EXTRA_KIND, event.kind.name)
                putExtra(EXTRA_TRACK_ID, event.trackId)
                putExtra(EXTRA_MAX_DURATION_MIN, event.maxDurationMinutes)
                putExtra(EXTRA_PRAYER_TIME, event.prayerTimeText)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                event.requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            try {
                if (exactAllowed) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.triggerAtMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.triggerAtMillis, pi)
                }
                scheduled++
            } catch (_: SecurityException) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, event.triggerAtMillis, pi)
                scheduled++
            }
        }

        return AlarmScheduleReport(
            scheduledCount = scheduled,
            usedExactAlarms = exactAllowed,
            exactAlarmPermissionGranted = exactAllowed
        )
    }
}
