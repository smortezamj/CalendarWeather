package com.calendarweather.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.lifestyle.DashboardConfig
import com.calendarweather.app.lifestyle.DashboardConfigManager
import com.calendarweather.app.lifestyle.DashboardLayoutMode
import com.calendarweather.app.lifestyle.LifestyleStore
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager

/**
 * Advanced Dashboard customization screen (Premium module A).
 * - Unlocked: persists changes locally in `lifestyle_prefs_v3`.
 * - Demo Preview: fully interactive temporary customization without altering saved user settings.
 */
@Composable
fun AdvancedDashboardScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.ADVANCED_DASHBOARD,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW
    val store = remember(context) { LifestyleStore(context) }

    var config by remember(isDemo) {
        mutableStateOf(
            if (isDemo) DemoModeData.sampleDashboardConfig()
            else store.loadDashboardConfig()
        )
    }

    fun updateConfig(next: DashboardConfig) {
        val normalized = DashboardConfigManager.normalize(next)
        config = normalized
        if (PremiumDemoAccessPolicy.shouldPersistUserData(accessMode)) {
            store.saveDashboardConfig(normalized)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("adv_dashboard_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "داشبورد پیشرفته",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = { updateConfig(DashboardConfigManager.reset()) },
                modifier = Modifier.testTag("adv_dashboard_reset_button")
            ) {
                Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("پیش‌فرض")
            }
        }

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.ADVANCED_DASHBOARD,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        // Layout Mode Selection
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "چیدمان داشبورد",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isDemo) DemoNoticeChip("موقت")
                }
                Spacer(modifier = Modifier.height(4.dp))
                DashboardLayoutMode.entries.forEach { mode ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = config.layoutMode == mode,
                            onClick = { updateConfig(DashboardConfigManager.setLayoutMode(config, mode)) },
                            modifier = Modifier.testTag("dashboard_layout_${mode.name.lowercase()}")
                        )
                        Text(mode.labelFa, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Reorderable Widget List (accessible move-up / move-down controls + show/hide toggle)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "ترتیب و نمایش کارت‌ها",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isDemo) {
                        "تغییرات زیر فقط در پیش‌نمایش فعلی اعمال می‌شوند و روی داشبورد واقعی شما ذخیره نمی‌شوند."
                    } else {
                        "با دکمه‌های بالا و پایین ترتیب نمایش کارت‌ها را تنظیم کنید. تغییرات به‌صورت خودکار روی دستگاه ذخیره می‌شوند."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                config.widgetOrder.forEachIndexed { idx, widget ->
                    val isVisible = widget !in config.hiddenWidgets
                    val canMoveUp = idx > 0
                    val canMoveDown = idx < config.widgetOrder.lastIndex

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isVisible) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PersianDate.faNum(idx + 1),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isVisible) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = widget.titleFa,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (isVisible) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = widget.descFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { updateConfig(DashboardConfigManager.moveUp(config, widget)) },
                            enabled = canMoveUp,
                            modifier = Modifier.testTag("widget_up_${widget.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = "انتقال به بالا"
                            )
                        }
                        IconButton(
                            onClick = { updateConfig(DashboardConfigManager.moveDown(config, widget)) },
                            enabled = canMoveDown,
                            modifier = Modifier.testTag("widget_down_${widget.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = "انتقال به پایین"
                            )
                        }
                        Switch(
                            checked = isVisible,
                            onCheckedChange = {
                                updateConfig(DashboardConfigManager.toggleVisibility(config, widget))
                            },
                            modifier = Modifier.testTag("widget_toggle_${widget.id}")
                        )
                    }
                    if (idx != config.widgetOrder.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        // Live preview of resulting active widget order
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "پیش‌نمایش زنده ترتیب کارت‌ها (${config.layoutMode.labelFa})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                config.visibleWidgets().forEachIndexed { i, widget ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 12.dp,
                                vertical = if (config.layoutMode == DashboardLayoutMode.COMPACT) 8.dp else 12.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${PersianDate.faNum(i + 1)}. ${widget.titleFa}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = if (config.layoutMode == DashboardLayoutMode.PRAYER_FOCUS && widget.id == "prayer_times") "اولویت ویژه" else "فعال",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
