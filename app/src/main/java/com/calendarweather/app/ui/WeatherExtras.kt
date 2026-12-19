package com.calendarweather.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.weather.AirClient
import com.calendarweather.app.weather.PrayerApiClient

/**
 * Supplementary cards for WeatherScreen: prayer times & qibla, air quality, and hourly line chart.
 */

@Composable
fun PrayerCard(
    state: MainViewModel.PrayerState,
    cityName: String,
    qiblaDeg: Int,
    onOpenRakatCounter: () -> Unit = {}
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "اوقات شرعی ($cityName)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            when {
                state.loading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(60.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator(modifier = Modifier.size(26.dp)) }
                }
                state.error != null -> {
                    Text(
                        text = state.error ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.data != null -> {
                    val t = state.data
                    val rows = listOf(
                        "اذان صبح" to PrayerApiClient.cleanTime(t.Fajr),
                        "طلوع آفتاب" to PrayerApiClient.cleanTime(t.Sunrise),
                        "اذان ظهر" to PrayerApiClient.cleanTime(t.Dhuhr),
                        "اذان عصر" to PrayerApiClient.cleanTime(t.Asr),
                        "غروب آفتاب" to PrayerApiClient.cleanTime(t.Sunset),
                        "اذان مغرب" to PrayerApiClient.cleanTime(t.Maghrib),
                        "اذان عشاء" to PrayerApiClient.cleanTime(t.Isha)
                    )
                    rows.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (label, time) ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = PersianDate.faTime(time),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "جهت قبله",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${PersianDate.faNum(qiblaDeg)} درجه از شمال",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenRakatCounter,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("باز کردن رکعت‌شمار نماز")
                    }
                }
            }
        }
    }
}

@Composable
fun AirQualityCard(state: MainViewModel.AirState) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Air,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "کیفیت هوا",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            when {
                state.loading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator(modifier = Modifier.size(26.dp)) }
                }
                state.error != null -> {
                    Text(
                        text = "دریافت کیفیت هوا ناموفق بود",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                state.data != null -> {
                    val aqi = state.data.us_aqi
                    if (aqi == null) {
                        Text(
                            text = "برای این شهر گزارش کیفیت هوا موجود نیست.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val cat = AirClient.category(aqi)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = PersianDate.faNum(aqi.toInt()),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold,
                                color = cat.color
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = cat.color
                                )
                                Text(
                                    text = "شاخص استاندارد آمریکا (AQI)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val pm25 = state.data.pm2_5
                        val pm10 = state.data.pm10
                        Text(
                            text = "ذرات معلق: PM2.5 = ${PersianDate.faDecimal(pm25 ?: 0.0, 1)}" +
                                " — PM10 = ${PersianDate.faDecimal(pm10 ?: 0.0, 1)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * نمودار خطی ساعتی عمومی: دما، باد یا رطوبت
 */
@Composable
fun HourlyLineChart(values: List<Double>, lineColor: Color) {
    if (values.size < 2) return
    val minT = values.min()
    val maxT = values.max()

    Column {
        Text(
            text = "کمترین ${PersianDate.faDecimal(minT, 1)} — بیشترین ${PersianDate.faDecimal(maxT, 1)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        // نمودار همیشه چپ‌به‌راست (روند زمان)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val range = (maxT - minT).takeIf { it > 0.01 } ?: 1.0
                    val padV = size.height * 0.14f
                    val usable = size.height - 2 * padV
                    val stepX = size.width / (values.size - 1)
                    val pts = values.mapIndexed { i, t ->
                        Offset(
                            i * stepX,
                            (padV + usable * (1f - ((t - minT) / range).toFloat())).toFloat()
                        )
                    }
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) {
                            val p0 = pts[i - 1]
                            val p1 = pts[i]
                            quadraticBezierTo((p0.x + p1.x) / 2, p0.y, p1.x, p1.y)
                        }
                    }
                    val fill = Path().apply {
                        addPath(path)
                        lineTo(pts.last().x, size.height)
                        lineTo(pts.first().x, size.height)
                        close()
                    }
                    drawPath(
                        fill,
                        brush = Brush.verticalGradient(
                            listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
                    drawPath(path, color = lineColor, style = Stroke(width = 6f))
                    pts.forEach { drawCircle(lineColor, radius = 7f, center = it) }
                }
            }
        }
    }
}
