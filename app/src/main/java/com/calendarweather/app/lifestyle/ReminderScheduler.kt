package com.calendarweather.app.lifestyle

import com.calendarweather.app.calendar.PersianDate
import java.util.Calendar
import java.util.TimeZone

/**
 * Pure JVM scheduler and validator for ONCE, DAILY, and WEEKLY Smart Reminders.
 * Uses [Calendar] and explicit [TimeZone] so DST, midnight, and week-boundary
 * transitions are handled accurately and are deterministically unit-testable.
 */
object ReminderScheduler {

    /** Persian week order mapped to [Calendar.DAY_OF_WEEK] constants. */
    val persianWeekdays: List<Pair<Int, String>> = listOf(
        Calendar.SATURDAY to "شنبه",
        Calendar.SUNDAY to "یکشنبه",
        Calendar.MONDAY to "دوشنبه",
        Calendar.TUESDAY to "سه‌شنبه",
        Calendar.WEDNESDAY to "چهارشنبه",
        Calendar.THURSDAY to "پنجشنبه",
        Calendar.FRIDAY to "جمعه"
    )

    private val weekdayOrderMap: Map<Int, Int> =
        persianWeekdays.mapIndexed { index, pair -> pair.first to index }.toMap()

    fun uniqueWorkName(reminderId: String): String = "smart_reminder_$reminderId"

    /**
     * Returns a Persian validation error message, or `null` if the reminder configuration is valid.
     */
    fun validate(
        reminder: SmartReminder,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (reminder.title.isBlank()) {
            return "عنوان یادآور نمی‌تواند خالی باشد."
        }
        if (reminder.hour !in 0..23 || reminder.minute !in 0..59) {
            return "ساعت یا دقیقه انتخاب‌شده معتبر نیست."
        }
        if (reminder.repeat == ReminderRepeat.WEEKLY) {
            val validDays = reminder.selectedWeekdays.filter { it in 1..7 }
            if (validDays.isEmpty()) {
                return "برای یادآور هفتگی حداقل یک روز هفته را انتخاب کنید."
            }
        }
        if (reminder.repeat == ReminderRepeat.ONCE &&
            reminder.enabled &&
            !reminder.completed &&
            reminder.scheduledDateJdn != null
        ) {
            val exact = dateTimeMillis(
                jdn = reminder.scheduledDateJdn,
                hour = reminder.hour,
                minute = reminder.minute,
                timeZone = timeZone
            )
            if (exact <= nowMillis) {
                return "زمان انتخاب‌شده برای یادآور یک‌بار گذشته است."
            }
        }
        return null
    }

    /**
     * Calculates the next trigger epoch millis for an enabled, uncompleted reminder.
     * Returns `null` when the reminder is disabled, completed, invalid, or in the past (for ONCE with explicit date).
     */
    fun nextTriggerMillis(
        reminder: SmartReminder,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        if (!reminder.enabled || reminder.completed) return null
        if (validate(reminder, nowMillis, timeZone) != null) return null

        return when (reminder.repeat) {
            ReminderRepeat.ONCE -> {
                if (reminder.scheduledDateJdn != null) {
                    val target = dateTimeMillis(
                        jdn = reminder.scheduledDateJdn,
                        hour = reminder.hour,
                        minute = reminder.minute,
                        timeZone = timeZone
                    )
                    if (target > nowMillis) target else null
                } else {
                    nextDailyOccurrence(nowMillis, reminder.hour, reminder.minute, timeZone)
                }
            }
            ReminderRepeat.DAILY -> {
                nextDailyOccurrence(nowMillis, reminder.hour, reminder.minute, timeZone)
            }
            ReminderRepeat.WEEKLY -> {
                val validDays = reminder.selectedWeekdays.filter { it in 1..7 }.toSet()
                if (validDays.isEmpty()) return null
                val base = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, reminder.hour)
                    set(Calendar.MINUTE, reminder.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                for (offset in 0..7) {
                    val candidate = (base.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, offset)
                    }
                    if (candidate.get(Calendar.DAY_OF_WEEK) in validDays &&
                        candidate.timeInMillis > nowMillis
                    ) {
                        return candidate.timeInMillis
                    }
                }
                null
            }
        }
    }

    /**
     * Updates reminder state after a notification was actually delivered.
     * ONCE reminders are marked completed and disabled so they are never rescheduled.
     */
    fun afterDelivery(reminder: SmartReminder, deliveredAtMillis: Long): SmartReminder =
        if (reminder.repeat == ReminderRepeat.ONCE) {
            reminder.copy(
                enabled = false,
                completed = true,
                lastDeliveredAtMillis = deliveredAtMillis
            )
        } else {
            reminder.copy(lastDeliveredAtMillis = deliveredAtMillis)
        }

    fun formatTimeFa(hour: Int, minute: Int): String {
        val h = hour.coerceIn(0, 23).toString().padStart(2, '0')
        val m = minute.coerceIn(0, 59).toString().padStart(2, '0')
        return PersianDate.faTime("$h:$m")
    }

    fun formatWeekdaysFa(weekdays: Set<Int>): String {
        val sorted = weekdays.filter { it in 1..7 }
            .distinct()
            .sortedBy { weekdayOrderMap[it] ?: 99 }
        if (sorted.isEmpty()) return "بدون روز انتخابی"
        if (sorted.size == 7) return "هر روز هفته"
        val map = persianWeekdays.toMap()
        return sorted.joinToString("، ") { map[it].orEmpty() }
    }

    fun dateTimeMillis(jdn: Int, hour: Int, minute: Int, timeZone: TimeZone): Long {
        val g = PersianDate.jdnToGregorian(jdn)
        return Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, g.y)
            set(Calendar.MONTH, g.m - 1)
            set(Calendar.DAY_OF_MONTH, g.d)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun nextDailyOccurrence(
        nowMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
