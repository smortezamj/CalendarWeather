package com.calendarweather.app.rakat

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendarweather.app.calendar.PersianDate

/**
 * Full-screen Prayer Rakat Counter ("رکعت‌شمار") inspired by traditional Persian Islamic Mihrab architecture.
 * Supports both debounced manual touch counting and lifecycle-aware proximity sensor detection.
 */
@Composable
fun RakatCounterScreen(
    themeMode: Int,
    onBack: () -> Unit,
    applySafeInsets: Boolean = false,
    rakatViewModel: RakatViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val state by rakatViewModel.uiState.collectAsState()
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val palette = remember(isDark) { mihrabPalette(isDark) }

    var showSettings by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    // Register proximity sensor strictly when screen is resumed, mode is PROXIMITY, and session is COUNTING.
    ProximitySensorEffect(
        enabled = state.sensorInfo.available &&
            state.settings.mode == RakatCountMode.PROXIMITY &&
            state.session.status == RakatSessionStatus.COUNTING,
        onDistanceChanged = rakatViewModel::onProximityChanged,
        onPaused = rakatViewModel::onSensorPaused,
        onResumed = rakatViewModel::onSensorResumed
    )

    val session = state.session
    val isCompleted = session.isCompleted
    val isCounting = session.status == RakatSessionStatus.COUNTING
    val isPaused = session.status == RakatSessionStatus.PAUSED
    val manualEnabled = !isCompleted && !isPaused

    val mihrabHint = when {
        isCompleted -> "نماز تکمیل شد؛ برای شروع مجدد بازنشانی را بزنید"
        isPaused -> "شمارش متوقف است؛ برای ادامه دکمه ادامه را بزنید"
        state.settings.mode == RakatCountMode.PROXIMITY -> "حالت سنسور فعال است؛ هر چرخه یک گام (سجده/رکعت) ثبت می‌کند"
        else -> "با هر لمس محراب، یک گام از نماز ثبت می‌شود"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(palette.backdropTop, palette.backdropBottom))
            )
            .then(if (applySafeInsets) Modifier.windowInsetsPadding(WindowInsets.safeDrawing) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("rakat_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = palette.onCardText
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "رکعت‌شمار",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.onCardText
                    )
                    Text(
                        text = state.settings.mode.labelFa,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onCardMuted
                    )
                }
                IconButton(
                    onClick = { showSettings = true },
                    modifier = Modifier.testTag("rakat_settings_button")
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "تنظیمات رکعت‌شمار",
                        tint = palette.onCardText
                    )
                }
            }

            // Named prayer selector (Fajr, Dhuhr, Asr, Maghrib, Isha)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PrayerType.entries.chunked(2).forEach { rowPrayers ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rowPrayers.size == 1) {
                            Spacer(modifier = Modifier.weight(0.5f))
                        }
                        rowPrayers.forEach { prayer ->
                            val selected = session.prayerType == prayer
                            FilterChip(
                                selected = selected,
                                onClick = { rakatViewModel.selectPrayer(prayer) },
                                label = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = prayer.labelFa,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${PersianDate.faNum(prayer.totalRakats)} رکعت",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) palette.onPrimaryButton.copy(alpha = 0.88f) else palette.onCardMuted,
                                            maxLines = 1
                                        )
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primaryButton,
                                    selectedLabelColor = palette.onPrimaryButton,
                                    containerColor = palette.surfaceCard,
                                    labelColor = palette.onCardText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.surfaceCardBorder,
                                    selectedBorderColor = palette.goldPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("rakat_prayer_${prayer.name.lowercase()}")
                            )
                        }
                        if (rowPrayers.size == 1) {
                            Spacer(modifier = Modifier.weight(0.5f))
                        }
                    }
                }
            }

            // Status badge
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isCompleted) palette.outerFrame else palette.surfaceCard,
                border = BorderStroke(1.dp, if (isCompleted) palette.completedGlow else palette.surfaceCardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isCompleted -> Icons.Filled.CheckCircle
                            state.settings.mode == RakatCountMode.PROXIMITY -> Icons.Filled.Sensors
                            else -> Icons.Filled.TouchApp
                        },
                        contentDescription = null,
                        tint = if (isCompleted) palette.completedGlow else palette.goldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = session.status.labelFa,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) palette.creamText else palette.onCardText
                    )
                }
            }

            // Central Islamic Mihrab Frame
            RakatMihrabCanvas(
                prayerNameFa = session.prayerType.labelFa,
                currentRakat = session.currentRakat,
                currentSajdah = session.currentSajdah,
                sajdahLabelFa = session.sajdahLabelFa,
                totalRakats = session.totalRakats,
                completedSteps = session.completedSteps,
                totalSteps = session.totalSteps,
                status = session.status,
                countPulseId = state.countPulseId,
                palette = palette,
                interactionEnabled = manualEnabled,
                hintText = mihrabHint,
                onTapCount = rakatViewModel::onManualTouchCount,
                modifier = Modifier.testTag("rakat_mihrab_tap_area")
            )

            // Selected prayer / Rakat / Sajdah summary + overall progress bar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.surfaceCardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatCell(
                            label = "نماز انتخاب‌شده",
                            value = session.prayerType.labelFa,
                            palette = palette,
                            isCompactText = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        StatCell(
                            label = "شماره رکعت",
                            value = "${PersianDate.faNum(session.currentRakat)} از ${PersianDate.faNum(session.totalRakats)}",
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        StatCell(
                            label = "سجده (${session.sajdahLabelFa})",
                            value = PersianDate.faNum(session.currentSajdah),
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val progressPercent = (session.progressFraction * 100f).toInt()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "پیشرفت نماز: ${PersianDate.faNum(session.completedSteps)} از ${PersianDate.faNum(session.totalSteps)} گام",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onCardMuted
                            )
                            Text(
                                text = "${PersianDate.faNum(progressPercent)}٪",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isCompleted) palette.completedGlow else palette.onCardText
                            )
                        }
                        LinearProgressIndicator(
                            progress = { session.progressFraction },
                            color = if (isCompleted) palette.completedGlow else palette.goldPrimary,
                            trackColor = palette.surfaceCardBorder.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }

            // Proximity sensor status or completion message
            if (state.statusMessageFa != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = if (isCompleted) palette.outerFrame else palette.surfaceCard,
                    border = BorderStroke(1.dp, palette.goldPrimary.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = state.statusMessageFa ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCompleted) palette.creamText else palette.onCardText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            } else if (state.settings.mode == RakatCountMode.PROXIMITY || !state.sensorInfo.available) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceCard,
                    border = BorderStroke(1.dp, palette.surfaceCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Sensors,
                            contentDescription = null,
                            tint = palette.goldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "وضعیت سنسور مجاورت: ${state.sensorState.labelFa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                    }
                }
            }

            // Controls row: Start/Pause/Resume/New + Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        when {
                            isCompleted -> rakatViewModel.startNewSession()
                            isCounting -> rakatViewModel.pause()
                            else -> rakatViewModel.startOrResume()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primaryButton,
                        contentColor = palette.onPrimaryButton
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("rakat_primary_action")
                ) {
                    Icon(
                        imageVector = when {
                            isCompleted -> Icons.Filled.Refresh
                            isCounting -> Icons.Filled.Pause
                            else -> Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCompleted -> "شروع نماز جدید"
                            isCounting -> "توقف موقت"
                            isPaused -> "ادامه شمارش"
                            else -> "شروع شمارش"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (session.completedSteps > 0 && !isCompleted) {
                            showResetConfirm = true
                        } else {
                            rakatViewModel.startNewSession()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, palette.surfaceCardBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.onCardText),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("rakat_reset_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("بازنشانی")
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    // Resume unfinished session dialog
    if (state.showResumePrompt) {
        AlertDialog(
            onDismissRequest = { /* Require explicit user choice */ },
            title = { Text("ادامه نماز قبلی") },
            text = {
                Text(
                    "یک جلسه ناتمام برای ${session.prayerType.labelFa} ذخیره شده است (رکعت ${PersianDate.faNum(session.currentRakat)} از ${PersianDate.faNum(session.totalRakats)}، ${session.sajdahLabelFa} — گام ${PersianDate.faNum(session.completedSteps)} از ${PersianDate.faNum(session.totalSteps)}). مایل هستید از ادامه آن شمارش کنید یا از ابتدا شروع کنید؟"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { rakatViewModel.resumeSavedSession() },
                    modifier = Modifier.testTag("rakat_resume_confirm")
                ) {
                    Text("ادامه")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { rakatViewModel.discardSavedSession() },
                    modifier = Modifier.testTag("rakat_resume_restart")
                ) {
                    Text("شروع از ابتدا")
                }
            }
        )
    }

    // Accidental reset protection dialog
    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("بازنشانی شمارش") },
            text = { Text("آیا مطمئن هستید که می‌خواهید شمارش فعلی را صفر کنید؟") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    rakatViewModel.startNewSession()
                }) {
                    Text("بله، صفر شود")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showSettings) {
        RakatSettingsSheet(
            state = state,
            palette = palette,
            onDismiss = { showSettings = false },
            onModeChange = rakatViewModel::updateMode,
            onVibrationChange = rakatViewModel::updateVibration,
            onSensitivityChange = rakatViewModel::updateSensitivity,
            onCooldownChange = rakatViewModel::updateCooldownSeconds
        )
    }
}

@Composable
private fun StatCell(
    label: String,
    value: String,
    palette: MihrabPalette,
    modifier: Modifier = Modifier,
    isCompactText: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = if (isCompactText) 16.sp else 20.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onCardText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.onCardMuted,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProximitySensorEffect(
    enabled: Boolean,
    onDistanceChanged: (Float) -> Unit,
    onPaused: () -> Unit,
    onResumed: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(context, lifecycleOwner, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sm?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
            if (sm == null || sensor == null) {
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val distance = event.values.firstOrNull() ?: return
                        onDistanceChanged(distance)
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }

                var registered = false
                fun register() {
                    if (!registered) {
                        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
                        registered = true
                        onResumed()
                    }
                }

                fun unregister() {
                    if (registered) {
                        sm.unregisterListener(listener)
                        registered = false
                        onPaused()
                    }
                }

                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> register()
                        Lifecycle.Event.ON_PAUSE -> unregister()
                        else -> Unit
                    }
                }

                register()
                lifecycleOwner.lifecycle.addObserver(observer)

                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    unregister()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RakatSettingsSheet(
    state: RakatUiState,
    palette: MihrabPalette,
    onDismiss: () -> Unit,
    onModeChange: (RakatCountMode) -> Unit,
    onVibrationChange: (Boolean) -> Unit,
    onSensitivityChange: (RakatSensitivity) -> Unit,
    onCooldownChange: (Int) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "تنظیمات رکعت‌شمار",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Counting mode
            Text(
                text = "روش شمارش",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.settings.mode == RakatCountMode.MANUAL,
                    onClick = { onModeChange(RakatCountMode.MANUAL) },
                    label = { Text("دستی (لمس محراب)") }
                )
                FilterChip(
                    selected = state.settings.mode == RakatCountMode.PROXIMITY,
                    enabled = state.sensorInfo.available,
                    onClick = { onModeChange(RakatCountMode.PROXIMITY) },
                    label = { Text("خودکار (سنسور)") }
                )
            }

            // Vibration toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "لرزش هنگام شمارش",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "لرزش ملایم پس از ثبت هر گام (سجده/رکعت) و تکمیل نماز",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.settings.vibrationEnabled,
                    onCheckedChange = onVibrationChange
                )
            }

            // Proximity-only settings
            if (state.sensorInfo.available) {
                HorizontalDivider()
                Text(
                    text = "حساسیت تشخیص سنسور (پایداری زمانی)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RakatSensitivity.entries.forEach { sens ->
                        FilterChip(
                            selected = state.settings.sensitivity == sens,
                            onClick = { onSensitivityChange(sens) },
                            label = { Text(sens.labelFa) }
                        )
                    }
                }

                Text(
                    text = "وقفه ایمنی بین دو گام (جلوگیری از شمارش تکراری)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 12).forEach { seconds ->
                        FilterChip(
                            selected = state.settings.cooldownSeconds == seconds,
                            onClick = { onCooldownChange(seconds) },
                            label = { Text("${PersianDate.faNum(seconds)} ثانیه") }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Hardware diagnostics card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = palette.surfaceCard),
                border = BorderStroke(1.dp, palette.surfaceCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "وضعیت سخت‌افزاری سنسور مجاورت",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.onCardText
                    )
                    if (state.sensorInfo.available) {
                        val rangeStr = PersianDate.faDecimal(state.sensorInfo.maximumRangeCm.toDouble(), 1)
                        val typeStr = if (state.sensorInfo.isBinary) "دویی (نزدیک/دور)" else "پیوسته"
                        Text(
                            text = "موجود — حداکثر برد: $rangeStr سانتی‌متر — نوع: $typeStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                    } else {
                        Text(
                            text = "در این دستگاه سنسور مجاورت سخت‌افزاری یافت نشد. حالت دستی (لمس محراب) به‌طور کامل فعال است.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.onCardMuted
                        )
                    }
                }
            }

            // Persian usage guide & hardware limitations
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "راهنمای استفاده و محدودیت سنسور",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "• هر رکعت شامل ۳ گام متوالی است: شروع رکعت (سجده ثبت نشده)، سجده اول و سجده دوم؛ سپس با گام بعدی رکعت جدید آغاز می‌شود.\n" +
                                "• در حالت لمسی، با هر لمس مرکز محراب دقیقاً یک گام ثبت می‌شود و پس از تکمیل گام پایانی، شمارش متوقف می‌شود.\n" +
                                "• در حالت سنسور مجاورت، هر چرخه کامل نزدیک‌شدن و فاصله‌گرفتن فقط یک گام را پس از وقفه ایمنی شمارش می‌کند.\n" +
                                "• توجه: دقت سنسور مجاورت به سخت‌افزار گوشی، قاب یا نور محیط وابسته است. در صورت نیاز از حالت لمسی استفاده کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            }
        }
    }
}
