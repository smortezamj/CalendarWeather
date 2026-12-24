package com.calendarweather.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.weather.WeatherAlerts

/**
 * Advanced Weather module (Premium module G).
 * Displays extended details strictly derived from live Open-Meteo data already fetched.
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
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.ADVANCED_WEATHER, entitlement)
    val city by viewModel.city.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val air by viewModel.air.collectAsState()
    val daily = weather.data?.daily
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
                    text = "شهر انتخابی: ${city.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.ADVANCED_WEATHER,
                onOpenPremium = onOpenPremium
            )
        } else {
            // Active alerts derived from real Open-Meteo forecast
            if (alerts.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("هشدارهای محاسبه‌شده از پیش‌بینی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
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

            // Extended 7-day breakdown
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("تفکیک ۷ روزه (داده واقعی Open-Meteo)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (daily == null || daily.time.isEmpty()) {
                        Text("داده پیش‌بینی در دسترس نیست.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        daily.time.forEachIndexed { i, date ->
                            val tMax = daily.temperature_2m_max.getOrNull(i)
                            val tMin = daily.temperature_2m_min.getOrNull(i)
                            val prob = daily.precipitation_probability_max?.getOrNull(i) ?: 0
                            val sum = daily.precipitation_sum?.getOrNull(i) ?: 0.0
                            val wind = daily.wind_speed_10m_max?.getOrNull(i)
                            val uv = daily.uv_index_max?.getOrNull(i)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(date, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text("${PersianDate.faTemp(tMax)} / ${PersianDate.faTemp(tMin)}", style = MaterialTheme.typography.labelMedium)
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

            AirQualityCard(state = air)
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "منبع داده: سرویس Open-Meteo (داده واقعی). هشدارها شاخص‌های محاسبه‌شده بر پایه آستانه‌های پیش‌بینی هستند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
