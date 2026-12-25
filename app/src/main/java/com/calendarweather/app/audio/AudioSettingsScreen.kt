package com.calendarweather.app.audio

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.notify.SmartReminderWorker

/**
 * Dedicated free Audio Settings screen («تنظیمات اذان و پخش صوتی»).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioSettingsScreen(
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    audioViewModel: IslamicAudioViewModel = viewModel()
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val settings by audioViewModel.settings.collectAsState()
    val catalog by audioViewModel.catalog.collectAsState()
    val playbackState by audioViewModel.playbackState.collectAsState()
    val statusMessage by audioViewModel.statusMessage.collectAsState()
    val scheduleReport by audioViewModel.scheduleReport.collectAsState()
    val prayerState by mainViewModel.prayer.collectAsState()
    val city by mainViewModel.city.collectAsState()

    val adhanTracks = remember(catalog) { catalog.tracks.filter { it.category == AudioCategory.ADHAN } }
    val quranTracks = remember(catalog) { catalog.tracks.filter { it.category == AudioCategory.QURAN } }
    val hasNotificationPermission = SmartReminderWorker.hasNotificationPermission(context)
    val exactAlarmAllowed = AudioAlarmScheduler.canScheduleExactAlarms(context)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(
                context,
                "مجوز اعلان فعال نشد؛ برای اطلاع‌رسانی اذان آن را فعال کنید.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        audioViewModel.clearStatusMessage()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("audio_settings_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column {
                Text(
                    text = "تنظیمات اذان و پخش صوتی",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "رایگان • کنترل مستقل هر نماز، حجم صدا و مجوزهای سیستم",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Master switch + test playback
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "فعال‌سازی پخش خودکار اذان",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "بر پایه اوقات شرعی ${city.name} (روش محاسبه دانشگاه تهران)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.masterAdhanEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    audioViewModel.updateSettings { it.copy(masterAdhanEnabled = enabled) }
                                    audioViewModel.reconcileAlarms(prayerState.data, city.name)
                                },
                                modifier = Modifier.testTag("audio_master_switch")
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { audioViewModel.testAdhanPlayback() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("audio_test_play_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تست پخش اذان")
                            }
                            OutlinedButton(
                                onClick = { audioViewModel.stopPlayback() },
                                enabled = playbackState.status == PlaybackStatus.PLAYING || playbackState.status == PlaybackStatus.PAUSED
                            ) {
                                Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("توقف")
                            }
                        }
                        OutlinedButton(
                            onClick = { audioViewModel.reconcileAlarms(prayerState.data, city.name) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("بازمحاسبه زمان‌بندی (${PersianDate.faNum(scheduleReport.scheduledCount)} رویداد)")
                        }
                    }
                }
            }

            // Volume Controls
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("تنظیم جداگانه حجم صدا", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "حجم صدای اذان: ${PersianDate.faNum((settings.adhanVolume * 100).toInt())}٪",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = settings.adhanVolume,
                            onValueChange = { v -> audioViewModel.updateSettings { it.copy(adhanVolume = v) } }
                        )
                        Text(
                            text = "حجم صدای قرآن و ادعیه: ${PersianDate.faNum((settings.quranVolume * 100).toInt())}٪",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = settings.quranVolume,
                            onValueChange = { v -> audioViewModel.updateSettings { it.copy(quranVolume = v) } }
                        )
                        Text(
                            text = "اذان پیش‌فرض:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            adhanTracks.forEach { track ->
                                FilterChip(
                                    selected = settings.defaultAdhanTrackId == track.id,
                                    onClick = {
                                        audioViewModel.updateSettings { it.copy(defaultAdhanTrackId = track.id) }
                                    },
                                    label = { Text(track.titleFa) }
                                )
                            }
                        }
                    }
                }
            }

            // Per-prayer settings
            item {
                Text(
                    text = "تنظیم مستقل نمازهای پنج‌گانه",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            items(PrayerAudioSlot.entries, key = { it.name }) { slot ->
                val cfg = settings.settingFor(slot)
                val cleanTime = slot.cleanTimeFrom(prayerState.data)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("نماز ${slot.labelFa}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (cleanTime != null) "ساعت امروز: ${PersianDate.faTime(cleanTime)}" else "زمان نامشخص",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("اذان", style = MaterialTheme.typography.labelSmall)
                                Spacer(modifier = Modifier.width(4.dp))
                                Switch(
                                    checked = cfg.adhanEnabled,
                                    onCheckedChange = { enabled ->
                                        audioViewModel.updatePrayerSetting(cfg.copy(adhanEnabled = enabled))
                                    }
                                )
                            }
                        }

                        if (cfg.adhanEnabled && adhanTracks.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                adhanTracks.forEach { track ->
                                    val selected = (cfg.adhanTrackId ?: settings.defaultAdhanTrackId) == track.id
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            audioViewModel.updatePrayerSetting(cfg.copy(adhanTrackId = track.id))
                                        },
                                        label = { Text(track.titleFa) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("تلاوت قرآن پیش از اذان", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            Switch(
                                checked = cfg.quranBeforeEnabled,
                                onCheckedChange = { enabled ->
                                    audioViewModel.updatePrayerSetting(cfg.copy(quranBeforeEnabled = enabled))
                                }
                            )
                        }

                        if (cfg.quranBeforeEnabled) {
                            Text("فاصله زمانی پیش از اذان:", style = MaterialTheme.typography.labelSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QuranLeadInterval.entries.forEach { interval ->
                                    FilterChip(
                                        selected = cfg.quranLeadMinutes == interval.minutes,
                                        onClick = {
                                            audioViewModel.updatePrayerSetting(
                                                cfg.copy(
                                                    quranLeadMinutes = interval.minutes,
                                                    quranMaxDurationMinutes = cfg.quranMaxDurationMinutes.coerceAtMost(interval.minutes)
                                                )
                                            )
                                        },
                                        label = { Text(interval.labelFa) }
                                    )
                                }
                            }
                            Text(
                                text = "حداکثر مدت پخش قرآن: ${PersianDate.faNum(cfg.quranMaxDurationMinutes)} دقیقه",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Slider(
                                value = cfg.quranMaxDurationMinutes.toFloat(),
                                onValueChange = { v ->
                                    audioViewModel.updatePrayerSetting(
                                        cfg.copy(quranMaxDurationMinutes = v.toInt().coerceIn(1, cfg.quranLeadMinutes))
                                    )
                                },
                                valueRange = 1f..cfg.quranLeadMinutes.toFloat()
                            )
                            if (quranTracks.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    quranTracks.forEach { qt ->
                                        FilterChip(
                                            selected = cfg.quranTrackId == qt.id,
                                            onClick = {
                                                audioViewModel.updatePrayerSetting(cfg.copy(quranTrackId = qt.id))
                                            },
                                            label = { Text(qt.titleFa) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Permissions & Android system restrictions status
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "وضعیت مجوزها و محدودیت‌های اندروید",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        PermissionStatusRow(
                            title = "مجوز اعلان‌ها",
                            granted = hasNotificationPermission,
                            icon = Icons.Filled.NotificationsActive
                        )
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("فعال‌سازی مجوز اعلان")
                            }
                        }
                        PermissionStatusRow(
                            title = "مجوز آلارم دقیق (Exact Alarm)",
                            granted = exactAlarmAllowed,
                            icon = Icons.Filled.Alarm
                        )
                        if (!exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(
                                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("باز کردن تنظیمات آلارم دقیق")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "برخی گوشی‌ها در حالت ذخیره انرژی (Doze) یا بهینه‌سازی باتری ممکن است پخش خودکار پس‌زمینه را به تأخیر بیندازند. در نبود مجوز آلارم دقیق، برنامه از حالت تقریبی امن استفاده می‌کند.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Offline summary
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "فضای استفاده‌شده فایل‌های صوتی آفلاین: ${AudioFormatters.formatBytesFa(audioViewModel.downloadManager.totalOfflineBytes())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.bodySmall)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (granted) "فعال" else "غیرفعال",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}
