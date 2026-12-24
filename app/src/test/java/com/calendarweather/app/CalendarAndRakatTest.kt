package com.calendarweather.app

import com.calendarweather.app.calendar.EventsRepo
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.calendar.Ymd
import com.calendarweather.app.rakat.PrayerType
import com.calendarweather.app.rakat.RakatSession
import com.calendarweather.app.rakat.RakatSessionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class CalendarAndRakatTest {

    // ---------------- PART A: MAGHRIB & RAKAT SEQUENCE TESTS ----------------

    @Test
    fun maghribAcceptanceSequence() {
        assertEquals(3, PrayerType.MAGHRIB.totalRakats)
        assertEquals(6, PrayerType.MAGHRIB.totalSteps)

        // Expected active steps: (tap, rakat, sajdah)
        val expectedActive = listOf(
            Triple(1, 1, 1),
            Triple(2, 1, 2),
            Triple(3, 2, 1),
            Triple(4, 2, 2),
            Triple(5, 3, 1)
        )

        expectedActive.forEach { (step, expectedRakat, expectedSajdah) ->
            val session = RakatSession(
                prayerType = PrayerType.MAGHRIB,
                completedSteps = step,
                status = RakatSessionStatus.COUNTING
            )
            assertEquals("Rakat mismatch at step $step", expectedRakat, session.currentRakat)
            assertEquals("Sajdah mismatch at step $step", expectedSajdah, session.currentSajdah)
            assertEquals("Up arrows mismatch at step $step", expectedRakat, session.upArrowCount)
            assertEquals("Down arrows mismatch at step $step", expectedSajdah, session.downArrowCount)
            assertFalse("Should not be completed at step $step", session.isCompleted)
        }

        // Step 6: Final Sajdah completed (Rakat 3, Sajdah 2; "تقبل الله" not shown yet)
        val completed = RakatSession(
            prayerType = PrayerType.MAGHRIB,
            completedSteps = 6,
            status = RakatSessionStatus.COMPLETED
        )
        assertTrue(completed.isCompleted)
        assertFalse(completed.showCompletionPhrase)
        assertEquals(3, completed.currentRakat)
        assertEquals(2, completed.currentSajdah)
        assertEquals(3, completed.upArrowCount)
        assertEquals(2, completed.downArrowCount)
        assertEquals(0, completed.remainingSteps)
        assertEquals(1f, completed.progressFraction, 0.0001f)

        // After the separate acknowledgment tap, "تقبل الله" is shown with 0 arrows
        val acknowledged = completed.copy(completionPhraseShown = true)
        assertTrue(acknowledged.showCompletionPhrase)
        assertEquals(0, acknowledged.upArrowCount)
        assertEquals(0, acknowledged.downArrowCount)
        assertEquals("تقبل الله", acknowledged.sajdahLabelFa)
    }

    @Test
    fun existingFourPrayersUseTwoSajdahsPerRakat() {
        assertEquals(2, PrayerType.FAJR.totalRakats)
        assertEquals(4, PrayerType.FAJR.totalSteps)
        assertEquals(4, PrayerType.DHUHR.totalRakats)
        assertEquals(8, PrayerType.DHUHR.totalSteps)
        assertEquals(4, PrayerType.ASR.totalRakats)
        assertEquals(8, PrayerType.ASR.totalSteps)
        assertEquals(4, PrayerType.ISHA.totalRakats)
        assertEquals(8, PrayerType.ISHA.totalSteps)
    }

    @Test
    fun maghribResetReturnsToInitialIdleState() {
        val reset = RakatSession(prayerType = PrayerType.MAGHRIB)
        assertTrue(reset.isIdle)
        assertTrue(reset.showInitialDisplay)
        assertEquals(0, reset.currentRakat)
        assertEquals(0, reset.currentSajdah)
        assertEquals(0, reset.upArrowCount)
        assertEquals(0, reset.downArrowCount)
        assertEquals(RakatSessionStatus.READY, reset.status)
        assertEquals(6, reset.remainingSteps)
        assertEquals("آماده شروع", reset.sajdahLabelFa)
    }

    // ---------------- PART B: RELIGIOUS EVENTS & DATE CONVERSION TESTS ----------------

    @Test
    fun ladyZaynabDemiseFoundOnOfficialDate() {
        // 4 Dey 1405 = 25 Dec 2026 = 15 Rajab 1448 (official Iranian calendar)
        val jdn = PersianDate.gregorianToJdn(2026, 12, 25)
        val jalali = PersianDate.jdnToJalali(jdn)
        val hijri = PersianDate.jdnToHijri(jdn)

        assertEquals(Ymd(1405, 10, 4), jalali)
        assertEquals(Ymd(1448, 7, 15), hijri)

        val events = EventsRepo.eventsFor(jalali, hijri)
        assertTrue(
            "Expected Lady Zaynab demise on 15 Rajab 1448, got: $events",
            events.any { it.title.contains("حضرت زینب") && it.title.contains("وفات") }
        )
    }

    @Test
    fun multipleEventsOnSameDayAreAllReturned() {
        // 1 Farvardin 1405 = 1 Shawwal 1447 (Norouz + Eid Fitr)
        val jdn1 = PersianDate.jalaliToJdn(1405, 1, 1)
        val events1 = EventsRepo.eventsFor(PersianDate.jdnToJalali(jdn1), PersianDate.jdnToHijri(jdn1))
        assertTrue(events1.any { it.title.contains("نوروز") })
        assertTrue(events1.any { it.title.contains("فطر") })
        assertTrue(events1.size >= 2)

        // 14 Khordad 1405 = 18 Dhu al-Hijjah 1447 (Imam Khomeini demise + Eid Ghadir)
        val jdn2 = PersianDate.jalaliToJdn(1405, 3, 14)
        val events2 = EventsRepo.eventsFor(PersianDate.jdnToJalali(jdn2), PersianDate.jdnToHijri(jdn2))
        assertTrue(events2.any { it.title.contains("امام خمینی") })
        assertTrue(events2.any { it.title.contains("غدیر") })
        assertTrue(events2.size >= 2)
    }

    @Test
    fun majorReligiousOccasionsPresentAcrossYear1405() {
        val checks = listOf(
            Ymd(1405, 1, 25) to "امام جعفر صادق",
            Ymd(1405, 2, 9) to "امام رضا",
            Ymd(1405, 2, 27) to "امام محمد تقی",
            Ymd(1405, 3, 5) to "عرفه",
            Ymd(1405, 3, 6) to "قربان",
            Ymd(1405, 3, 26) to "محرم",
            Ymd(1405, 4, 3) to "تاسوعا",
            Ymd(1405, 4, 4) to "عاشورا",
            Ymd(1405, 5, 13) to "اربعین",
            Ymd(1405, 5, 21) to "پیامبر اکرم",
            Ymd(1405, 5, 22) to "امام رضا",
            Ymd(1405, 6, 8) to "ولادت پیامبر اکرم",
            Ymd(1405, 8, 22) to "فاطمه زهرا",
            Ymd(1405, 9, 9) to "فاطمه زهرا",
            Ymd(1405, 10, 2) to "امام علی",
            Ymd(1405, 10, 16) to "مبعث",
            Ymd(1405, 11, 4) to "نیمه شعبان",
            Ymd(1405, 11, 19) to "رمضان",
            Ymd(1405, 12, 9) to "شب قدر",
            Ymd(1405, 12, 19) to "فطر"
        )
        checks.forEach { (jalali, keyword) ->
            val jdn = PersianDate.jalaliToJdn(jalali.y, jalali.m, jalali.d)
            val hijri = PersianDate.jdnToHijri(jdn)
            val events = EventsRepo.eventsFor(jalali, hijri)
            assertTrue(
                "Missing '$keyword' on $jalali (Hijri $hijri), got $events",
                events.any { it.title.contains(keyword) }
            )
        }
        // Verify Dahw al-Ard and Mubahila exist directly in dataset
        assertTrue(EventsRepo.eventsFor(Ymd(1405, 2, 23), Ymd(1447, 11, 25)).any { it.title.contains("دحوالارض") })
        assertTrue(EventsRepo.eventsFor(Ymd(1405, 3, 20), Ymd(1447, 12, 24)).any { it.title.contains("مباهله") })
        assertTrue(EventsRepo.totalEventCount() >= 80)
    }

    @Test
    fun dateConversionRoundTripsAndLeapYears() {
        // 1403 SH was a leap year (366 days); 1404 & 1405 are normal (365 days)
        assertEquals(30, PersianDate.jalaliMonthLength(1403, 12))
        assertEquals(29, PersianDate.jalaliMonthLength(1404, 12))
        assertEquals(29, PersianDate.jalaliMonthLength(1405, 12))

        // Verify calibrated 1447-1448 Hijri round-trip for every single day in range
        val start = PersianDate.hijriToJdn(1447, 1, 1)
        val end = PersianDate.hijriToJdn(1448, 10, 29)
        for (jdn in start..end) {
            val h = PersianDate.jdnToHijri(jdn)
            assertEquals("Hijri round-trip failed for jdn=$jdn ($h)", jdn, PersianDate.hijriToJdn(h.y, h.m, h.d))
            val j = PersianDate.jdnToJalali(jdn)
            assertEquals("Jalali round-trip failed for jdn=$jdn ($j)", jdn, PersianDate.jalaliToJdn(j.y, j.m, j.d))
            val g = PersianDate.jdnToGregorian(jdn)
            assertEquals("Gregorian round-trip failed for jdn=$jdn ($g)", jdn, PersianDate.gregorianToJdn(g.y, g.m, g.d))
        }
    }

    @Test
    fun emptyDayReturnsNoEvents() {
        // 6 Ordibehesht 1405 = 8 Dhu al-Qadah 1447 (no official/historical occasion)
        val jalali = Ymd(1405, 2, 6)
        val jdn = PersianDate.jalaliToJdn(jalali.y, jalali.m, jalali.d)
        val hijri = PersianDate.jdnToHijri(jdn)
        val events = EventsRepo.eventsFor(jalali, hijri)
        assertTrue("Expected empty events on $jalali ($hijri), got $events", events.isEmpty())
    }

    @Test
    fun todayJdnRespectsConfiguredTimeZone() {
        val tehran = TimeZone.getTimeZone("Asia/Tehran")
        val utc = TimeZone.getTimeZone("UTC")
        val diff = kotlin.math.abs(PersianDate.todayJdn(tehran) - PersianDate.todayJdn(utc))
        // Differences between timezones can only ever be 0 or 1 calendar day
        assertTrue("Unexpected timezone day difference: $diff", diff in 0..1)
    }
}
