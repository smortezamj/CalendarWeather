package com.calendarweather.app

import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.lifestyle.DashboardConfigManager
import com.calendarweather.app.lifestyle.DashboardLayoutMode
import com.calendarweather.app.lifestyle.LifestyleStats
import com.calendarweather.app.lifestyle.ReminderRepeat
import com.calendarweather.app.lifestyle.ReminderScheduler
import com.calendarweather.app.premium.BillingConnectionState
import com.calendarweather.app.premium.BillingProvider
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumAccessRepository
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumEntitlementState
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.premium.PurchaseResult
import com.calendarweather.app.premium.RestoreResult
import com.calendarweather.app.ui.AgricultureAnalyzer
import com.calendarweather.app.ui.UnconfiguredAssistantProvider
import com.calendarweather.app.weather.WeatherAlerts
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies strict Demo / Preview Mode isolation, Premium entitlement protection,
 * and validity of sample data across all 10 Premium modules.
 */
class DemoModeIsolationTest {

    @Test
    fun allTenLockedFeaturesResolveToDemoPreviewWithoutGrantingEntitlement() {
        val manager = PremiumManager()
        val lockedState = PremiumEntitlementState()

        assertEquals(10, PremiumFeature.entries.size)
        PremiumFeature.entries.forEach { feature ->
            val mode = PremiumDemoAccessPolicy.resolveAccess(feature, lockedState, manager)
            assertEquals("Expected DEMO_PREVIEW for locked ${feature.id}", ModuleAccessMode.DEMO_PREVIEW, mode)
            assertFalse("Feature ${feature.id} must remain locked in PremiumManager", manager.isFeatureUnlocked(feature, lockedState))
            assertTrue("Demo note must not be blank for ${feature.id}", PremiumDemoAccessPolicy.demoBannerNoteFa(feature).isNotBlank())
        }
        assertFalse(manager.hasVerifiedSubscription)
    }

    @Test
    fun demoPreviewBlocksPersistenceNotificationsShareAndCloudSync() {
        assertFalse(PremiumDemoAccessPolicy.shouldPersistUserData(ModuleAccessMode.DEMO_PREVIEW))
        assertFalse(PremiumDemoAccessPolicy.shouldScheduleNotifications(ModuleAccessMode.DEMO_PREVIEW))
        assertFalse(PremiumDemoAccessPolicy.shouldAllowShareExport(ModuleAccessMode.DEMO_PREVIEW))
        assertFalse(PremiumDemoAccessPolicy.shouldSyncCloud())

        assertTrue(PremiumDemoAccessPolicy.shouldPersistUserData(ModuleAccessMode.UNLOCKED))
        assertTrue(PremiumDemoAccessPolicy.shouldScheduleNotifications(ModuleAccessMode.UNLOCKED))
        assertTrue(PremiumDemoAccessPolicy.shouldAllowShareExport(ModuleAccessMode.UNLOCKED))
        // Cloud sync remains disabled until a real secure backend exists.
        assertFalse(PremiumDemoAccessPolicy.shouldSyncCloud())
    }

    @Test
    fun verifiedEntitlementStillResolvesToUnlocked() = runBlocking {
        val store = object : BillingProvider {
            override val providerNameFa = "Test Store"
            override suspend fun connect() = BillingConnectionState.Connected
            override suspend fun queryActiveEntitlements() = setOf(PremiumManager.PLAN_ALL_ACCESS)
            override suspend fun launchPurchase(featureOrPlanId: String) =
                PurchaseResult.Success(setOf(featureOrPlanId))
            override suspend fun restorePurchases() =
                RestoreResult.Restored(setOf(PremiumManager.PLAN_ALL_ACCESS))
            override fun disconnect() = Unit
        }
        val manager = PremiumManager(PremiumAccessRepository(store))
        manager.refreshEntitlements()

        PremiumFeature.entries.forEach { feature ->
            val mode = PremiumDemoAccessPolicy.resolveAccess(feature, manager.state.value, manager)
            assertEquals(ModuleAccessMode.UNLOCKED, mode)
        }
    }

    @Test
    fun demoSmartRemindersCoverOnceDailyAndWeeklyAndPassValidation() {
        val todayJdn = PersianDate.todayJdn()
        val nowMillis = System.currentTimeMillis()
        val reminders = DemoModeData.sampleReminders(todayJdn)

        assertTrue(reminders.any { it.repeat == ReminderRepeat.ONCE })
        assertTrue(reminders.any { it.repeat == ReminderRepeat.DAILY })
        assertTrue(reminders.any { it.repeat == ReminderRepeat.WEEKLY && it.selectedWeekdays.isNotEmpty() })

        reminders.forEach { reminder ->
            assertTrue("Demo reminder should be valid: $reminder", reminder.isValidSchedule())
            assertNull("Validation failed for $reminder", ReminderScheduler.validate(reminder, nowMillis))
        }
    }

    @Test
    fun demoWorshipHabitsAndTasksProduceRealisticAnalytics() {
        val todayJdn = 2461000
        val worship = DemoModeData.sampleWorshipRecords(todayJdn)
        assertEquals(30, worship.size)
        val weekly = LifestyleStats.factualWorshipCount(worship, todayJdn - 6, todayJdn)
        val monthly = LifestyleStats.factualWorshipCount(worship, todayJdn - 29, todayJdn)
        assertTrue("Weekly count should be positive, got $weekly", weekly in 10..35)
        assertTrue("Monthly count should exceed weekly count", monthly > weekly)

        val habits = DemoModeData.sampleHabits(todayJdn)
        assertTrue(habits.size >= 3)
        habits.forEach { habit ->
            val pct = LifestyleStats.habitCompletionPercent(habit, 7, todayJdn)
            assertTrue("Habit percentage out of range: $pct", pct in 0..100)
        }

        val tasks = DemoModeData.sampleTasks(todayJdn)
        val (done, total) = LifestyleStats.taskCompletionSummary(tasks)
        assertTrue(total >= 3 && done in 1 until total)
    }

    @Test
    fun demoWeatherAndAgricultureDataFeedRealAnalyzers() {
        val daily = DemoModeData.sampleDailyForecast()
        assertEquals(7, daily.time.size)
        val indicators = AgricultureAnalyzer.analyze(daily)
        assertTrue("Expected realistic agriculture indicators", indicators.isNotEmpty())
        assertTrue(indicators.any { it.isWarning })

        val alerts = WeatherAlerts.forForecast(daily)
        assertTrue("Sample forecast should trigger weather alerts", alerts.isNotEmpty())

        val air = DemoModeData.sampleAirQuality()
        assertTrue((air.us_aqi ?: 0.0) > 0.0)
    }

    @Test
    fun demoOccasionPresetsFamilyWidgetsDashboardAndAssistantAreComplete() {
        val todayJdn = PersianDate.todayJdn()

        val presets = DemoModeData.sampleOccasionPresets()
        assertTrue(presets.size >= 3)
        assertTrue(presets.all { it.titleFa.isNotBlank() && it.messageFa.isNotBlank() })

        val members = DemoModeData.sampleFamilyMembers()
        val famEvents = DemoModeData.sampleFamilyEvents(todayJdn)
        assertTrue(members.size >= 3 && famEvents.size >= 3)

        val widgets = DemoModeData.sampleWidgetSpecs()
        assertEquals(3, widgets.size)

        val dashConfig = DemoModeData.sampleDashboardConfig()
        val updated = DashboardConfigManager.setLayoutMode(dashConfig, DashboardLayoutMode.PRAYER_FOCUS)
        assertEquals(DashboardLayoutMode.PRAYER_FOCUS, updated.layoutMode)
        assertTrue(updated.visibleWidgets().isNotEmpty())

        val sampleChat = DemoModeData.sampleAssistantConversations()
        assertTrue(sampleChat.size >= 2)
        assertTrue(sampleChat.any { !it.fromUser && it.textFa.contains("متصل نیست") })
        assertFalse(UnconfiguredAssistantProvider().isConnected)
    }
}
