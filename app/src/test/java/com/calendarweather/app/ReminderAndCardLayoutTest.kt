package com.calendarweather.app

import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.cards.CardLayoutSpec
import com.calendarweather.app.cards.OccasionCardLayout
import com.calendarweather.app.data.BackupCodec
import com.calendarweather.app.data.LifestyleBackupData
import com.calendarweather.app.lifestyle.ReminderRepeat
import com.calendarweather.app.lifestyle.ReminderScheduler
import com.calendarweather.app.lifestyle.SmartReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderAndCardLayoutTest {

    private val tehranTz: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int, tz: TimeZone = tehranTz): Long =
        Calendar.getInstance(tz).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun onceReminderSchedulesOnceAndNeverReschedulesAfterDelivery() {
        val now = epoch(2026, 12, 25, 10, 0) // Friday
        val targetJdn = PersianDate.gregorianToJdn(2026, 12, 26)
        val reminder = SmartReminder(
            id = "o1",
            title = "قرار مهم",
            hour = 14,
            minute = 30,
            repeat = ReminderRepeat.ONCE,
            enabled = true,
            scheduledDateJdn = targetJdn
        )

        val expected = epoch(2026, 12, 26, 14, 30)
        assertEquals(expected, ReminderScheduler.nextTriggerMillis(reminder, now, tehranTz))

        val delivered = ReminderScheduler.afterDelivery(reminder, expected)
        assertFalse(delivered.enabled)
        assertTrue(delivered.completed)
        assertEquals(expected, delivered.lastDeliveredAtMillis)
        assertNull(ReminderScheduler.nextTriggerMillis(delivered, expected + 1000, tehranTz))

        // Past explicit date must fail validation
        val pastReminder = reminder.copy(scheduledDateJdn = PersianDate.gregorianToJdn(2026, 12, 24))
        assertNotNull(ReminderScheduler.validate(pastReminder, now, tehranTz))
        assertNull(ReminderScheduler.nextTriggerMillis(pastReminder, now, tehranTz))
    }

    @Test
    fun dailyReminderHandlesSameDayNextDayAndMidnightBoundary() {
        val morning = epoch(2026, 12, 25, 7, 0)
        val reminder = SmartReminder("d1", "صبحگاهی", 8, 15, ReminderRepeat.DAILY)
        assertEquals(epoch(2026, 12, 25, 8, 15), ReminderScheduler.nextTriggerMillis(reminder, morning, tehranTz))

        // Equal or past time moves to next day
        val exact = epoch(2026, 12, 25, 8, 15)
        assertEquals(epoch(2026, 12, 26, 8, 15), ReminderScheduler.nextTriggerMillis(reminder, exact, tehranTz))

        // Midnight boundary: 23:55 -> 00:10 next day
        val lateNight = epoch(2026, 12, 25, 23, 55)
        val midnightReminder = SmartReminder("d2", "شبانه", 0, 10, ReminderRepeat.DAILY)
        assertEquals(epoch(2026, 12, 26, 0, 10), ReminderScheduler.nextTriggerMillis(midnightReminder, lateNight, tehranTz))

        val delivered = ReminderScheduler.afterDelivery(reminder, exact)
        assertTrue(delivered.enabled)
        assertFalse(delivered.completed)
        assertEquals(exact, delivered.lastDeliveredAtMillis)
    }

    @Test
    fun weeklyReminderHandlesMultipleWeekdaysAndWeekBoundaries() {
        // 2026-12-25 is Friday (Calendar.FRIDAY = 6)
        val fridayNoon = epoch(2026, 12, 25, 12, 0)
        val multi = SmartReminder(
            id = "w1",
            title = "کلاس هفتگی",
            hour = 9,
            minute = 0,
            repeat = ReminderRepeat.WEEKLY,
            selectedWeekdays = setOf(Calendar.SATURDAY, Calendar.MONDAY, Calendar.WEDNESDAY)
        )
        // Next occurrence after Friday 12:00 is Saturday 2026-12-26 09:00
        assertEquals(epoch(2026, 12, 26, 9, 0), ReminderScheduler.nextTriggerMillis(multi, fridayNoon, tehranTz))

        // Same-day Friday later than now picks Friday; earlier wraps to next week Friday
        val fridayOnly = multi.copy(selectedWeekdays = setOf(Calendar.FRIDAY), hour = 15, minute = 0)
        assertEquals(epoch(2026, 12, 25, 15, 0), ReminderScheduler.nextTriggerMillis(fridayOnly, fridayNoon, tehranTz))

        val fridayEvening = epoch(2026, 12, 25, 18, 0)
        assertEquals(epoch(2027, 1, 1, 15, 0), ReminderScheduler.nextTriggerMillis(fridayOnly, fridayEvening, tehranTz))

        // Time zone difference verified explicitly
        val utcNow = epoch(2026, 12, 25, 12, 0, TimeZone.getTimeZone("UTC"))
        val utcNext = ReminderScheduler.nextTriggerMillis(fridayOnly, utcNow, TimeZone.getTimeZone("UTC"))
        assertEquals(epoch(2026, 12, 25, 15, 0, TimeZone.getTimeZone("UTC")), utcNext)
    }

    @Test
    fun invalidReminderConfigurationsAreRejected() {
        val now = epoch(2026, 12, 25, 12, 0)
        assertNotNull(ReminderScheduler.validate(SmartReminder("i1", "  ", 8, 0), now, tehranTz))
        assertNotNull(ReminderScheduler.validate(SmartReminder("i2", "بد", 24, 0), now, tehranTz))
        assertNotNull(ReminderScheduler.validate(SmartReminder("i3", "بد", 8, 60), now, tehranTz))
        assertNotNull(
            ReminderScheduler.validate(
                SmartReminder("i4", "هفتگی بدون روز", 8, 0, ReminderRepeat.WEEKLY, selectedWeekdays = emptySet()),
                now,
                tehranTz
            )
        )
        assertNull(
            ReminderScheduler.nextTriggerMillis(
                SmartReminder("i5", "غیرفعال", 8, 0, enabled = false),
                now,
                tehranTz
            )
        )
    }

    @Test
    fun reminderFormattingAndBackupPreserveExtendedFields() {
        assertEquals("۰۸:۰۵", ReminderScheduler.formatTimeFa(8, 5))
        assertEquals(
            "شنبه، دوشنبه، جمعه",
            ReminderScheduler.formatWeekdaysFa(setOf(Calendar.FRIDAY, Calendar.MONDAY, Calendar.SATURDAY))
        )

        val original = SmartReminder(
            id = "w-backup",
            title = "ورزش",
            hour = 7,
            minute = 30,
            repeat = ReminderRepeat.WEEKLY,
            enabled = true,
            selectedWeekdays = setOf(Calendar.SUNDAY, Calendar.TUESDAY, Calendar.THURSDAY),
            scheduledDateJdn = null,
            completed = false,
            lastDeliveredAtMillis = 123456789L
        )
        val json = BackupCodec.encode(emptyList(), LifestyleBackupData(smartReminders = listOf(original)))
        val decoded = BackupCodec.decode(json)
        val restored = decoded.lifestyle!!.smartReminders.single()
        assertEquals(original, restored)
    }

    @Test
    fun occasionCardLayoutNormalizesRtlAndPreventsClipping() {
        val mixed = OccasionCardLayout.normalizeRtlParagraph("عید نوروز 1405 - Happy Nowruz مبارک")
        assertTrue(mixed.startsWith(OccasionCardLayout.RLM))
        assertEquals(mixed, OccasionCardLayout.normalizeRtlParagraph(mixed))

        val spec = CardLayoutSpec(widthPx = 1080, heightPx = 740)
        val normal = OccasionCardLayout.computeBlockPositions(
            spec = spec,
            dateHeightPx = 44,
            titleHeightPx = 88,
            bodyHeightPx = 120,
            senderHeightPx = 40
        )
        assertTrue(normal.fitsInsideBounds)
        assertTrue(normal.dateTopPx >= spec.verticalPaddingPx)
        assertTrue(normal.titleTopPx > normal.dateTopPx)
        assertTrue(normal.bodyTopPx > normal.titleTopPx)
        assertNotNull(normal.senderTopPx)

        val tall = OccasionCardLayout.computeBlockPositions(
            spec = spec,
            dateHeightPx = 60,
            titleHeightPx = 180,
            bodyHeightPx = 460,
            senderHeightPx = 0
        )
        assertFalse(tall.fitsInsideBounds)
        assertEquals(spec.verticalPaddingPx.toFloat(), tall.dateTopPx, 0.01f)
        assertNull(tall.senderTopPx)

        assertTrue(OccasionCardLayout.adaptiveBodyTextSizePx(160) < OccasionCardLayout.adaptiveBodyTextSizePx(40))
        assertTrue(OccasionCardLayout.adaptiveTitleTextSizePx(50) < OccasionCardLayout.adaptiveTitleTextSizePx(12))
    }
}
