package com.calendarweather.app

import com.calendarweather.app.data.BackupCodec
import com.calendarweather.app.data.LifestyleBackupData
import com.calendarweather.app.lifestyle.DashboardConfig
import com.calendarweather.app.lifestyle.DashboardConfigManager
import com.calendarweather.app.lifestyle.DashboardLayoutMode
import com.calendarweather.app.lifestyle.DashboardWidgetId
import com.calendarweather.app.premium.BillingConnectionState
import com.calendarweather.app.premium.BillingProvider
import com.calendarweather.app.premium.PremiumAccessRepository
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.premium.PurchaseResult
import com.calendarweather.app.premium.RestoreResult
import com.calendarweather.app.weather.WeatherCodes
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardAndReactivityTest {

    @Test
    fun defaultDashboardConfigIncludesAllUniqueWidgets() {
        val default = DashboardConfigManager.defaultConfig()
        assertEquals(DashboardLayoutMode.BALANCED, default.layoutMode)
        assertEquals(DashboardWidgetId.entries.size, default.widgetOrder.size)
        assertEquals(default.widgetOrder.toSet().size, default.widgetOrder.size)
        assertTrue(default.hiddenWidgets.isEmpty())
    }

    @Test
    fun reorderSaveRestoreAndResetWorkSafely() {
        var config = DashboardConfigManager.defaultConfig()
        config = DashboardConfigManager.setLayoutMode(config, DashboardLayoutMode.PRAYER_FOCUS)
        config = DashboardConfigManager.moveUp(config, DashboardWidgetId.PRAYER_TIMES)
        config = DashboardConfigManager.moveDown(config, DashboardWidgetId.DATE_SUMMARY)
        config = DashboardConfigManager.toggleVisibility(config, DashboardWidgetId.PRODUCTIVITY_SUMMARY)

        val encoded = DashboardConfigManager.encodeJson(config)
        assertTrue(encoded.contains("\"prayer_times\""))
        val restored = DashboardConfigManager.decodeJson(encoded)
        assertNotNull(restored)
        assertEquals(config, restored)

        // Boundary moves are safe no-ops
        val first = restored!!.widgetOrder.first()
        val last = restored.widgetOrder.last()
        assertEquals(restored, DashboardConfigManager.moveUp(restored, first))
        assertEquals(restored, DashboardConfigManager.moveDown(restored, last))

        // Reset restores defaults
        assertEquals(DashboardConfigManager.defaultConfig(), DashboardConfigManager.reset())
    }

    @Test
    fun invalidAndDuplicateWidgetIdentifiersAreFiltered() {
        val noisyJson = """
            {
              "layoutMode": "COMPACT",
              "widgetOrder": ["prayer_times", "unknown_widget", "prayer_times", "weather_overview"],
              "hiddenWidgets": ["date_summary", "bad_id"]
            }
        """.trimIndent()

        val decoded = DashboardConfigManager.decodeJson(noisyJson)!!
        assertEquals(DashboardLayoutMode.COMPACT, decoded.layoutMode)
        assertEquals(DashboardWidgetId.PRAYER_TIMES, decoded.widgetOrder[0])
        assertEquals(DashboardWidgetId.WEATHER_OVERVIEW, decoded.widgetOrder[1])
        assertEquals(DashboardWidgetId.entries.size, decoded.widgetOrder.size)
        assertEquals(decoded.widgetOrder.toSet().size, decoded.widgetOrder.size)
        assertEquals(setOf(DashboardWidgetId.DATE_SUMMARY), decoded.hiddenWidgets)

        // Cannot hide every single widget
        var allHidden = DashboardConfig(
            layoutMode = DashboardLayoutMode.BALANCED,
            widgetOrder = DashboardWidgetId.entries.toList(),
            hiddenWidgets = DashboardWidgetId.entries.drop(1).toSet()
        )
        allHidden = DashboardConfigManager.toggleVisibility(allHidden, DashboardWidgetId.entries.first())
        assertTrue(allHidden.visibleWidgets().isNotEmpty())
    }

    @Test
    fun backupCodecPreservesDashboardConfigWithStableIdsAndV24Safety() {
        val custom = DashboardConfig(
            layoutMode = DashboardLayoutMode.COMPACT,
            widgetOrder = listOf(
                DashboardWidgetId.PRAYER_TIMES,
                DashboardWidgetId.DATE_SUMMARY,
                DashboardWidgetId.WEATHER_OVERVIEW,
                DashboardWidgetId.UPCOMING_EVENTS,
                DashboardWidgetId.PRODUCTIVITY_SUMMARY
            ),
            hiddenWidgets = setOf(DashboardWidgetId.UPCOMING_EVENTS)
        )
        val json = BackupCodec.encode(emptyList(), LifestyleBackupData(dashboardConfig = custom))
        assertTrue(json.contains("\"prayer_times\""))

        val decoded = BackupCodec.decode(json)
        assertEquals(custom, decoded.lifestyle!!.dashboardConfig)

        val merged = BackupCodec.merge(emptyList(), LifestyleBackupData(), decoded)
        assertEquals(custom, merged.lifestyle.dashboardConfig)
        assertEquals(1, merged.addedLifestyleCount)

        // Legacy v2.4 backup must NOT overwrite existing dashboard config
        val legacyMerged = BackupCodec.merge(
            existingEvents = emptyList(),
            existingLifestyle = LifestyleBackupData(dashboardConfig = custom),
            incoming = BackupCodec.decode("""[{"id":"e1","title":"تست","month":1,"day":1,"remind":true}]""")
        )
        assertEquals(custom, legacyMerged.lifestyle.dashboardConfig)
    }

    @Test
    fun premiumStateFlowReactsToGrantAndRevocation() = runBlocking {
        var activeIds: Set<String> = emptySet()
        val dynamicBilling = object : BillingProvider {
            override val providerNameFa = "Dynamic Test Store"
            override suspend fun connect() = BillingConnectionState.Connected
            override suspend fun queryActiveEntitlements(): Set<String> = activeIds
            override suspend fun launchPurchase(featureOrPlanId: String) =
                PurchaseResult.Success(setOf(featureOrPlanId))
            override suspend fun restorePurchases() = RestoreResult.Restored(activeIds)
            override fun disconnect() = Unit
        }

        val manager = PremiumManager(PremiumAccessRepository(dynamicBilling))
        assertFalse(manager.isFeatureUnlocked(PremiumFeature.ADVANCED_DASHBOARD, manager.state.value))

        // Grant entitlement
        activeIds = setOf(PremiumManager.PLAN_ALL_ACCESS)
        manager.refreshEntitlements()
        assertTrue(manager.isFeatureUnlocked(PremiumFeature.ADVANCED_DASHBOARD, manager.state.value))
        assertTrue(manager.state.value.hasVerifiedSubscription)

        // Revoke/expire entitlement -> immediately locks again
        activeIds = emptySet()
        manager.refreshEntitlements()
        assertFalse(manager.isFeatureUnlocked(PremiumFeature.ADVANCED_DASHBOARD, manager.state.value))
        assertFalse(manager.state.value.hasVerifiedSubscription)
    }

    @Test
    fun snowWeatherTypoIsCorrected() {
        listOf(71, 73, 75).forEach { code ->
            val text = WeatherCodes.info(code, true).text
            assertTrue("Expected برف for WMO $code, got $text", text.contains("برف"))
            assertFalse("Unexpected typo بارف for WMO $code", text.contains("بارف"))
        }
    }
}
