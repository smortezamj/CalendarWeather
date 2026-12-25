package com.calendarweather.app

import com.calendarweather.app.agriculture.CropType
import com.calendarweather.app.agriculture.IrrigationCalculator
import com.calendarweather.app.agriculture.IrrigationCodec
import com.calendarweather.app.agriculture.IrrigationHistoryEntry
import com.calendarweather.app.agriculture.IrrigationReminderTimeCalculator
import com.calendarweather.app.agriculture.IrrigationSchedule
import com.calendarweather.app.agriculture.IrrigationStateController
import com.calendarweather.app.agriculture.IrrigationStatus
import com.calendarweather.app.agriculture.SoilType
import com.calendarweather.app.calendar.PersianDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class IrrigationManagementTest {

    private val baseJdn = PersianDate.gregorianToJdn(2026, 6, 15)

    @Test
    fun createEditDeleteSchedule_updatesStateAndCallbacks() {
        val persisted = mutableListOf<List<IrrigationSchedule>>()
        val scheduled = mutableListOf<String>()
        val cancelled = mutableListOf<String>()

        val controller = IrrigationStateController(
            isDemoMode = false,
            onPersistSchedules = { persisted += it },
            onScheduleReminder = { scheduled += it.id },
            onCancelReminder = { cancelled += it }
        )

        val created = IrrigationSchedule(
            id = "field_1",
            fieldName = "  باغ پسته  ",
            cropType = CropType.ORCHARD,
            soilType = SoilType.LOAM,
            lastIrrigationJdn = baseJdn,
            intervalDays = 7,
            durationMinutes = 60,
            reminderEnabled = true,
            reminderHour = 6,
            reminderMinute = 30
        )

        assertTrue(controller.addOrUpdate(created))
        assertEquals(1, controller.schedules.value.size)
        assertEquals("باغ پسته", controller.schedules.value.first().fieldName)
        assertEquals(listOf("field_1"), scheduled)

        // Edit schedule and disable reminder
        val edited = controller.schedules.value.first().copy(
            fieldName = "باغ پسته شمالی",
            intervalDays = 10,
            reminderEnabled = false
        )
        assertTrue(controller.addOrUpdate(edited))
        assertEquals(1, controller.schedules.value.size)
        assertEquals("باغ پسته شمالی", controller.schedules.value.first().fieldName)
        assertEquals(10, controller.schedules.value.first().intervalDays)
        assertEquals(listOf("field_1"), cancelled)

        // Delete schedule
        assertTrue(controller.delete("field_1"))
        assertTrue(controller.schedules.value.isEmpty())
        assertEquals(3, persisted.size)
        assertFalse(controller.delete("non_existent"))
    }

    @Test
    fun invalidSchedule_isRejected() {
        val controller = IrrigationStateController()
        val blankName = IrrigationSchedule(
            fieldName = "   ",
            lastIrrigationJdn = baseJdn,
            intervalDays = 5,
            durationMinutes = 30
        )
        assertFalse(controller.addOrUpdate(blankName))
        assertTrue(controller.schedules.value.isEmpty())
    }

    @Test
    fun calculator_computesNextDateOverdueTodayAndUpcoming() {
        val overdue = IrrigationSchedule(
            id = "s1",
            fieldName = "صیفی‌جات",
            cropType = CropType.VEGETABLES,
            soilType = SoilType.SANDY,
            lastIrrigationJdn = baseJdn - 5,
            intervalDays = 3,
            durationMinutes = 40
        )
        val dueToday = IrrigationSchedule(
            id = "s2",
            fieldName = "باغ انار",
            cropType = CropType.ORCHARD,
            soilType = SoilType.LOAM,
            lastIrrigationJdn = baseJdn - 7,
            intervalDays = 7,
            durationMinutes = 80
        )
        val upcoming = IrrigationSchedule(
            id = "s3",
            fieldName = "گندم",
            cropType = CropType.GRAINS,
            soilType = SoilType.CLAY,
            lastIrrigationJdn = baseJdn - 2,
            intervalDays = 10,
            durationMinutes = 120
        )

        val list = listOf(upcoming, dueToday, overdue)
        val summarized = IrrigationCalculator.summarizeAll(list, baseJdn)

        assertEquals(listOf("s1", "s2", "s3"), summarized.map { it.schedule.id })
        assertEquals(IrrigationStatus.OVERDUE, summarized[0].status)
        assertEquals(-2, summarized[0].remainingDays)
        assertEquals(baseJdn - 2, summarized[0].nextIrrigationJdn)

        assertEquals(IrrigationStatus.DUE_TODAY, summarized[1].status)
        assertEquals(0, summarized[1].remainingDays)
        assertEquals(baseJdn, summarized[1].nextIrrigationJdn)

        assertEquals(IrrigationStatus.UPCOMING, summarized[2].status)
        assertEquals(8, summarized[2].remainingDays)
        assertEquals(baseJdn + 8, summarized[2].nextIrrigationJdn)

        assertEquals(1, IrrigationCalculator.overdueTasks(list, baseJdn).size)
        assertEquals(1, IrrigationCalculator.todayTasks(list, baseJdn).size)
        assertEquals(1, IrrigationCalculator.upcomingTasks(list, baseJdn).size)
    }

    @Test
    fun markCompleted_updatesNextDateAndRecordsHistory() {
        val persistedHistory = mutableListOf<List<IrrigationHistoryEntry>>()
        val initial = IrrigationSchedule(
            id = "irr_done",
            fieldName = "زعفران غربی",
            cropType = CropType.SAFFRON,
            soilType = SoilType.SILTY,
            lastIrrigationJdn = baseJdn - 15,
            intervalDays = 14,
            durationMinutes = 90
        )
        val controller = IrrigationStateController(
            initialSchedules = listOf(initial),
            onPersistHistory = { persistedHistory += it }
        )

        val result = controller.markCompleted(
            scheduleId = "irr_done",
            completedJdn = baseJdn,
            durationMinutes = 75,
            notes = "رطوبت خاک بررسی شد",
            recordedAtMillis = 123456L
        )

        assertNotNull(result)
        val updated = controller.schedules.value.first()
        assertEquals(baseJdn, updated.lastIrrigationJdn)
        assertEquals(baseJdn + 14, IrrigationCalculator.nextIrrigationJdn(updated))
        assertEquals(1, controller.history.value.size)
        val hist = controller.history.value.first()
        assertEquals(75, hist.durationMinutes)
        assertEquals("رطوبت خاک بررسی شد", hist.notes)
        assertEquals(baseJdn, hist.irrigatedJdn)
        assertEquals(1, persistedHistory.size)
    }

    @Test
    fun codec_roundTripsSchedulesAndHistory_andIgnoresCorruptJson() {
        val schedules = IrrigationCodec.sampleSchedules(baseJdn)
        val history = IrrigationCodec.sampleHistory(baseJdn)

        val decodedSchedules = IrrigationCodec.decodeSchedules(IrrigationCodec.encodeSchedules(schedules))
        val decodedHistory = IrrigationCodec.decodeHistory(IrrigationCodec.encodeHistory(history))

        assertEquals(schedules.size, decodedSchedules.size)
        assertEquals(schedules.first().fieldName, decodedSchedules.first().fieldName)
        assertEquals(history.size, decodedHistory.size)
        assertEquals(history.first().durationMinutes, decodedHistory.first().durationMinutes)

        assertTrue(IrrigationCodec.decodeSchedules("{broken json").isEmpty())
        assertTrue(IrrigationCodec.decodeHistory("not an array").isEmpty())
    }

    @Test
    fun demoMode_neverPersistsOrSchedulesReminders() {
        var persistedCount = 0
        var reminderCount = 0

        val demoController = IrrigationStateController(
            initialSchedules = IrrigationCodec.sampleSchedules(baseJdn),
            initialHistory = IrrigationCodec.sampleHistory(baseJdn),
            isDemoMode = true,
            onPersistSchedules = { persistedCount++ },
            onPersistHistory = { persistedCount++ },
            onScheduleReminder = { reminderCount++ },
            onCancelReminder = { reminderCount++ }
        )

        assertTrue(
            demoController.addOrUpdate(
                IrrigationSchedule(
                    id = "demo_new",
                    fieldName = "زمین آزمایشی",
                    lastIrrigationJdn = baseJdn,
                    intervalDays = 4,
                    durationMinutes = 30,
                    reminderEnabled = true
                )
            )
        )
        assertNotNull(demoController.markCompleted("demo_new", baseJdn))
        assertTrue(demoController.delete("demo_new"))

        assertEquals(0, persistedCount)
        assertEquals(0, reminderCount)
    }

    @Test
    fun reminderTimeCalculator_computesFutureTriggerAndSkipsDisabled() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 15, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayJdn = PersianDate.gregorianToJdn(2026, 6, 15)

        val disabled = IrrigationSchedule(
            id = "d",
            fieldName = "تست",
            lastIrrigationJdn = todayJdn - 2,
            intervalDays = 4,
            durationMinutes = 30,
            reminderEnabled = false
        )
        assertNull(IrrigationReminderTimeCalculator.nextReminderTriggerMillis(disabled, nowCal.timeInMillis, tz))

        val enabled = disabled.copy(reminderEnabled = true, reminderHour = 7, reminderMinute = 30)
        val trigger = IrrigationReminderTimeCalculator.nextReminderTriggerMillis(enabled, nowCal.timeInMillis, tz)
        assertNotNull(trigger)
        val triggerCal = Calendar.getInstance(tz).apply { timeInMillis = trigger!! }
        assertEquals(2026, triggerCal.get(Calendar.YEAR))
        assertEquals(Calendar.JUNE, triggerCal.get(Calendar.MONTH))
        assertEquals(17, triggerCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(7, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, triggerCal.get(Calendar.MINUTE))
    }
}
