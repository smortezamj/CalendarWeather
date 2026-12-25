package com.calendarweather.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.weather.WeatherAlerts

/**
 * Advanced Weather module (Premium module G).
 * Displays live Open-Meteo data when available; in Demo Mode falls back seamlessly
 * to clearly labeled sample weather data if live data is unavailable.
 */
@Composable
fun AdvancedWeatherScreen(
    viewModel: MainViewModel,
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.ADVANCED_WEATHER,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW

    val city by viewModel.city.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val air by viewModel.air.collectAsState()

    val liveDaily = weather.data?.daily
    val usingSampleWeather = isDemo && (liveDaily == null || liveDaily.time.isEmpty())
    val daily = remember(liveDaily, usingSampleWeather) {
        if (usingSampleWeather) DemoModeData.sampleDailyForecast() else liveDaily
    }
    val usingSampleAir = isDemo && air.data == null
    val effectiveAirState = remember(air, usingSampleAir) {
        if (usingSampleAir) MainViewModel.AirState(data = DemoModeData.sampleAirQuality()) else air
    }
    val alerts = remember(daily) { WeatherAlerts.forForecast(daily) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("adv_weather_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column {
                Text(
                    text = "آب‌وهوای پیشرفته",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (usingSampleWeather) "داده نمونه نمایشی (داده زنده در دسترس نیست)" else "شهر انتخابی: ${city.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.ADVANCED_WEATHER,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        // Active alerts derived from forecast (live or clearly labeled sample)
        if (alerts.isNotEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("هشدارهای محاسبه‌شده از پیش‌بینی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (usingSampleWeather) DemoNoticeChip("داده نمونه")
                    }
                    alerts.forEach { alert ->
                        Text(
                            text = "• ${alert.title}: ${alert.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (alert.severity >= 2) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Extended 7-day breakdown with visual temperature range bars
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (usingSampleWeather) "تفکیک ۷ روزه (داده نمونه)" else "تفکیک ۷ روزه (داده واقعی Open-Meteo)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (usingSampleWeather) DemoNoticeChip("داده نمونه")
                }
                if (daily == null || daily.time.isEmpty()) {
                    Text("داده پیش‌بینی در دسترس نیست.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val globalMin = daily.temperature_2m_min.minOrNull() ?: 0.0
                    val globalMax = (daily.temperature_2m_max.maxOrNull() ?: 20.0).coerceAtLeast(globalMin + 1.0)
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    val rangeColor = MaterialTheme.colorScheme.primary

                    daily.time.forEachIndexed { i, date ->
                        val tMax = daily.temperature_2m_max.getOrNull(i)
                        val tMin = daily.temperature_2m_min.getOrNull(i)
                        val prob = daily.precipitation_probability_max?.getOrNull(i) ?: 0
                        val sum = daily.precipitation_sum?.getOrNull(i) ?: 0.0
                        val wind = daily.wind_speed_10m_max?.getOrNull(i)
                        val uv = daily.uv_index_max?.getOrNull(i)
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(date, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("${PersianDate.faTemp(tMax)} / ${PersianDate.faTemp(tMin)}", style = MaterialTheme.typography.labelMedium)
                            }
                            if (tMin != null && tMax != null) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                ) {
                                    val span = (globalMax - globalMin).coerceAtLeast(1.0)
                                    val startFrac = ((tMin - globalMin) / span).toFloat().coerceIn(0f, 1f)
                                    val endFrac = ((tMax - globalMin) / span).toFloat().coerceIn(startFrac, 1f)
                                    val y = size.height / 2f
                                    drawLine(
                                        color = trackColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = rangeColor,
                                        start = Offset(size.width * startFrac, y),
                                        end = Offset(size.width * endFrac, y),
                                        strokeWidth = 6.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            Text(
                                text = "بارش: ${PersianDate.faNum(prob)}٪ (${PersianDate.faDecimal(sum, 1)} میلی‌متر) • " +
                                    "باد: ${if (wind != null) PersianDate.faDecimal(wind, 0) else "--"} ک‌م/س • " +
                                    "UV: ${if (uv != null) PersianDate.faDecimal(uv, 1) else "--"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (i != daily.time.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        if (usingSampleAir) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                DemoNoticeChip("کیفیت هوای نمونه")
            }
        }
        AirQualityCard(state = effectiveAirState)

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (usingSampleWeather) {
                    "در حال نمایش داده نمونه آب‌وهوا برای بررسی رابط کاربری (عدم دسترسی به داده زنده)."
                } else {
                    "منبع داده: سرویس Open-Meteo (داده واقعی). هشدارها شاخص‌های محاسبه‌شده بر پایه آستانه‌های پیش‌بینی هستند."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
