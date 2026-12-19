package com.calendarweather.app.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.weather.PrayerApiClient
import com.calendarweather.app.weather.WeatherCodes
import kotlin.math.roundToInt

/**
 * صفحه آب‌وهوا: وضعیت فعلی، جزئیات (رطوبت، باد، UV، طلوع/غروب)،
 * پیش‌بینی ساعتی و پیش‌بینی ۷ روز آینده — همراه با انتخاب شهر.
 */
@Composable
fun WeatherScreen(viewModel: MainViewModel) {
    val state by viewModel.weather.collectAsState()
    val city by viewModel.city.collectAsState()
    val prayer by viewModel.prayer.collectAsState()
    val air by viewModel.air.collectAsState()
    var showCitySheet by remember { mutableStateOf(false) }

    if (showCitySheet) {
        CitySearchSheet(
            viewModel = viewModel,
            onDismiss = { showCitySheet = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ردیف شهر
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = city.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val sub = city.subtitle()
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = { showCitySheet = true }) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = "تغییر شهر",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { viewModel.refreshWeather() }) {
                    Icon(
                        Icons.Filled.Refresh,
                        contentDescription = "بروزرسانی",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.error != null -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.error ?: "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(onClick = { viewModel.refreshWeather() }) {
                            Text("تلاش مجدد")
                        }
                    }
                }
            }

            state.data != null -> {
                val data = state.data!!
                val current = data.current
                val isDay = (current?.is_day ?: 1) == 1
                val nowInfo = WeatherCodes.info(current?.weather_code, isDay)
                val daily = data.daily
                val qiblaDeg = PrayerApiClient.qiblaDirection(city.latitude, city.longitude)

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    // کارت وضعیت فعلی
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    nowInfo.icon,
                                    contentDescription = null,
                                    tint = nowInfo.color,
                                    modifier = Modifier.size(64.dp)
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Column {
                                    Text(
                                        text = PersianDate.faTemp(current?.temperature_2m),
                                        fontSize = 44.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = nowInfo.text,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "احساس واقعی: ${PersianDate.faTemp(current?.apparent_temperature)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val maxT = daily?.temperature_2m_max?.getOrNull(0)
                                    val minT = daily?.temperature_2m_min?.getOrNull(0)
                                    Text(
                                        text = "بیشینه ${PersianDate.faTemp(maxT)} / کمینه ${PersianDate.faTemp(minT)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // جزئیات
                    item {
                        val uv = daily?.uv_index_max?.getOrNull(0)
                        val uvText = uv?.let { PersianDate.faDecimal(it) } ?: "--"
                        val sunrise = daily?.sunrise?.getOrNull(0)
                        val sunset = daily?.sunset?.getOrNull(0)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.Opacity,
                                    title = "رطوبت",
                                    value = PersianDate.faNum(current?.relative_humidity_2m ?: 0) + "٪"
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.Air,
                                    title = "باد",
                                    value = PersianDate.faNum(current?.wind_speed_10m?.roundToInt() ?: 0) +
                                        " کیلومتر بر ساعت"
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.Umbrella,
                                    title = "بارش لحظه‌ای",
                                    value = PersianDate.faDecimal(current?.precipitation ?: 0.0, 1) + " میلی‌متر"
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.Speed,
                                    title = "شاخص UV",
                                    value = uvText
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.WbTwilight,
                                    title = "طلوع آفتاب",
                                    value = faClock(sunrise)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                DetailTile(
                                    modifier = Modifier.weight(1f),
                                    icon = Icons.Filled.WbTwilight,
                                    title = "غروب آفتاب",
                                    value = faClock(sunset)
                                )
                            }
                        }
                    }

                    // اوقات شرعی و قبله
                    item {
                        PrayerCard(state = prayer, cityName = city.name, qiblaDeg = qiblaDeg)
                    }

                    // کیفیت هوا
                    item {
                        AirQualityCard(state = air)
                    }

                    // پیش‌بینی ساعتی
                    item {
                        Text(
                            text = "ساعات آینده",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val hourly = data.hourly
                        val curKey = current?.time?.take(13) ?: ""
                        var start = hourly?.time?.indexOfFirst { it.take(13) == curKey } ?: -1
                        if (start < 0) start = 0

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (hourly != null) {
                                itemsIndexed(
                                    (start until minOf(start + 24, hourly.time.size)).toList()
                                ) { _, idx ->
                                    val hourItem = HourItem(
                                        time = hourly.time.getOrNull(idx) ?: "",
                                        temp = hourly.temperature_2m.getOrNull(idx),
                                        code = hourly.weather_code.getOrNull(idx)
                                    )
                                    HourCard(hourItem)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // نمودار دمای ۲۴ ساعت آینده
                        val chartTemps = if (hourly != null) {
                            (start until minOf(start + 24, hourly.temperature_2m.size))
                                .mapNotNull { hourly.temperature_2m.getOrNull(it) }
                        } else {
                            emptyList()
                        }
                        HourlyTempChart(chartTemps, MaterialTheme.colorScheme.primary)
                    }

                    // پیش‌بینی ۷ روز
                    item {
                        Text(
                            text = "۷ روز آینده",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                val d = daily
                                if (d != null) {
                                    d.time.forEachIndexed { i, dateStr ->
                                        DailyRow(
                                            dateStr = dateStr,
                                            code = d.weather_code.getOrNull(i),
                                            maxT = d.temperature_2m_max.getOrNull(i),
                                            minT = d.temperature_2m_min.getOrNull(i),
                                            rainProb = d.precipitation_probability_max.getOrNull(i)
                                        )
                                        if (i < d.time.size - 1) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 16.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class HourItem(val time: String, val temp: Double?, val code: Int?)

/** ساعت مثل ۱۵:۰۰ از رشته ISO مثل 2026-12-19T15:00 */
private fun faClock(iso: String?): String {
    if (iso == null || iso.length < 16) return "--"
    return iso.substring(11, 16).toPersianHour()
}

private fun String.toPersianHour(): String {
    val parts = split(":")
    if (parts.size != 2) return "--"
    return PersianDate.faNum(parts[0].toIntOrNull() ?: return "--") + ":" +
        PersianDate.faNum(parts[1].toIntOrNull() ?: return "--")
}

@Composable
private fun DetailTile(
    modifier: Modifier,
    icon: ImageVector,
    title: String,
    value: String
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HourCard(item: HourItem) {
    val info = WeatherCodes.info(item.code, isDay = true)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = faHourLabel(item.time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Icon(
                info.icon,
                contentDescription = null,
                tint = info.color,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = PersianDate.faTemp(item.temp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun faHourLabel(iso: String): String {
    if (iso.length < 16) return "--"
    val hour = iso.substring(11, 13).toIntOrNull() ?: return "--"
    return PersianDate.faNum(hour) + ":۰۰"
}

@Composable
private fun DailyRow(
    dateStr: String,
    code: Int?,
    maxT: Double?,
    minT: Double?,
    rainProb: Int?
) {
    // dateStr مثل 2026-12-19
    val parts = dateStr.split("-")
    val jdn = if (parts.size == 3) {
        PersianDate.gregorianToJdn(
            parts[0].toIntOrNull() ?: return,
            parts[1].toIntOrNull() ?: return,
            parts[2].toIntOrNull() ?: return
        )
    } else return
    val jalali = PersianDate.jdnToJalali(jdn)
    val info = WeatherCodes.info(code, isDay = true)
    val isToday = jdn == PersianDate.todayJdn()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(110.dp)) {
            Text(
                text = if (isToday) "امروز" else PersianDate.weekdayName(jdn),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${PersianDate.faNum(jalali.d)} ${PersianDate.jalaliMonths[jalali.m - 1]}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            info.icon,
            contentDescription = null,
            tint = info.color,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${PersianDate.faTemp(maxT)} / ${PersianDate.faTemp(minT)}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (rainProb != null && rainProb > 0) {
                Text(
                    text = "احتمال بارش ${PersianDate.faNum(rainProb)}٪",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
