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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.weather.PrayerApiClient
import java.util.Calendar

/**
 * Dedicated FREE Prayer Times screen using live Aladhan API data (method 7:
 * Institute of Geophysics, University of Tehran) and local offline Qibla calculation.
 */
@Composable
fun PrayerTimesScreen(
    viewModel: MainViewModel,
    onOpenQibla: () -> Unit,
    onOpenRakatCounter: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val city by viewModel.city.collectAsState()
    val prayerState by viewModel.prayer.collectAsState()
    val qiblaDeg = remember(city) { PrayerApiClient.qiblaDirection(city.latitude, city.longitude) }
    val todayJdn = remember { PersianDate.todayJdn() }
    val todayJalali = remember(todayJdn) { PersianDate.jdnToJalali(todayJdn) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("prayer_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "اوقات شرعی",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${city.name} • ${PersianDate.faJalali(todayJalali)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { viewModel.refreshWeather() },
                modifier = Modifier.testTag("prayer_refresh_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "بروزرسانی اوقات شرعی")
            }
        }

        val timings = prayerState.data
        val nextLabel = remember(timings) {
            if (timings == null) null else findNextPrayerLabel(
                listOf(
                    "اذان صبح" to PrayerApiClient.cleanTime(timings.Fajr),
                    "طلوع آفتاب" to PrayerApiClient.cleanTime(timings.Sunrise),
                    "اذان ظهر" to PrayerApiClient.cleanTime(timings.Dhuhr),
                    "اذان عصر" to PrayerApiClient.cleanTime(timings.Asr),
                    "غروب آفتاب" to PrayerApiClient.cleanTime(timings.Sunset),
                    "اذان مغرب" to PrayerApiClient.cleanTime(timings.Maghrib),
                    "اذان عشاء" to PrayerApiClient.cleanTime(timings.Isha)
                )
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (nextLabel != null) "وقت بعدی: ${nextLabel.first}" else "روش محاسبه رسمی ایران",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (nextLabel != null) {
                            "ساعت ${PersianDate.faTime(nextLabel.second)} (مؤسسه ژئوفیزیک دانشگاه تهران)"
                        } else {
                            "مؤسسه ژئوفیزیک دانشگاه تهران (Aladhan API)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                when {
                    prayerState.loading && timings == null -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                    prayerState.error != null && timings == null -> {
                        Text(
                            text = prayerState.error ?: "دریافت اوقات شرعی ناموفق بود",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    timings != null -> {
                        val rows = listOf(
                            "اذان صبح" to PrayerApiClient.cleanTime(timings.Fajr),
                            "طلوع آفتاب" to PrayerApiClient.cleanTime(timings.Sunrise),
                            "اذان ظهر" to PrayerApiClient.cleanTime(timings.Dhuhr),
                            "اذان عصر" to PrayerApiClient.cleanTime(timings.Asr),
                            "غروب آفتاب" to PrayerApiClient.cleanTime(timings.Sunset),
                            "اذان مغرب" to PrayerApiClient.cleanTime(timings.Maghrib),
                            "اذان عشاء" to PrayerApiClient.cleanTime(timings.Isha)
                        )
                        rows.forEachIndexed { idx, (label, time) ->
                            val isNext = nextLabel?.first == label
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = PersianDate.faTime(time),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (idx != rows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onOpenQibla,
                modifier = Modifier.weight(1f).testTag("prayer_open_qibla")
            ) {
                Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("قبله (${PersianDate.faNum(qiblaDeg)}°)")
            }
            Button(
                onClick = onOpenRakatCounter,
                modifier = Modifier.weight(1f).testTag("prayer_open_rakat")
            ) {
                Icon(Icons.Filled.Mosque, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("رکعت‌شمار")
            }
        }
    }
}

internal fun findNextPrayerLabel(rows: List<Pair<String, String>>): Pair<String, String>? {
    val now = Calendar.getInstance()
    val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    for (pair in rows) {
        val parts = pair.second.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
        val m = parts.getOrNull(1)?.toIntOrNull() ?: continue
        if (h * 60 + m > currentMinutes) return pair
    }
    return rows.firstOrNull()
}
