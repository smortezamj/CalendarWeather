package com.calendarweather.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.premium.PremiumBadge
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager

/**
 * Organized navigation hub linking to all secondary free sections and the 10
 * modular Premium features without duplicating bottom-bar destinations.
 * Preserves the logical ordering: Qibla -> Rakat Counter -> About.
 */
@Composable
fun MoreHubScreen(
    premiumManager: PremiumManager,
    onOpenPrayerTimes: () -> Unit,
    onOpenIslamicAudio: () -> Unit,
    onOpenIrrigationManagement: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenRakatCounter: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPersonalEvents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenFeature: (PremiumFeature) -> Unit
) {
    val entitlement by premiumManager.state.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "ابزارها و امکانات",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        // Core Free Tools (preserves Qibla -> Rakat Counter -> About order)
        HubSectionTitle("امکانات رایگان")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                HubRow("اوقات شرعی", "نمایش دقیق اوقات امروز و قبله", Icons.Filled.Schedule, onOpenPrayerTimes, testTag = "hub_prayer_times")
                HubDivider()
                HubRow("اذان، قرآن و ادعیه", "پخش اذان، تلاوت پیش از اذان و ادعیه ماه رمضان", Icons.Filled.LibraryMusic, onOpenIslamicAudio, testTag = "hub_islamic_audio")
                HubDivider()
                HubRow("مدیریت آبیاری", "زمان‌بندی مزرعه و باغ، یادآور و تاریخچه", Icons.Filled.WaterDrop, onOpenIrrigationManagement, testTag = "hub_irrigation_management")
                HubDivider()
                HubRow("رویدادهای شخصی", "مدیریت مناسبت‌ها و پشتیبان‌گیری JSON", Icons.Filled.EventNote, onOpenPersonalEvents, testTag = "hub_personal_events")
                HubDivider()
                HubRow("قبله", "قبله‌نمای زنده با فاصله تا مکه", Icons.Filled.Explore, onOpenQibla, testTag = "hub_qibla")
                HubDivider()
                HubRow("رکعت‌شمار", "شمارنده ۵ نماز با لمس و سنسور", Icons.Filled.Mosque, onOpenRakatCounter, testTag = "hub_rakat_counter")
                HubDivider()
                HubRow("درباره", "اطلاعات نسخه و توسعه‌دهنده", Icons.Filled.Info, onOpenAbout, testTag = "hub_about")
                HubDivider()
                HubRow("تنظیمات", "ظاهر، رنگ اصلی، فونت و اعلان", Icons.Filled.Settings, onOpenSettings, testTag = "hub_settings")
            }
        }

        // Premium Hub Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenPremium)
                .testTag("hub_premium_screen"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "نسخه ویژه",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "مشاهده مقایسه امکانات و وضعیت پرداخت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // 10 Modular Premium Areas
        HubSectionTitle("ماژول‌های نسخه ویژه")
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column {
                val items = listOf(
                    Triple(PremiumFeature.HABITS_PLANNER, "برنامه‌ریز هوشمند و عادت‌ها", Icons.Filled.TaskAlt),
                    Triple(PremiumFeature.WORSHIP_REPORTS, "گزارش‌ها و ثبت عبادت", Icons.Filled.Assessment),
                    Triple(PremiumFeature.SMART_REMINDERS, "یادآورهای هوشمند", Icons.Filled.NotificationsActive),
                    Triple(PremiumFeature.OCCASION_CARDS, "کارت‌های مناسبت فارسی", Icons.Filled.CardGiftcard),
                    Triple(PremiumFeature.ADVANCED_WEATHER, "آب‌وهوای پیشرفته", Icons.Filled.Thunderstorm),
                    Triple(PremiumFeature.AGRICULTURE_MODE, "حالت کشاورزی", Icons.Filled.Agriculture),
                    Triple(PremiumFeature.ADVANCED_DASHBOARD, "داشبورد پیشرفته", Icons.Filled.DashboardCustomize),
                    Triple(PremiumFeature.ADVANCED_WIDGETS, "ویجت‌های پیشرفته", Icons.Filled.Widgets),
                    Triple(PremiumFeature.FAMILY_CALENDAR, "تقویم هوشمند خانواده", Icons.Filled.FamilyRestroom),
                    Triple(PremiumFeature.SMART_ASSISTANT, "دستیار هوشمند فارسی", Icons.Filled.AutoAwesome)
                )
                items.forEachIndexed { idx, (feature, label, icon) ->
                    HubRow(
                        title = label,
                        subtitle = feature.shortDescFa,
                        icon = icon,
                        onClick = { onOpenFeature(feature) },
                        badge = {
                            PremiumBadge(unlocked = premiumManager.isFeatureUnlocked(feature, entitlement))
                        },
                        testTag = "hub_feature_${feature.id}"
                    )
                    if (idx != items.lastIndex) HubDivider()
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HubSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun HubDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    )
}

@Composable
private fun HubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        if (badge != null) {
            Spacer(modifier = Modifier.width(8.dp))
            badge()
        }
    }
}
