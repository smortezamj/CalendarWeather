package com.calendarweather.app.rakat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calendarweather.app.calendar.PersianDate

/**
 * Focused Prayer Rakat Counter ("رکعت‌شمار") screen featuring:
 * - Minimal top bar with back navigation, reset control, and overflow menu.
 * - Dominant Mihrab prayer niche responsive across screen sizes.
 * - Bottom row of 5 daily prayer buttons (صبح، ظهر، عصر، مغرب، عشاء) with independent taps.
 * - Persian confirmation dialogs preventing accidental reset or prayer switching during active counting.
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
    val session = state.session
    val isDark = when (themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    val palette = remember(isDark) { mihrabPalette(isDark) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.screenBackdropTop, palette.screenBackdropBottom)
                )
            )
            .then(
                if (applySafeInsets) Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Minimal top bar — independent from Mihrab touch area
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("rakat_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "بازگشت",
                        tint = palette.primaryInk
                    )
                }

                Text(
                    text = "رکعت‌شمار",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryInk,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = rakatViewModel::onResetRequested,
                    modifier = Modifier.testTag("rakat_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "بازنشانی شمارش",
                        tint = palette.primaryInk
                    )
                }

                Box {
                    IconButton(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.testTag("rakat_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "گزینه‌های بیشتر",
                            tint = palette.primaryInk
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("بازنشانی شمارش") },
                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                rakatViewModel.onResetRequested()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (state.settings.vibrationEnabled) "لرزش هنگام لمس: روشن"
                                    else "لرزش هنگام لمس: خاموش"
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Vibration, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                rakatViewModel.toggleVibration()
                            }
                        )
                    }
                }
            }

            // Dominant Mihrab counting area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                RakatMihrabCanvas(
                    session = session,
                    countPulseId = state.countPulseId,
                    statusMessageFa = state.statusMessageFa,
                    palette = palette,
                    onTapCount = rakatViewModel::onMihrabTap,
                    modifier = Modifier.testTag("rakat_mihrab_tap_area")
                )
            }

            // Bottom row of 5 daily prayer buttons (صبح، ظهر، عصر، مغرب، عشاء)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PrayerType.entries.forEach { prayer ->
                    val isSelected = session.prayerType == prayer
                    Surface(
                        onClick = { rakatViewModel.onPrayerSelected(prayer) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) palette.selectedButtonBg else palette.unselectedButtonBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) palette.goldBorder else palette.unselectedButtonBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("rakat_prayer_${prayer.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = prayer.shortLabelFa,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) palette.selectedButtonText else palette.unselectedButtonText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }

    // Resume unfinished session dialog
    if (state.showResumePrompt) {
        AlertDialog(
            onDismissRequest = { /* Require explicit user choice */ },
            title = { Text("ادامه شمارش قبلی") },
            text = {
                Text(
                    "یک جلسه ناتمام برای ${session.prayerType.labelFa} ذخیره شده است " +
                        "(${session.rakatTitleFa}، ${session.sajdahLabelFa}). " +
                        "مایل هستید شمارش را ادامه دهید یا از ابتدا شروع کنید؟"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = rakatViewModel::resumeSavedSession,
                    modifier = Modifier.testTag("rakat_resume_confirm")
                ) {
                    Text("ادامه")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = rakatViewModel::discardSavedSession,
                    modifier = Modifier.testTag("rakat_resume_restart")
                ) {
                    Text("شروع از ابتدا")
                }
            }
        )
    }

    // Reset active session confirmation dialog
    if (state.showResetConfirm) {
        AlertDialog(
            onDismissRequest = rakatViewModel::dismissReset,
            title = { Text("بازنشانی شمارش") },
            text = {
                Text(
                    "شمارش ${session.prayerType.labelFa} در ${session.rakatTitleFa} (${session.sajdahLabelFa}) فعال است. " +
                        "با بازنشانی، پیشرفت فعلی از دست می‌رود. آیا مطمئن هستید؟"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = rakatViewModel::confirmReset,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("rakat_reset_confirm")
                ) {
                    Text("بله، بازنشانی شود")
                }
            },
            dismissButton = {
                TextButton(onClick = rakatViewModel::dismissReset) {
                    Text("انصراف")
                }
            }
        )
    }

    // Switch prayer during active counting confirmation dialog
    val pendingPrayer = state.pendingPrayerChange
    if (pendingPrayer != null) {
        AlertDialog(
            onDismissRequest = rakatViewModel::dismissPrayerChange,
            title = { Text("تغییر نماز") },
            text = {
                Text(
                    "شمارش ${session.prayerType.labelFa} (${PersianDate.faNum(session.currentRakat)} از ${PersianDate.faNum(session.totalRakats)}) در حال انجام است. " +
                        "با تغییر به ${pendingPrayer.labelFa}، پیشرفت فعلی از دست می‌رود. ادامه می‌دهید؟"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = rakatViewModel::confirmPrayerChange,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("rakat_switch_confirm")
                ) {
                    Text("بله، تغییر یابد")
                }
            },
            dismissButton = {
                TextButton(onClick = rakatViewModel::dismissPrayerChange) {
                    Text("انصراف")
                }
            }
        )
    }
}
