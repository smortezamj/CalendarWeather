package com.calendarweather.app

import com.calendarweather.app.data.BackupCodec
import com.calendarweather.app.data.LifestyleBackupData
import com.calendarweather.app.data.PersonalEvent
import com.calendarweather.app.lifestyle.FamilyEventDraft
import com.calendarweather.app.lifestyle.HabitItem
import com.calendarweather.app.lifestyle.PlannerTask
import com.calendarweather.app.lifestyle.ReminderRepeat
import com.calendarweather.app.lifestyle.SmartReminder
import com.calendarweather.app.lifestyle.WorshipDayRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun v3BackupRoundTripPreservesEventsAndAllLifestyleData() {
        val events = listOf(
            PersonalEvent(id = "e1", title = "تولد دوست", month = 1, day = 15, remind = true)
        )
        val lifestyle = LifestyleBackupData(
            smartReminders = listOf(
                SmartReminder("r1", "یادآور مطالعه", 8, 30, ReminderRepeat.DAILY, true)
            ),
            worshipRecords = listOf(
                WorshipDayRecord(2461000, setOf("FAJR", "MAGHRIB"))
            ),
            habits = listOf(
                HabitItem("h1", "پیاده‌روی", setOf(2460999, 2461000))
            ),
            plannerTasks = listOf(
                PlannerTask("t1", "ارسال گزارش", 2461001, recurringDaily = false, done = true)
            ),
            familyDrafts = listOf(
                FamilyEventDraft("f1", "مهمانی خانوادگی", "مریم", "۱۵ دی ۱۴۰۵")
            )
        )

        val json = BackupCodec.encode(events, lifestyle, appVersion = "3.0")
        val decoded = BackupCodec.decode(json)

        assertEquals(BackupCodec.CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals("3.0", decoded.appVersion)
        assertEquals(1, decoded.personalEvents.size)
        assertNotNull(decoded.lifestyle)

        val merged = BackupCodec.merge(emptyList(), LifestyleBackupData(), decoded)
        assertFalse(merged.isLegacyFormat)
        assertEquals(1, merged.addedEventsCount)
        assertEquals(5, merged.addedLifestyleCount)
        assertEquals(events, merged.personalEvents)
        assertEquals(lifestyle.smartReminders, merged.lifestyle.smartReminders)
        assertEquals(lifestyle.worshipRecords, merged.lifestyle.worshipRecords)
        assertEquals(lifestyle.habits, merged.lifestyle.habits)
        assertEquals(lifestyle.plannerTasks, merged.lifestyle.plannerTasks)
        assertEquals(lifestyle.familyDrafts, merged.lifestyle.familyDrafts)
    }

    @Test
    fun legacyV24ArrayBackupIsCompatibleAndPreservesExistingLifestyleData() {
        val legacyJson = """
            [
              {"id":"old-1","title":"سالگرد","month":6,"day":12,"remind":true},
              {"id":"bad-1","title":"نامعتبر","month":13,"day":1,"remind":true}
            ]
        """.trimIndent()

        val existingEvents = listOf(PersonalEvent("e0", "موجود", 2, 10, false))
        val existingLifestyle = LifestyleBackupData(
            smartReminders = listOf(SmartReminder("r0", "ثابت", 7, 0)),
            habits = listOf(HabitItem("h0", "ورزش", setOf(2461000)))
        )

        val decoded = BackupCodec.decode(legacyJson)
        assertEquals(1, decoded.schemaVersion)
        assertNull(decoded.lifestyle)
        assertEquals(1, decoded.personalEvents.size)
        assertEquals("old-1", decoded.personalEvents.first().id)

        val merged = BackupCodec.merge(existingEvents, existingLifestyle, decoded)
        assertTrue(merged.isLegacyFormat)
        assertEquals(1, merged.addedEventsCount)
        assertEquals(0, merged.addedLifestyleCount)
        assertEquals(2, merged.personalEvents.size)
        assertEquals(existingLifestyle, merged.lifestyle)
    }

    @Test
    fun mergeDeduplicatesAndUnionsWorshipSlotsAndHabitDays() {
        val existingEvents = listOf(PersonalEvent("e1", "تولد", 1, 5, true))
        val existingLifestyle = LifestyleBackupData(
            smartReminders = listOf(SmartReminder("r1", "صبح", 6, 0)),
            worshipRecords = listOf(WorshipDayRecord(2461000, setOf("FAJR", "DHUHR"))),
            habits = listOf(HabitItem("h1", "مطالعه", setOf(2460998))),
            plannerTasks = listOf(PlannerTask("t1", "کار", 2461000, done = false))
        )
        val incomingJson = BackupCodec.encode(
            personalEvents = listOf(PersonalEvent("e1", "تولد", 1, 5, true)),
            lifestyle = LifestyleBackupData(
                smartReminders = listOf(SmartReminder("r1", "صبح", 6, 0)),
                worshipRecords = listOf(WorshipDayRecord(2461000, setOf("DHUHR", "ISHA"))),
                habits = listOf(HabitItem("h1", "مطالعه", setOf(2460998, 2460999))),
                plannerTasks = listOf(PlannerTask("t1", "کار", 2461000, done = false))
            )
        )

        val merged = BackupCodec.merge(existingEvents, existingLifestyle, BackupCodec.decode(incomingJson))
        assertEquals(0, merged.addedEventsCount)
        assertEquals(2, merged.addedLifestyleCount) // 1 worship merge + 1 habit merge
        assertEquals(1, merged.personalEvents.size)
        assertEquals(1, merged.lifestyle.smartReminders.size)
        assertEquals(
            setOf("FAJR", "DHUHR", "ISHA"),
            merged.lifestyle.worshipRecords.first { it.jdn == 2461000 }.completedSlots
        )
        assertEquals(
            setOf(2460998, 2460999),
            merged.lifestyle.habits.first { it.id == "h1" }.completedJdns
        )
    }

    @Test
    fun decoderFiltersInvalidRecordsGracefully() {
        val noisyJson = """
            {
              "schemaVersion": 2,
              "appVersion": "3.0",
              "personalEvents": [
                {"id": "ok", "title": "معتبر", "month": 3, "day": 14, "remind": false},
                {"id": "blank", "title": "   ", "month": 3, "day": 14},
                {"id": "badDate", "title": "غلط", "month": 0, "day": 99}
              ],
              "lifestyle": {
                "smartReminders": [
                  {"id": "r-ok", "title": "درست", "hour": 9, "minute": 15, "repeat": "UNKNOWN_MODE", "enabled": true},
                  {"id": "r-bad", "title": "خطا", "hour": 24, "minute": 0}
                ],
                "worshipRecords": [
                  {"jdn": 2461000, "completedSlots": ["FAJR", "INVALID_SLOT"]},
                  {"jdn": -5, "completedSlots": ["FAJR"]}
                ],
                "habits": [null, {"id": "h-ok", "title": "کتاب", "completedJdns": [2461000, -1]}]
              }
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(noisyJson)
        assertEquals(1, decoded.personalEvents.size)
        val life = decoded.lifestyle!!
        assertEquals(1, life.smartReminders.size)
        assertEquals(ReminderRepeat.DAILY, life.smartReminders.first().repeat)
        assertEquals(1, life.worshipRecords.size)
        assertEquals(setOf("FAJR"), life.worshipRecords.first().completedSlots)
        assertEquals(1, life.habits.size)
        assertEquals(setOf(2461000), life.habits.first().completedJdns)
    }

    @Test(expected = IllegalArgumentException::class)
    fun decoderRejectsOversizedBackup() {
        BackupCodec.decode(" ".repeat(BackupCodec.MAX_BACKUP_CHARS + 1))
    }

    @Test(expected = Exception::class)
    fun decoderRejectsMalformedJson() {
        BackupCodec.decode("{invalid json")
    }
}
