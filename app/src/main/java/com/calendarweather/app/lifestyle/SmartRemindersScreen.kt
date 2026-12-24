package com.calendarweather.app.lifestyle

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.notify.SmartReminderWorker
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
import com.calendarweather.app.premium.PremiumManager
import java.util.Calendar
import java.util.UUID

/**
 * Modular Smart Reminders screen (Premium module C) with full ONCE / DAILY / WEEKLY
 * repeat selection, multi-weekday picking, edit/delete, validation, and honest
 * scheduling vs delivery status display.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartRemindersScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val unlocked = entitlement.activeEntitlementIds.contains(PremiumManager.PLAN_ALL_ACCESS) ||
        entitlement.activeEntitlementIds.contains(PremiumFeature.SMART_REMINDERS.id)
    val store = remember(context) { LifestyleStore(context) }

    var reminders by remember { mutableStateOf(store.loadReminders()) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var selectedHour by remember { mutableIntStateOf(8) }
    var selectedMinute by remember { mutableIntStateOf(0) }
    var selectedRepeat by remember { mutableStateOf(ReminderRepeat.DAILY) }
    var selectedWeekdays by remember { mutableStateOf(setOf(Calendar.SATURDAY)) }
    val todayJdn = remember { PersianDate.todayJdn() }
    var selectedDateJdn by remember { mutableIntStateOf(todayJdn) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember { mutableStateOf(SmartReminderWorker.hasNotificationPermission(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    fun resetForm() {
        editingId = null
        title = ""
        selectedHour = 8
        selectedMinute = 0
        selectedRepeat = ReminderRepeat.DAILY
        selectedWeekdays = setOf(Calendar.SATURDAY)
        selectedDateJdn = PersianDate.todayJdn()
        validationError = null
    }

    fun loadIntoForm(item: SmartReminder) {
        editingId = item.id
        title = item.title
        selectedHour = item.hour
        selectedMinute = item.minute
        selectedRepeat = item.repeat
        selectedWeekdays = if (item.selectedWeekdays.isEmpty()) setOf(Calendar.SATURDAY) else item.selectedWeekdays
        selectedDateJdn = item.scheduledDateJdn ?: PersianDate.todayJdn()
        validationError = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reminders_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "یادآورهای هوشمند",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.SMART_REMINDERS,
                onOpenPremium = onOpenPremium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "پیش‌نمایش ساختار ماژول",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "• زمان‌بندی دقیق یک‌بار (با غیرفعال‌سازی خودکار پس از ارسال)، روزانه و هفتگی با انتخاب چند روز هفته",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• استفاده از WorkManager با شناسه یکتا برای جلوگیری از تکرار و مصرف اضافی باتری",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• احترام کامل به مجوز اعلان اندروید ۱۳ به بالا",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "مجوز اعلان غیرفعال است؛ یادآور فقط زمان‌بندی می‌شود و تا زمان دادن مجوز نمایش داده نمی‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Text("فعال‌سازی")
                        }
                    }
                }
            }

            // Create / Edit Form
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (editingId == null) "افزودن یادآور جدید" else "ویرایش یادآور",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (editingId != null) {
                            TextButton(onClick = { resetForm() }) { Text("انصراف از ویرایش") }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it.take(80)
                            validationError = null
                        },
                        label = { Text("عنوان یادآور") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reminder_title_input")
                    )

                    // Repeat mode selector (Persian)
                    Text("نوع تکرار", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReminderRepeat.entries.forEach { repeat ->
                            FilterChip(
                                selected = selectedRepeat == repeat,
                                onClick = {
                                    selectedRepeat = repeat
                                    validationError = null
                                },
                                label = { Text(repeat.labelFa) },
                                modifier = Modifier.testTag("reminder_repeat_${repeat.name.lowercase()}")
                            )
                        }
                    }

                    // Date selector for ONCE
                    if (selectedRepeat == ReminderRepeat.ONCE) {
                        val jalali = remember(selectedDateJdn) { PersianDate.jdnToJalali(selectedDateJdn) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "تاریخ: ${PersianDate.weekdayName(selectedDateJdn)}، ${PersianDate.faJalali(jalali)}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = {
                                val minJdn = PersianDate.todayJdn()
                                if (selectedDateJdn > minJdn) selectedDateJdn -= 1
                                validationError = null
                            }) { Text("روز قبل") }
                            OutlinedButton(onClick = {
                                selectedDateJdn += 1
                                validationError = null
                            }) { Text("روز بعد") }
                        }
                    }

                    // Multi-weekday selector for WEEKLY
                    if (selectedRepeat == ReminderRepeat.WEEKLY) {
                        Text("روزهای هفته (چندانتخابی)", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ReminderScheduler.persianWeekdays.forEach { (dayConst, label) ->
                                val isSelected = dayConst in selectedWeekdays
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedWeekdays = if (isSelected) {
                                            selectedWeekdays - dayConst
                                        } else {
                                            selectedWeekdays + dayConst
                                        }
                                        validationError = null
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("reminder_day_$dayConst")
                                )
                            }
                        }
                        Text(
                            text = "انتخاب‌شده: ${ReminderScheduler.formatWeekdaysFa(selectedWeekdays)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Hour & Minute steppers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ساعت: ${ReminderScheduler.formatTimeFa(selectedHour, selectedMinute)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { selectedHour = (selectedHour + 23) % 24 }) { Text("س-") }
                        OutlinedButton(onClick = { selectedHour = (selectedHour + 1) % 24 }) { Text("س+") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "دقیقه: ${PersianDate.faNum(selectedMinute).padStart(2, '۰')}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { selectedMinute = (selectedMinute + 55) % 60 }) { Text("د-") }
                        OutlinedButton(onClick = { selectedMinute = (selectedMinute + 5) % 60 }) { Text("د+") }
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPermission) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            val now = System.currentTimeMillis()
                            val candidate = SmartReminder(
                                id = editingId ?: UUID.randomUUID().toString(),
                                title = title.trim(),
                                hour = selectedHour,
                                minute = selectedMinute,
                                repeat = selectedRepeat,
                                enabled = true,
                                selectedWeekdays = if (selectedRepeat == ReminderRepeat.WEEKLY) selectedWeekdays else emptySet(),
                                scheduledDateJdn = if (selectedRepeat == ReminderRepeat.ONCE) selectedDateJdn else null,
                                completed = false,
                                lastDeliveredAtMillis = null
                            )
                            val error = ReminderScheduler.validate(candidate, now)
                            if (error != null) {
                                validationError = error
                                return@Button
                            }
                            val nextList = if (editingId == null) {
                                reminders + candidate
                            } else {
                                reminders.map { if (it.id == editingId) candidate else it }
                            }
                            reminders = nextList
                            store.saveReminders(nextList)
                            SmartReminderWorker.scheduleReminder(context, candidate, now)
                            resetForm()
                        },
                        modifier = Modifier.fillMaxWidth().testTag("reminder_save_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (editingId == null) "زمان‌بندی یادآور" else "ذخیره تغییرات")
                    }
                }
            }

            // Saved reminders list
            reminders.forEach { item ->
                val statusText = when {
                    item.completed && item.repeat == ReminderRepeat.ONCE -> "انجام و غیرفعال شد"
                    !item.enabled -> "غیرفعال"
                    !hasPermission -> "زمان‌بندی‌شده (نیازمند مجوز اعلان)"
                    else -> "زمان‌بندی‌شده"
                }
                val detailText = buildString {
                    append(ReminderScheduler.formatTimeFa(item.hour, item.minute))
                    append(" • ")
                    append(item.repeat.labelFa)
                    if (item.repeat == ReminderRepeat.WEEKLY) {
                        append(" (")
                        append(ReminderScheduler.formatWeekdaysFa(item.selectedWeekdays))
                        append(")")
                    } else if (item.repeat == ReminderRepeat.ONCE && item.scheduledDateJdn != null) {
                        append(" (")
                        append(PersianDate.faJalali(PersianDate.jdnToJalali(item.scheduledDateJdn)))
                        append(")")
                    }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (item.enabled && !item.completed) Icons.Filled.NotificationsActive
                                else Icons.Filled.NotificationsOff,
                                contentDescription = null,
                                tint = if (item.enabled && !item.completed) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.Bold)
                                Text(
                                    detailText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.completed) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Switch(
                                checked = item.enabled && !item.completed,
                                onCheckedChange = { enabled ->
                                    val updated = item.copy(
                                        enabled = enabled,
                                        completed = if (enabled) false else item.completed
                                    )
                                    val next = reminders.map { if (it.id == item.id) updated else it }
                                    reminders = next
                                    store.saveReminders(next)
                                    if (enabled) {
                                        SmartReminderWorker.scheduleReminder(context, updated)
                                    } else {
                                        SmartReminderWorker.cancelReminder(context, updated.id)
                                    }
                                }
                            )
                            IconButton(onClick = { loadIntoForm(item) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "ویرایش یادآور")
                            }
                            IconButton(onClick = {
                                val next = reminders.filterNot { it.id == item.id }
                                reminders = next
                                store.saveReminders(next)
                                SmartReminderWorker.cancelReminder(context, item.id)
                                if (editingId == item.id) resetForm()
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف یادآور", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
