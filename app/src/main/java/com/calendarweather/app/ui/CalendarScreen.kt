package com.calendarweather.app.ui

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.MainActivity
import com.calendarweather.app.calendar.EventsRepo
import com.calendarweather.app.calendar.MoonInfo
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.PersonalEvent

/**
 * صفحه تقویم: کارت امروز، تقویم ماهانه شمسی با تعطیلات و مناسبت‌ها (رسمی + شخصی)،
 * نمایش میلادی و قمری، فاز ماه، نمای سالانه، اشتراک‌گذاری و ثبت در تقویم گوشی
 */
@Composable
fun CalendarScreen(viewModel: MainViewModel) {
    var todayJdn by remember { mutableStateOf(PersianDate.todayJdn()) }
    val todayJalali = remember(todayJdn) { PersianDate.jdnToJalali(todayJdn) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latest = PersianDate.todayJdn()
                if (latest != todayJdn) todayJdn = latest
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var viewYear by remember { mutableStateOf(todayJalali.y) }
    var viewMonth by remember { mutableStateOf(todayJalali.m) }
    var selectedJdn by remember { mutableStateOf(todayJdn) }
    var showYearView by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }

    val personalEvents by viewModel.personalEvents.collectAsState()
    val context = LocalContext.current

    val errorColor = MaterialTheme.colorScheme.error
    val primaryColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TodayCard(todayJdn = todayJdn, personalEvents = personalEvents)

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
                    IconButton(onClick = { showYearView = true }) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = "نمایش سالانه",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = { showJumpDialog = true }) {
                        Icon(
                            Icons.Filled.Event,
                            contentDescription = "پرش به تاریخ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        if (viewMonth <= 1) {
                            viewMonth = 12
                            viewYear -= 1
                        } else {
                            viewMonth -= 1
                        }
                    }) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "ماه قبل",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "${PersianDate.jalaliMonths[(viewMonth - 1).coerceIn(0, 11)]} ${PersianDate.faNum(viewYear)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = {
                        if (viewMonth >= 12) {
                            viewMonth = 1
                            viewYear += 1
                        } else {
                            viewMonth += 1
                        }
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
                                    val dayEvents = EventsRepo.eventsFor(jalali, hijri)
                                    val isHoliday = dayEvents.any { it.isHoliday }
                                    val hasRepoEvent = dayEvents.isNotEmpty()
                                    val hasPersonal = personalEvents.any {
                                        it.month == jalali.m && it.day == jalali.d
                                    }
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
                                                    colIndex == 6 || isHoliday -> errorColor
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                        // نقطه مناسبت: قرمز=تعطیل رسمی، اصلی=مناسبت مذهبی/ملی، طلایی=شخصی
                                        when {
                                            isHoliday -> Dot(color = errorColor)
                                            hasRepoEvent -> Dot(color = primaryColor)
                                            hasPersonal -> Dot(color = MaterialTheme.colorScheme.tertiary)
                                            else -> Spacer(modifier = Modifier.size(4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SelectedDayCard(
            selectedJdn = selectedJdn,
            personalEvents = personalEvents,
            onAddPersonalEvent = { showEventDialog = true },
            onRemovePersonalEvent = { viewModel.removePersonalEvent(it) }
        )
        Spacer(modifier = Modifier.height(76.dp))
    }

    // ---------- نمای سالانه ----------
    if (showYearView) {
        YearViewSheet(
            year = viewYear,
            todayJdn = todayJdn,
            onPick = { jdn ->
                val j = PersianDate.jdnToJalali(jdn)
                viewYear = j.y
                viewMonth = j.m
                selectedJdn = jdn
                showYearView = false
            },
            onDismiss = { showYearView = false }
        )
    }

    // ---------- گفتگوی پرش به تاریخ ----------
    if (showJumpDialog) {
        DateJumpDialog(
            onPick = { jdn ->
                val j = PersianDate.jdnToJalali(jdn)
                viewYear = j.y
                viewMonth = j.m
                selectedJdn = jdn
                showJumpDialog = false
            },
            onDismiss = { showJumpDialog = false }
        )
    }

    // ---------- گفتگوی افزودن مناسبت شخصی ----------
    if (showEventDialog) {
        var eventTitle by remember { mutableStateOf("") }
        var eventRemind by remember { mutableStateOf(true) }
        val dialogJalali = PersianDate.jdnToJalali(selectedJdn)
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text("افزودن مناسبت شخصی") },
            text = {
                Column {
                    Text(
                        text = "تاریخ: ${PersianDate.faJalali(dialogJalali)} — هر سال تکرار می‌شود",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = eventTitle,
                        onValueChange = { eventTitle = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("مثلاً تولد دوستم") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = eventRemind, onCheckedChange = { eventRemind = it })
                        Text(
                            text = "یادآوری با اعلان در روز مناسبت",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (eventTitle.isNotBlank()) {
                        viewModel.addPersonalEvent(eventTitle.trim(), dialogJalali.m, dialogJalali.d, eventRemind)
                        if (eventRemind) {
                            (context as? MainActivity)?.requestNotificationPermission()
                        }
                        showEventDialog = false
                    }
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showEventDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .padding(top = 2.dp)
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun TodayCard(todayJdn: Int, personalEvents: List<PersonalEvent>) {
    val context = LocalContext.current
    val jalali = PersianDate.jdnToJalali(todayJdn)
    val gregorian = PersianDate.jdnToGregorian(todayJdn)
    val hijri = PersianDate.jdnToHijri(todayJdn)
    val repoEvents = EventsRepo.eventsFor(jalali, hijri)
    val myEvents = personalEvents.filter { it.month == jalali.m && it.day == jalali.d }
    val isHoliday = repoEvents.any { it.isHoliday }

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
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    shareDate(context, todayJdn, repoEvents, myEvents)
                }) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = "اشتراک‌گذاری تاریخ امروز",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (isHoliday) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = "تعطیل رسمی",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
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
            Text(
                text = "فاز ماه: ${MoonInfo.moonPhase(todayJdn).name} — منزل ماه: ${MoonInfo.lunarMansionName(todayJdn)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            if (repoEvents.isNotEmpty() || myEvents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                repoEvents.forEach { event ->
                    EventRowItem(
                        event = event,
                        defaultColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                myEvents.forEach { event ->
                    Text(
                        text = "• ${event.title} (شخصی)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectedDayCard(
    selectedJdn: Int,
    personalEvents: List<PersonalEvent>,
    onAddPersonalEvent: () -> Unit,
    onRemovePersonalEvent: (String) -> Unit
) {
    val context = LocalContext.current
    val jalali = PersianDate.jdnToJalali(selectedJdn)
    val gregorian = PersianDate.jdnToGregorian(selectedJdn)
    val hijri = PersianDate.jdnToHijri(selectedJdn)
    val repoEvents = EventsRepo.eventsFor(jalali, hijri)
    val myEvents = personalEvents.filter { it.month == jalali.m && it.day == jalali.d }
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
            Text(
                text = "فاز ماه: ${MoonInfo.moonPhase(selectedJdn).name} — منزل ماه: ${MoonInfo.lunarMansionName(selectedJdn)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (repoEvents.isEmpty() && myEvents.isEmpty()) {
                Text(
                    text = if (isToday) {
                        "مناسبتی برای امروز ثبت نشده است"
                    } else {
                        "مناسبتی برای این روز ثبت نشده است"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    repoEvents.forEach { event ->
                        EventRowItem(
                            event = event,
                            defaultColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    myEvents.forEach { event ->
                        Text(
                            text = "• ${event.title} (شخصی)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // مناسبت‌های شخصی این روز با امکان حذف
            if (myEvents.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                myEvents.forEach { event ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "حذف «${event.title}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRemovePersonalEvent(event.id) }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "حذف مناسبت",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onAddPersonalEvent() }) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("مناسبت شخصی")
                }
                OutlinedButton(onClick = {
                    val title = if (repoEvents.isNotEmpty()) repoEvents.first().title
                    else "رویداد شخصی"
                    addToPhoneCalendar(context, selectedJdn, title)
                }) {
                    Icon(
                        Icons.Filled.Event,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تقویم گوشی")
                }
            }
        }
    }
}

/** نمایش یک مناسبت رسمی با رنگ و برچسب نوع مناسبت */
@Composable
private fun EventRowItem(
    event: EventsRepo.DayEvent,
    defaultColor: Color
) {
    val dotColor = when {
        event.isHoliday -> MaterialTheme.colorScheme.error
        event.type == EventsRepo.EventType.HOLIDAY_CELEBRATION -> MaterialTheme.colorScheme.primary
        event.type == EventsRepo.EventType.BIRTH -> MaterialTheme.colorScheme.primary
        event.type == EventsRepo.EventType.MARTYRDOM_DEATH -> MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.tertiary
    }
    val textColor = when {
        event.isHoliday -> MaterialTheme.colorScheme.error
        else -> defaultColor
    }
    val suffix = if (event.confidence == EventsRepo.EventConfidence.HISTORICAL_VARIANT) {
        " (${event.confidence.labelFa})"
    } else {
        ""
    }
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = "${event.title}$suffix",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (event.isHoliday) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
    }
}

/** متن اشتراک‌گذاری تاریخ و مناسبت‌ها */
private fun shareDate(
    context: Context,
    jdn: Int,
    repoEvents: List<EventsRepo.DayEvent>,
    personalEvents: List<PersonalEvent>
) {
    val jalali = PersianDate.jdnToJalali(jdn)
    val gregorian = PersianDate.jdnToGregorian(jdn)
    val hijri = PersianDate.jdnToHijri(jdn)
    val sb = StringBuilder()
    sb.append("تاریخ: ${PersianDate.weekdayName(jdn)} ${PersianDate.faJalali(jalali)}\n")
    sb.append("میلادی: ${PersianDate.faGregorian(gregorian)} | قمری: ${PersianDate.faHijri(hijri)}\n")
    sb.append("فاز ماه: ${MoonInfo.moonPhase(jdn).name} | منزل ماه: ${MoonInfo.lunarMansionName(jdn)}\n")
    val all = repoEvents.map { it.title } + personalEvents.map { "${it.title} (شخصی)" }
    if (all.isNotEmpty()) {
        sb.append("مناسبت‌ها:\n")
        sb.append(all.joinToString("\n") { "• $it" })
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری")) }
}

/** ثبت روز انتخاب‌شده در تقویم سیستم گوشی */
private fun addToPhoneCalendar(context: Context, jdn: Int, title: String) {
    val g = PersianDate.jdnToGregorian(jdn)
    val cal = java.util.Calendar.getInstance()
    cal.set(g.y, g.m - 1, g.d, 9, 0, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, cal.timeInMillis)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, cal.timeInMillis + 3600_000L)
        .putExtra(CalendarContract.Events.TITLE, title)
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(context, "برنامه تقویم روی گوشی پیدا نشد", Toast.LENGTH_SHORT).show()
        }
}
