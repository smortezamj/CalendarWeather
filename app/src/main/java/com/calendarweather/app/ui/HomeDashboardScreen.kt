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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.EventsRepo
import com.calendarweather.app.calendar.MoonInfo
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.PremiumBadge
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.weather.PrayerApiClient
import com.calendarweather.app.weather.WeatherCodes

/**
 * Free daily Home Dashboard combining today's triple calendar dates, moon phase,
 * live weather summary, prayer times snapshot, events, and quick actions.
 * Includes an honest locked preview entry for the Advanced Dashboard module.
 */
@Composable
fun HomeDashboardScreen(
    viewModel: MainViewModel,
    premiumManager: PremiumManager,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenPrayerTimes: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenRakatCounter: () -> Unit,
    onOpenPersonalEvents: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenAdvancedDashboard: () -> Unit
) {
    val city by viewModel.city.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val prayer by viewModel.prayer.collectAsState()
    val personalEvents by viewModel.personalEvents.collectAsState()
    val entitlement by premiumManager.state.collectAsState()

    val todayJdn = remember { PersianDate.todayJdn() }
    val todayJalali = remember(todayJdn) { PersianDate.jdnToJalali(todayJdn) }
    val todayGregorian = remember(todayJdn) { PersianDate.jdnToGregorian(todayJdn) }
    val todayHijri = remember(todayJdn) { PersianDate.jdnToHijri(todayJdn) }
    val moon = remember(todayJdn) { MoonInfo.moonPhase(todayJdn) }
    val todayEvents = remember(todayJdn) { EventsRepo.eventsFor(todayJalali, todayHijri) }
    val todayPersonal = remember(personalEvents, todayJalali) {
        personalEvents.filter { it.month == todayJalali.m && it.day == todayJalali.d }
    }

    val cur = weather.data?.current
    val weatherInfo = WeatherCodes.info(cur?.weather_code, (cur?.is_day ?: 1) == 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Date Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                        )
                    )
                )
                .clickable(onClick = onOpenCalendar)
                .padding(20.dp)
                .testTag("home_hero_date_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = PersianDate.weekdayName(todayJdn),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = moon.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = PersianDate.faJalali(todayJalali),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    text = "${PersianDate.faHijri(todayHijri)}  •  ${PersianDate.faGregorian(todayGregorian)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                )
            }
        }

        // Weather + Prayer Summary Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenWeather)
                    .testTag("home_weather_summary"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = weatherInfo.icon,
                            contentDescription = weatherInfo.text,
                            tint = weatherInfo.color,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = city.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = PersianDate.faTemp(cur?.temperature_2m),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (cur != null) weatherInfo.text else (weather.error ?: "در حال دریافت..."),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPrayerTimes)
                    .testTag("home_prayer_summary"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                val t = prayer.data
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "اوقات شرعی",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (t != null) "مغرب ${PersianDate.faTime(PrayerApiClient.cleanTime(t.Maghrib))}" else "--",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (t != null) {
                            "صبح ${PersianDate.faTime(PrayerApiClient.cleanTime(t.Fajr))} • ظهر ${PersianDate.faTime(PrayerApiClient.cleanTime(t.Dhuhr))}"
                        } else {
                            prayer.error ?: "در حال دریافت..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Actions Grid
        Text(
            text = "دسترسی سریع",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile("تقویم", Icons.Filled.CalendarMonth, onOpenCalendar, Modifier.weight(1f), "home_quick_calendar")
            QuickActionTile("اوقات شرعی", Icons.Filled.Schedule, onOpenPrayerTimes, Modifier.weight(1f), "home_quick_prayer")
            QuickActionTile("قبله‌نما", Icons.Filled.Explore, onOpenQibla, Modifier.weight(1f), "home_quick_qibla")
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickActionTile("رکعت‌شمار", Icons.Filled.Mosque, onOpenRakatCounter, Modifier.weight(1f), "home_quick_rakat")
            QuickActionTile("رویدادها", Icons.Filled.EventNote, onOpenPersonalEvents, Modifier.weight(1f), "home_quick_events")
            QuickActionTile("نسخه ویژه", Icons.Filled.WorkspacePremium, onOpenPremium, Modifier.weight(1f), "home_quick_premium")
        }

        // Today's Occasions Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "مناسبت‌های امروز",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (todayEvents.isEmpty() && todayPersonal.isEmpty()) {
                    Text(
                        text = "مناسبتی برای امروز ثبت نشده است",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    todayEvents.forEach { ev ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (ev.isHoliday) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = ev.title + if (ev.confidence == EventsRepo.EventConfidence.HISTORICAL_VARIANT) " (روایت مشهور)" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (ev.isHoliday) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    todayPersonal.forEach { pe ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "شخصی: ${pe.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Locked Advanced Dashboard Teaser (never blocks free dashboard)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAdvancedDashboard)
                .testTag("home_advanced_dashboard_teaser"),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.DashboardCustomize,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "داشبورد پیشرفته و شخصی‌سازی چیدمان",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "جابه‌جایی کارت‌ها، چیدمان‌های چندگانه و خلاصه بهره‌وری",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                PremiumBadge(unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.ADVANCED_DASHBOARD, entitlement))
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
