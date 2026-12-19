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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.calendar.EventsRepo
import com.calendarweather.app.calendar.PersianDate

/**
 * صفحه تقویم: کارت امروز، تقویم ماهانه شمسی با تعطیلات و مناسبت‌ها،
 * و نمایش هم‌زمان تاریخ میلادی و قمری برای روز انتخاب‌شده.
 */
@Composable
fun CalendarScreen() {
    val todayJdn = remember { PersianDate.todayJdn() }
    val todayJalali = remember { PersianDate.jdnToJalali(todayJdn) }

    var viewYear by remember { mutableStateOf(todayJalali.y) }
    var viewMonth by remember { mutableStateOf(todayJalali.m) }
    var selectedJdn by remember { mutableStateOf(todayJdn) }

    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TodayCard(todayJdn = todayJdn)

        // ناوبری ماه
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        if (viewMonth == 12) {
                            viewMonth = 1
                            viewYear += 1
                        } else viewMonth -= 1
                    }) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "ماه قبل",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${PersianDate.jalaliMonths[viewMonth - 1]} ${PersianDate.faNum(viewYear)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = {
                        if (viewMonth == 1) {
                            viewMonth = 12
                            viewYear -= 1
                        } else viewMonth += 1
                    }) {
                        Icon(
                            Icons.Filled.ChevronLeft,
                            contentDescription = "ماه بعد",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // سربرگ روزهای هفته
                Row(modifier = Modifier.fillMaxWidth()) {
                    PersianDate.weekdays.forEachIndexed { index, name ->
                        Text(
                            text = name,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (index == 6) errorColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // شبکه روزهای ماه
                val firstJdn = PersianDate.jalaliToJdn(viewYear, viewMonth, 1)
                val monthLength = PersianDate.jalaliMonthLength(viewYear, viewMonth)
                val offset = PersianDate.persianWeekday(firstJdn)

                val grid = List(42) { i ->
                    val dayIndex = i - offset
                    if (dayIndex in 0 until monthLength) dayIndex + 1 else null
                }

                grid.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEachIndexed { colIndex, day ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day != null) {
                                    val jdn = firstJdn + day - 1
                                    val jalali = PersianDate.jdnToJalali(jdn)
                                    val hijri = PersianDate.jdnToHijri(jdn)
                                    val hasHoliday = EventsRepo.isHoliday(jalali, hijri)
                                    val isToday = jdn == todayJdn
                                    val isSelected = jdn == selectedJdn

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedJdn = jdn }
                                            .padding(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isToday -> primaryColor
                                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                        else -> Color.Transparent
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = PersianDate.faNum(day),
                                                fontSize = 15.sp,
                                                fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isToday -> MaterialTheme.colorScheme.onPrimary
                                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    colIndex == 6 || hasHoliday -> errorColor
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                        // نقطه کوچک زیر روزهایی که مناسبت دارند
                                        if (hasHoliday) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(errorColor)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.size(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SelectedDayCard(selectedJdn = selectedJdn)
    }
}

@Composable
private fun TodayCard(todayJdn: Int) {
    val jalali = PersianDate.jdnToJalali(todayJdn)
    val gregorian = PersianDate.jdnToGregorian(todayJdn)
    val hijri = PersianDate.jdnToHijri(todayJdn)
    val events = EventsRepo.eventsFor(jalali, hijri)
    val isHoliday = events.any { it.isHoliday }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Today,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "امروز: ${PersianDate.weekdayName(todayJdn)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.weight(1f))
                if (isHoliday) {
                    AssistChip(
                        onClick = {},
                        label = { Text("تعطیل رسمی") },
                        colors = AssistChipDefaults.assistChipColors(
                            labelColor = MaterialTheme.colorScheme.error
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = PersianDate.faJalali(jalali),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "میلادی: ${PersianDate.faGregorian(gregorian)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "قمری: ${PersianDate.faHijri(hijri)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            if (events.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                events.forEach { event ->
                    Text(
                        text = "• ${event.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (event.isHoliday) FontWeight.Bold else FontWeight.Normal,
                        color = if (event.isHoliday) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(selectedJdn: Int) {
    val jalali = PersianDate.jdnToJalali(selectedJdn)
    val gregorian = PersianDate.jdnToGregorian(selectedJdn)
    val hijri = PersianDate.jdnToHijri(selectedJdn)
    val events = EventsRepo.eventsFor(jalali, hijri)
    val isToday = selectedJdn == PersianDate.todayJdn()

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isToday) "مناسبت‌های امروز" else "مناسبت‌های روز انتخاب‌شده",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${PersianDate.weekdayName(selectedJdn)} ${PersianDate.faJalali(jalali)}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${PersianDate.faGregorian(gregorian)} — ${PersianDate.faHijri(hijri)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (events.isEmpty()) {
                Text(
                    text = "مناسبتی برای این روز ثبت نشده است.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                events.forEach { event ->
                    Text(
                        text = "• ${event.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (event.isHoliday) FontWeight.Bold else FontWeight.Normal,
                        color = if (event.isHoliday) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
