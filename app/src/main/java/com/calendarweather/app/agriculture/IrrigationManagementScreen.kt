package com.calendarweather.app.agriculture

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.notify.SmartReminderWorker
import java.util.Locale

/**
 * Free Persian RTL Agriculture Irrigation Management screen («مدیریت آبیاری»).
 * Supports creating/editing/deleting schedules (with confirmation), automatic next-date
 * and overdue calculations, completing events with history tracking, and WorkManager
 * reminders (never scheduled when [isDemoMode] is true).
 */
@Composable
fun IrrigationManagementScreen(
    onBack: () -> Unit,
    isDemoMode: Boolean = false,
    irrigationViewModel: IrrigationViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val controller = remember(irrigationViewModel, isDemoMode) {
        if (isDemoMode) irrigationViewModel.createDemoController() else irrigationViewModel.controller
    }
    val schedules by controller.schedules.collectAsState()
    val history by controller.history.collectAsState()
    val todayJdn = remember { PersianDate.todayJdn() }

    val summaries = remember(schedules, todayJdn) {
        IrrigationCalculator.summarizeAll(schedules, todayJdn)
    }
    val overdue = remember(summaries) { summaries.filter { it.status == IrrigationStatus.OVERDUE } }
    val dueToday = remember(summaries) { summaries.filter { it.status == IrrigationStatus.DUE_TODAY } }
    val upcoming = remember(summaries) { summaries.filter { it.status == IrrigationStatus.UPCOMING } }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingSchedule by remember { mutableStateOf<IrrigationSchedule?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<IrrigationSchedule?>(null) }
    var completeCandidate by remember { mutableStateOf<IrrigationSchedule?>(null) }
    var deleteHistoryCandidate by remember { mutableStateOf<IrrigationHistoryEntry?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "مجوز اعلان فعال نشد؛ برنامه آبیاری ذخیره می‌شود ولی یادآور ارسال نخواهد شد.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = {
                        editingSchedule = null
                        showAddDialog = true
                    },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("برنامه جدید") },
                    modifier = Modifier.testTag("irrigation_add_button")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("irrigation_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "مدیریت آبیاری",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDemoMode) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = if (isDemoMode) "آزمایشی" else "رایگان",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDemoMode) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "برنامه‌ریزی نوبت‌ها، پیگیری تأخیر و ثبت سوابق آبیاری",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isDemoMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "حالت پیش‌نمایش آزمایشی فعال است: تغییرات ذخیره نمی‌شوند و اعلان واقعی ارسال نمی‌گردد.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Tabs: Schedules / History
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("برنامه‌ها (${PersianDate.faNum(schedules.size)})") },
                    icon = { Icon(Icons.Filled.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("irrigation_tab_schedules")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("تاریخچه (${PersianDate.faNum(history.size)})") },
                    icon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("irrigation_tab_history")
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        IrrigationSummaryStrip(
                            overdueCount = overdue.size,
                            todayCount = dueToday.size,
                            upcomingCount = upcoming.size
                        )
                    }

                    if (summaries.isEmpty()) {
                        item {
                            EmptyIrrigationCard(
                                title = "هنوز برنامه آبیاری ثبت نشده است",
                                body = "برای مدیریت منظم مزرعه یا باغ خود، با دکمه «برنامه جدید» اولین برنامه آبیاری را اضافه کنید.",
                                actionLabel = "افزودن برنامه آبیاری",
                                onAction = {
                                    editingSchedule = null
                                    showAddDialog = true
                                }
                            )
                        }
                    } else {
                        if (overdue.isNotEmpty()) {
                            item { SectionHeader("نوبت‌های عقب‌افتاده", MaterialTheme.colorScheme.error) }
                            items(overdue, key = { "overdue_${it.schedule.id}" }) { summary ->
                                IrrigationScheduleCard(
                                    summary = summary,
                                    onComplete = { completeCandidate = summary.schedule },
                                    onEdit = {
                                        editingSchedule = summary.schedule
                                        showAddDialog = true
                                    },
                                    onDelete = { deleteCandidate = summary.schedule }
                                )
                            }
                        }

                        if (dueToday.isNotEmpty()) {
                            item { SectionHeader("برنامه آبیاری امروز", MaterialTheme.colorScheme.primary) }
                            items(dueToday, key = { "today_${it.schedule.id}" }) { summary ->
                                IrrigationScheduleCard(
                                    summary = summary,
                                    onComplete = { completeCandidate = summary.schedule },
                                    onEdit = {
                                        editingSchedule = summary.schedule
                                        showAddDialog = true
                                    },
                                    onDelete = { deleteCandidate = summary.schedule }
                                )
                            }
                        }

                        if (upcoming.isNotEmpty()) {
                            item { SectionHeader("برنامه‌های آینده", MaterialTheme.colorScheme.onSurfaceVariant) }
                            items(upcoming, key = { "upcoming_${it.schedule.id}" }) { summary ->
                                IrrigationScheduleCard(
                                    summary = summary,
                                    onComplete = { completeCandidate = summary.schedule },
                                    onEdit = {
                                        editingSchedule = summary.schedule
                                        showAddDialog = true
                                    },
                                    onDelete = { deleteCandidate = summary.schedule }
                                )
                            }
                        }
                    }

                    item { IrrigationDisclaimerCard() }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (history.isEmpty()) {
                        item {
                            EmptyIrrigationCard(
                                title = "تاریخچه آبیاری خالی است",
                                body = "هر زمان نوبت یک برنامه آبیاری را «انجام شد» بزنید، سابقه تاریخ و مدت آن اینجا ثبت می‌شود."
                            )
                        }
                    } else {
                        items(history, key = { it.id }) { entry ->
                            IrrigationHistoryCard(
                                entry = entry,
                                onDelete = { deleteHistoryCandidate = entry }
                            )
                        }
                    }
                    item { IrrigationDisclaimerCard() }
                }
            }
        }
    }

    // Add / Edit Schedule Dialog
    if (showAddDialog) {
        IrrigationEditorDialog(
            initial = editingSchedule,
            todayJdn = todayJdn,
            onDismiss = {
                showAddDialog = false
                editingSchedule = null
            },
            onSave = { schedule ->
                val saved = controller.addOrUpdate(schedule)
                if (saved) {
                    if (!isDemoMode && schedule.reminderEnabled &&
                        !SmartReminderWorker.hasNotificationPermission(context) &&
                        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    Toast.makeText(
                        context,
                        if (editingSchedule == null) "برنامه آبیاری اضافه شد" else "برنامه آبیاری ویرایش شد",
                        Toast.LENGTH_SHORT
                    ).show()
                    showAddDialog = false
                    editingSchedule = null
                } else {
                    Toast.makeText(context, "لطفاً اطلاعات ورودی را بررسی کنید", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Complete Irrigation Dialog
    completeCandidate?.let { target ->
        CompleteIrrigationDialog(
            schedule = target,
            todayJdn = todayJdn,
            onDismiss = { completeCandidate = null },
            onConfirm = { duration, notes ->
                controller.markCompleted(
                    scheduleId = target.id,
                    completedJdn = todayJdn,
                    durationMinutes = duration,
                    notes = notes
                )
                completeCandidate = null
                Toast.makeText(
                    context,
                    "آبیاری «${target.fieldName}» ثبت شد و تاریخ بعدی به‌روزرسانی گردید",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Delete Schedule Confirmation Dialog
    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف برنامه آبیاری") },
            text = {
                Text("آیا از حذف برنامه «${target.fieldName}» اطمینان دارید؟ تاریخچه ثبت‌شده قبلی حذف نخواهد شد.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        controller.delete(target.id)
                        deleteCandidate = null
                        Toast.makeText(context, "برنامه حذف شد", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("irrigation_confirm_delete_button")
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("انصراف")
                }
            }
        )
    }

    // Delete History Entry Confirmation Dialog
    deleteHistoryCandidate?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteHistoryCandidate = null },
            title = { Text("حذف رکورد تاریخچه") },
            text = { Text("آیا سابقه آبیاری «${entry.fieldName}» حذف شود؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        controller.deleteHistoryEntry(entry.id)
                        deleteHistoryCandidate = null
                    }
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteHistoryCandidate = null }) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun IrrigationSummaryStrip(
    overdueCount: Int,
    todayCount: Int,
    upcomingCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatCard(
            label = "عقب‌افتاده",
            count = overdueCount,
            containerColor = if (overdueCount > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (overdueCount > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        SummaryStatCard(
            label = "امروز",
            count = todayCount,
            containerColor = if (todayCount > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (todayCount > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        SummaryStatCard(
            label = "آینده",
            count = upcomingCount,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SummaryStatCard(
    label: String,
    count: Int,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = PersianDate.faNum(count),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
    )
}

@Composable
private fun IrrigationScheduleCard(
    summary: IrrigationTaskSummary,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val schedule = summary.schedule
    val nextDateText = remember(summary.nextIrrigationJdn) {
        PersianDate.faJalali(PersianDate.jdnToJalali(summary.nextIrrigationJdn))
    }
    val lastDateText = remember(schedule.lastIrrigationJdn) {
        PersianDate.faJalali(PersianDate.jdnToJalali(schedule.lastIrrigationJdn))
    }
    val remainingText = when {
        summary.remainingDays < 0 -> "${PersianDate.faNum(-summary.remainingDays)} روز عقب‌افتاده"
        summary.remainingDays == 0 -> "نوبت آبیاری امروز"
        else -> "${PersianDate.faNum(summary.remainingDays)} روز باقی‌مانده"
    }
    val statusBg = when (summary.status) {
        IrrigationStatus.OVERDUE -> MaterialTheme.colorScheme.errorContainer
        IrrigationStatus.DUE_TODAY -> MaterialTheme.colorScheme.primaryContainer
        IrrigationStatus.UPCOMING -> MaterialTheme.colorScheme.secondaryContainer
    }
    val statusFg = when (summary.status) {
        IrrigationStatus.OVERDUE -> MaterialTheme.colorScheme.onErrorContainer
        IrrigationStatus.DUE_TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
        IrrigationStatus.UPCOMING -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("irrigation_card_${schedule.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = schedule.fieldName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${schedule.cropType.labelFa} • ${schedule.soilType.labelFa}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(shape = RoundedCornerShape(10.dp), color = statusBg) {
                    Text(
                        text = remainingText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "بعدی: $nextDateText",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    text = "بازه: هر ${PersianDate.faNum(schedule.intervalDays)} روز",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "آخرین آبیاری: $lastDateText • مدت: ${PersianDate.faNum(schedule.durationMinutes)} دقیقه",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (schedule.reminderEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    val timeStr = String.format(Locale.US, "%02d:%02d", schedule.reminderHour, schedule.reminderMinute)
                    Text(
                        text = "یادآور فعال ساعت ${PersianDate.faTime(timeStr)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (schedule.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = schedule.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("irrigation_complete_${schedule.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("انجام شد")
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("irrigation_edit_${schedule.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "ویرایش برنامه")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("irrigation_delete_${schedule.id}")
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "حذف برنامه",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun IrrigationHistoryCard(
    entry: IrrigationHistoryEntry,
    onDelete: () -> Unit
) {
    val dateText = remember(entry.irrigatedJdn) {
        PersianDate.faJalali(PersianDate.jdnToJalali(entry.irrigatedJdn))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.fieldName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${entry.cropLabelFa} • $dateText • ${PersianDate.faNum(entry.durationMinutes)} دقیقه",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.notes.isNotBlank()) {
                    Text(
                        text = entry.notes,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "حذف سابقه",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyIrrigationCard(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.WaterDrop,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(onClick = onAction) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
private fun IrrigationDisclaimerCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = IrrigationCalculator.DISCLAIMER_FA,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IrrigationEditorDialog(
    initial: IrrigationSchedule?,
    todayJdn: Int,
    onDismiss: () -> Unit,
    onSave: (IrrigationSchedule) -> Unit
) {
    var fieldName by remember(initial) { mutableStateOf(initial?.fieldName.orEmpty()) }
    var cropType by remember(initial) { mutableStateOf(initial?.cropType ?: CropType.ORCHARD) }
    var soilType by remember(initial) { mutableStateOf(initial?.soilType ?: SoilType.LOAM) }
    var intervalText by remember(initial) {
        mutableStateOf((initial?.intervalDays ?: cropType.suggestedIntervalDays).toString())
    }
    var durationText by remember(initial) {
        mutableStateOf((initial?.durationMinutes ?: 60).toString())
    }
    var daysAgoText by remember(initial) {
        val diff = if (initial != null) (todayJdn - initial.lastIrrigationJdn).coerceAtLeast(0) else 0
        mutableStateOf(diff.toString())
    }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }
    var reminderEnabled by remember(initial) { mutableStateOf(initial?.reminderEnabled ?: false) }
    var reminderHourText by remember(initial) { mutableStateOf((initial?.reminderHour ?: 7).toString()) }
    var reminderMinuteText by remember(initial) { mutableStateOf((initial?.reminderMinute ?: 0).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "افزودن برنامه آبیاری" else "ویرایش برنامه آبیاری")
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fieldName,
                    onValueChange = {
                        fieldName = it
                        errorText = null
                    },
                    label = { Text("نام زمین / باغ") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("irrigation_field_name_input")
                )

                Text("نوع محصول", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CropType.entries.forEach { crop ->
                        FilterChip(
                            selected = cropType == crop,
                            onClick = {
                                cropType = crop
                                if (initial == null) {
                                    intervalText = crop.suggestedIntervalDays.toString()
                                }
                            },
                            label = { Text(crop.labelFa) }
                        )
                    }
                }
                Text(
                    text = cropType.waterNeedNoteFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("بافت خاک", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoilType.entries.forEach { soil ->
                        FilterChip(
                            selected = soilType == soil,
                            onClick = { soilType = soil },
                            label = { Text(soil.labelFa) }
                        )
                    }
                }
                Text(
                    text = soilType.retentionNoteFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalText,
                        onValueChange = { intervalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("بازه (روز)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("مدت (دقیقه)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = daysAgoText,
                    onValueChange = { daysAgoText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("آخرین آبیاری چند روز پیش؟ (۰ = امروز)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(240) },
                    label = { Text("یادداشت اختیاری") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("یادآور خودکار نوبت آبیاری", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }

                if (reminderEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = reminderHourText,
                            onValueChange = { reminderHourText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("ساعت (۰ تا ۲۳)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reminderMinuteText,
                            onValueChange = { reminderMinuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("دقیقه (۰ تا ۵۹)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (errorText != null) {
                    Text(
                        text = errorText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedName = fieldName.trim()
                    val interval = intervalText.toIntOrNull()
                    val duration = durationText.toIntOrNull()
                    val daysAgo = daysAgoText.toIntOrNull() ?: 0
                    val hour = (reminderHourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val minute = (reminderMinuteText.toIntOrNull() ?: 0).coerceIn(0, 59)

                    when {
                        trimmedName.isBlank() -> errorText = "نام زمین یا باغ را وارد کنید."
                        interval == null || interval !in 1..365 -> errorText = "بازه آبیاری باید بین ۱ تا ۳۶۵ روز باشد."
                        duration == null || duration !in 1..1440 -> errorText = "مدت آبیاری باید بین ۱ تا ۱۴۴۰ دقیقه باشد."
                        else -> {
                            val schedule = (initial ?: IrrigationSchedule(
                                fieldName = trimmedName,
                                cropType = cropType,
                                soilType = soilType,
                                lastIrrigationJdn = todayJdn - daysAgo.coerceIn(0, 3650),
                                intervalDays = interval,
                                durationMinutes = duration
                            )).copy(
                                fieldName = trimmedName,
                                cropType = cropType,
                                soilType = soilType,
                                lastIrrigationJdn = todayJdn - daysAgo.coerceIn(0, 3650),
                                intervalDays = interval,
                                durationMinutes = duration,
                                notes = notes.trim(),
                                reminderEnabled = reminderEnabled,
                                reminderHour = hour,
                                reminderMinute = minute
                            )
                            onSave(schedule)
                        }
                    }
                },
                modifier = Modifier.testTag("irrigation_save_button")
            ) {
                Text("ذخیره")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}

@Composable
private fun CompleteIrrigationDialog(
    schedule: IrrigationSchedule,
    todayJdn: Int,
    onDismiss: () -> Unit,
    onConfirm: (durationMinutes: Int, notes: String) -> Unit
) {
    var durationText by remember(schedule) { mutableStateOf(schedule.durationMinutes.toString()) }
    var noteText by remember(schedule) { mutableStateOf("") }
    val todayText = remember(todayJdn) { PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت انجام آبیاری") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ثبت برای «${schedule.fieldName}» در تاریخ $todayText. نوبت بعدی به‌طور خودکار ${PersianDate.faNum(schedule.intervalDays)} روز بعد تنظیم می‌شود.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("مدت واقعی آبیاری (دقیقه)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(240) },
                    label = { Text("یادداشت اختیاری (مثلاً وضعیت خاک)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val minutes = (durationText.toIntOrNull() ?: schedule.durationMinutes).coerceIn(1, 1440)
                    onConfirm(minutes, noteText.trim())
                },
                modifier = Modifier.testTag("irrigation_confirm_complete_button")
            ) {
                Text("ثبت نهایی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف")
            }
        }
    )
}
