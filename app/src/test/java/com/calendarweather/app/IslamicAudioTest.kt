package com.calendarweather.app

import com.calendarweather.app.audio.AudioCatalogParser
import com.calendarweather.app.audio.AudioCategory
import com.calendarweather.app.audio.AudioDownloadPolicy
import com.calendarweather.app.audio.AudioSampleCatalog
import com.calendarweather.app.audio.AudioScheduleCalculator
import com.calendarweather.app.audio.AudioTrack
import com.calendarweather.app.audio.AudioUrlValidator
import com.calendarweather.app.audio.DownloadStatus
import com.calendarweather.app.audio.IslamicAudioSettings
import com.calendarweather.app.audio.PerPrayerAudioSetting
import com.calendarweather.app.audio.PrayerAudioSlot
import com.calendarweather.app.audio.QuranLeadInterval
import com.calendarweather.app.audio.ScheduledAudioKind
import com.calendarweather.app.weather.Timings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class IslamicAudioTest {

    private val sampleTimings = Timings(
        Fajr = "04:10 (+0330)",
        Sunrise = "05:45 (+0330)",
        Dhuhr = "12:05 (+0330)",
        Asr = "15:40 (+0330)",
        Sunset = "18:25 (+0330)",
        Maghrib = "18:45 (+0330)",
        Isha = "20:00 (+0330)"
    )

    @Test
    fun perPrayerSettings_supportIndependentAdhanAndQuranIntervals() {
        var settings = IslamicAudioSettings(
            masterAdhanEnabled = true,
            defaultAdhanTrackId = "adhan_default"
        )
        settings = settings.updatePrayer(
            PerPrayerAudioSetting(
                slot = PrayerAudioSlot.FAJR,
                adhanEnabled = true,
                adhanTrackId = "adhan_fajr",
                quranBeforeEnabled = true,
                quranLeadMinutes = 30,
                quranTrackId = "quran_morning",
                quranMaxDurationMinutes = 15
            )
        )
        settings = settings.updatePrayer(
            PerPrayerAudioSetting(
                slot = PrayerAudioSlot.ASR,
                adhanEnabled = false,
                quranBeforeEnabled = false
            )
        )

        assertEquals("adhan_fajr", settings.resolvedAdhanTrackId(PrayerAudioSlot.FAJR))
        assertEquals("adhan_default", settings.resolvedAdhanTrackId(PrayerAudioSlot.DHUHR))
        assertFalse(settings.settingFor(PrayerAudioSlot.ASR).adhanEnabled)
        assertTrue(settings.settingFor(PrayerAudioSlot.FAJR).quranBeforeEnabled)
        assertEquals(30, settings.settingFor(PrayerAudioSlot.FAJR).quranLeadMinutes)
        assertEquals(15, settings.settingFor(PrayerAudioSlot.FAJR).quranMaxDurationMinutes)

        // Unsupported interval falls back to 10 min and clamps duration
        val invalid = PerPrayerAudioSetting(
            slot = PrayerAudioSlot.MAGHRIB,
            quranBeforeEnabled = true,
            quranLeadMinutes = 7,
            quranMaxDurationMinutes = 25
        ).normalized()
        assertEquals(10, invalid.quranLeadMinutes)
        assertEquals(10, invalid.quranMaxDurationMinutes)
    }

    @Test
    fun quranLeadIntervals_matchAllRequiredMinutesAndComputeExactOffsets() {
        assertEquals(listOf(5, 10, 15, 20, 30), QuranLeadInterval.allowedMinutes)
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 20, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (minutes in QuranLeadInterval.allowedMinutes) {
            val settings = IslamicAudioSettings(masterAdhanEnabled = true)
                .copy(
                    perPrayer = PrayerAudioSlot.entries.map { slot ->
                        PerPrayerAudioSetting(
                            slot = slot,
                            adhanEnabled = slot == PrayerAudioSlot.DHUHR,
                            quranBeforeEnabled = slot == PrayerAudioSlot.DHUHR,
                            quranLeadMinutes = minutes,
                            quranMaxDurationMinutes = minutes
                        )
                    }
                )
            val events = AudioScheduleCalculator.computeUpcomingEvents(sampleTimings, settings, nowCal.timeInMillis, tz)
            assertEquals(2, events.size)
            val quran = events.first { it.kind == ScheduledAudioKind.QURAN_BEFORE }
            val adhan = events.first { it.kind == ScheduledAudioKind.ADHAN }
            val diffMinutes = (adhan.triggerAtMillis - quran.triggerAtMillis) / 60_000L
            assertEquals(minutes.toLong(), diffMinutes)
        }
    }

    @Test
    fun duplicatePrevention_skipsAlreadyPlayedEventKeys() {
        val tz = TimeZone.getTimeZone("Asia/Tehran")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.JUNE, 20, 11, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val settings = IslamicAudioSettings(masterAdhanEnabled = true)
        val firstPass = AudioScheduleCalculator.computeUpcomingEvents(sampleTimings, settings, nowCal.timeInMillis, tz)
        val dhuhrEvent = firstPass.first { it.slot == PrayerAudioSlot.DHUHR && it.kind == ScheduledAudioKind.ADHAN }

        val updated = settings.copy(playedEventKeys = setOf(dhuhrEvent.eventKey))
        val secondPass = AudioScheduleCalculator.computeUpcomingEvents(sampleTimings, updated, nowCal.timeInMillis, tz)

        assertFalse(secondPass.any { it.eventKey == dhuhrEvent.eventKey })
        assertEquals(firstPass.size - 1, secondPass.size)
    }

    @Test
    fun catalogParser_acceptsValidHttpsAndRejectsInvalidOrGoogleDriveUrls() {
        assertFalse(AudioUrlValidator.isValidAudioUrl("http://cdn.religious-audio.org/adhan.mp3"))
        assertFalse(AudioUrlValidator.isValidAudioUrl("https://drive.google.com/file/d/12345/view"))
        assertFalse(AudioUrlValidator.isValidAudioUrl("https://docs.google.com/uc?id=12345"))
        assertFalse(AudioUrlValidator.isValidAudioUrl("https://cdn.religious-audio.org/index.html"))
        assertTrue(AudioUrlValidator.isValidAudioUrl("https://cdn.my-audio-host.org/adhan/fajr.mp3"))

        val json = """
            {
              "version": 2,
              "updatedAt": "2026-06-20",
              "sourceLabel": "منبع تست",
              "tracks": [
                {
                  "id": "valid_adhan",
                  "titleFa": "اذان معتبر",
                  "category": "ADHAN",
                  "reciter": "مؤذن تست",
                  "durationSeconds": 210,
                  "remoteUrl": "https://cdn.my-audio-host.org/adhan/test.mp3",
                  "fileSizeBytes": 2048000,
                  "licenseInfo": "CC0",
                  "isSampleMetadata": false
                },
                {
                  "id": "drive_adhan",
                  "titleFa": "لینک گوگل درایو نامجاز",
                  "category": "ADHAN",
                  "remoteUrl": "https://drive.google.com/file/d/abc/view",
                  "isSampleMetadata": false
                },
                {
                  "id": "broken_item",
                  "titleFa": "",
                  "category": "INVALID"
                }
              ]
            }
        """.trimIndent()

        val result = AudioCatalogParser.parse(json)
        assertEquals(2, result.catalog.tracks.size)
        assertEquals(1, result.skippedInvalidCount)
        assertEquals(1, result.rejectedUrlCount)
        assertTrue(result.catalog.tracks.first { it.id == "valid_adhan" }.hasValidRemoteAudio)
        assertFalse(result.catalog.tracks.first { it.id == "drive_adhan" }.hasValidRemoteAudio)
    }

    @Test
    fun sampleCatalog_containsAllRequiredRamadanDuasWithNoFakeUrls() {
        val sample = AudioSampleCatalog.create()
        val titles = sample.tracks.map { it.titleFa }
        assertTrue(titles.contains("دعای سحر"))
        assertTrue(titles.contains("دعای افتتاح"))
        assertTrue(titles.contains("دعای ابوحمزه ثمالی"))
        assertTrue(titles.contains("دعای روزهای ماه رمضان"))
        assertTrue(titles.contains("مناجات‌های منتخب"))

        assertTrue(sample.tracks.all { it.isSampleMetadata })
        assertTrue(sample.tracks.all { it.remoteUrl == null })
        assertTrue(sample.tracks.all { !it.hasValidRemoteAudio })
    }

    @Test
    fun downloadPolicy_tracksOfflineAvailabilityAndBlocksDemoMode() {
        val validTrack = AudioTrack(
            id = "adhan_1",
            titleFa = "اذان",
            category = AudioCategory.ADHAN,
            remoteUrl = "https://cdn.my-audio-host.org/adhan.mp3",
            isSampleMetadata = false
        )
        val sampleTrack = AudioSampleCatalog.create().tracks.first()

        assertTrue(AudioDownloadPolicy.canStartDownload(validTrack, isDemoMode = false))
        assertFalse(AudioDownloadPolicy.canStartDownload(validTrack, isDemoMode = true))
        assertFalse(AudioDownloadPolicy.canStartDownload(sampleTrack, isDemoMode = false))

        assertEquals(
            DownloadStatus.DOWNLOADED,
            AudioDownloadPolicy.initialStateFor(validTrack, true, "/files/adhan_1.audio", 12345L).status
        )
        assertEquals(
            DownloadStatus.NOT_DOWNLOADED,
            AudioDownloadPolicy.initialStateFor(validTrack, false, null, 0L).status
        )
        assertEquals(
            DownloadStatus.UNAVAILABLE_SOURCE,
            AudioDownloadPolicy.initialStateFor(sampleTrack, false, null, 0L).status
        )
    }

    @Test
    fun timezoneChanges_recalculateWallClockTriggersCorrectly() {
        val tehran = TimeZone.getTimeZone("Asia/Tehran")
        val utc = TimeZone.getTimeZone("UTC")
        val nowMillis = Calendar.getInstance(utc).apply {
            set(2026, Calendar.JUNE, 20, 1, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val settings = IslamicAudioSettings(masterAdhanEnabled = true)
        val tehranEvents = AudioScheduleCalculator.computeUpcomingEvents(sampleTimings, settings, nowMillis, tehran)
        val utcEvents = AudioScheduleCalculator.computeUpcomingEvents(sampleTimings, settings, nowMillis, utc)

        val tehranDhuhr = tehranEvents.first { it.slot == PrayerAudioSlot.DHUHR }.triggerAtMillis
        val utcDhuhr = utcEvents.first { it.slot == PrayerAudioSlot.DHUHR }.triggerAtMillis

        // Tehran is UTC+03:30 so Tehran's 12:05 occurs 3.5 hours before UTC's 12:05
        assertEquals(210L, (utcDhuhr - tehranDhuhr) / 60_000L)
    }

    @Test
    fun demoMode_neverProducesScheduledAudioEvents() {
        val settings = IslamicAudioSettings(masterAdhanEnabled = true)
        val events = AudioScheduleCalculator.computeUpcomingEvents(
            timings = sampleTimings,
            settings = settings,
            nowMillis = 1_750_000_000_000L,
            isDemoMode = true
        )
        assertTrue(events.isEmpty())
    }

    @Test
    fun settingsJsonRoundTrip_preservesVolumesFavoritesAndPlayedKeys() {
        val original = IslamicAudioSettings(
            masterAdhanEnabled = true,
            defaultAdhanTrackId = "adhan_2",
            adhanVolume = 0.6f,
            quranVolume = 0.4f,
            catalogUrl = "https://cdn.my-audio-host.org/catalog.json",
            favoriteTrackIds = setOf("dua_sahar", "dua_iftitah"),
            playedEventKeys = setOf("2026-06-20_FAJR_ADHAN_Asia/Tehran")
        )
        val restored = IslamicAudioSettings.fromJson(IslamicAudioSettings.toJson(original))
        assertEquals(true, restored.masterAdhanEnabled)
        assertEquals("adhan_2", restored.defaultAdhanTrackId)
        assertEquals(0.6f, restored.adhanVolume, 0.001f)
        assertEquals(0.4f, restored.quranVolume, 0.001f)
        assertEquals(setOf("dua_sahar", "dua_iftitah"), restored.favoriteTrackIds)
        assertEquals(setOf("2026-06-20_FAJR_ADHAN_Asia/Tehran"), restored.playedEventKeys)
        assertNotNull(restored.settingFor(PrayerAudioSlot.MAGHRIB))
    }
}
