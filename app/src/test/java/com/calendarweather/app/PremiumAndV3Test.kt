package com.calendarweather.app

import com.calendarweather.app.lifestyle.HabitItem
import com.calendarweather.app.lifestyle.LifestyleStats
import com.calendarweather.app.lifestyle.PlannerTask
import com.calendarweather.app.lifestyle.SmartReminder
import com.calendarweather.app.lifestyle.WorshipDayRecord
import com.calendarweather.app.premium.BillingConnectionState
import com.calendarweather.app.premium.BillingProvider
import com.calendarweather.app.premium.PremiumAccessRepository
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.premium.PurchaseResult
import com.calendarweather.app.premium.RestoreResult
import com.calendarweather.app.premium.UnconfiguredBillingProvider
import com.calendarweather.app.ui.AgricultureAnalyzer
import com.calendarweather.app.ui.UnconfiguredAssistantProvider
import com.calendarweather.app.weather.DailyBlock
import com.calendarweather.app.weather.PrayerApiClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumAndV3Test {

    @Test
    fun allTenPremiumFeaturesHaveUniqueIdsAndAreLockedByDefault() {
        val features = PremiumFeature.entries
        assertEquals(10, features.size)
        assertEquals(10, features.map { it.id }.toSet().size)

        val manager = PremiumManager()
        assertFalse(manager.hasVerifiedSubscription)
        features.forEach { feature ->
            assertTrue(feature.titleFa.isNotBlank())
            assertTrue(feature.shortDescFa.isNotBlank())
            assertTrue(feature.benefitsFa.isNotEmpty())
            assertFalse("Feature ${feature.id} must be locked by default", manager.isFeatureUnlocked(feature))
        }
    }

    @Test
    fun unconfiguredBillingProviderNeverFakesUnlock() = runBlocking {
        val provider = UnconfiguredBillingProvider()
        val manager = PremiumManager(PremiumAccessRepository(provider))

        val conn = provider.connect()
        assertTrue(conn is BillingConnectionState.Unavailable)

        val purchase = manager.requestPurchase(PremiumManager.PLAN_ALL_ACCESS)
        assertTrue(purchase is PurchaseResult.Unavailable)
        assertFalse(manager.hasVerifiedSubscription)

        val restore = manager.restorePurchases()
        assertTrue(restore is RestoreResult.Unavailable)
        assertFalse(manager.hasVerifiedSubscription)
    }

    @Test
    fun verifiedEntitlementFromBillingProviderUnlocksFeatures() = runBlocking {
        val fakeVerifiedStore = object : BillingProvider {
            override val providerNameFa = "Test Store"
            override suspend fun connect() = BillingConnectionState.Connected
            override suspend fun queryActiveEntitlements() = setOf(PremiumManager.PLAN_ALL_ACCESS)
            override suspend fun launchPurchase(featureOrPlanId: String) =
                PurchaseResult.Success(setOf(featureOrPlanId))
            override suspend fun restorePurchases() =
                RestoreResult.Restored(setOf(PremiumManager.PLAN_ALL_ACCESS))
            override fun disconnect() = Unit
        }
        val manager = PremiumManager(PremiumAccessRepository(fakeVerifiedStore))
        manager.refreshEntitlements()
        assertTrue(manager.hasVerifiedSubscription)
        assertTrue(manager.isFeatureUnlocked(PremiumFeature.AGRICULTURE_MODE))
        assertTrue(manager.isFeatureUnlocked(PremiumFeature.OCCASION_CARDS))
    }

    @Test
    fun agricultureAnalyzerDetectsFrostHeatAndWindFromRealFields() {
        assertTrue(AgricultureAnalyzer.analyze(null).isEmpty())

        val frostAndWind = DailyBlock(
            time = listOf("2026-12-25"),
            temperature_2m_min = listOf(1.0),
            temperature_2m_max = listOf(12.0),
            precipitation_sum = listOf(0.0),
            precipitation_probability_max = listOf(10),
            wind_speed_10m_max = listOf(42.0)
        )
        val frostIndicators = AgricultureAnalyzer.analyze(frostAndWind)
        assertTrue(frostIndicators.any { it.isWarning && it.titleFa.contains("سرمازدگی") })
        assertTrue(frostIndicators.any { it.isWarning && it.titleFa.contains("باد") })

        val heatDay = DailyBlock(
            time = listOf("2026-07-20"),
            temperature_2m_min = listOf(24.0),
            temperature_2m_max = listOf(38.0),
            precipitation_sum = listOf(4.5),
            precipitation_probability_max = listOf(70),
            wind_speed_10m_max = listOf(12.0)
        )
        val heatIndicators = AgricultureAnalyzer.analyze(heatDay)
        assertTrue(heatIndicators.any { it.isWarning && it.titleFa.contains("تنش گرمایی") })
    }

    @Test
    fun qiblaAndPrayerTimeHelpersWorkAccurately() {
        val tehranQibla = PrayerApiClient.qiblaDirection(35.6892, 51.3890)
        assertTrue("Tehran qibla expected around 218°, got $tehranQibla", tehranQibla in 215..222)
        assertEquals("05:21", PrayerApiClient.cleanTime("05:21 (+0330)"))
        assertEquals("--", PrayerApiClient.cleanTime(null))
    }

    @Test
    fun lifestylePureStatsAndValidationWork() {
        val records = listOf(
            WorshipDayRecord(jdn = 100, completedSlots = setOf("FAJR", "DHUHR", "MAGHRIB")),
            WorshipDayRecord(jdn = 101, completedSlots = setOf("FAJR", "ISHA")),
            WorshipDayRecord(jdn = 90, completedSlots = setOf("ASR"))
        )
        assertEquals(5, LifestyleStats.factualWorshipCount(records, 100, 101))
        assertEquals(6, LifestyleStats.factualWorshipCount(records, 90, 101))

        val habit = HabitItem("h1", "مطالعه", completedJdns = setOf(100, 101, 102, 103))
        assertEquals(57, LifestyleStats.habitCompletionPercent(habit, 7, 103))

        val tasks = listOf(
            PlannerTask("t1", "A", 100, done = true),
            PlannerTask("t2", "B", 100, done = false)
        )
        assertEquals(1 to 2, LifestyleStats.taskCompletionSummary(tasks))

        assertTrue(SmartReminder("r1", "یادآور", 8, 30).isValidSchedule())
        assertFalse(SmartReminder("r2", "", 8, 30).isValidSchedule())
        assertFalse(SmartReminder("r3", "خطا", 25, 0).isValidSchedule())
    }

    @Test
    fun assistantProviderIsHonestlyUnconfigured() {
        val assistant = UnconfiguredAssistantProvider()
        assertFalse(assistant.isConnected)
        assertTrue(assistant.statusMessageFa.isNotBlank())
    }
}
