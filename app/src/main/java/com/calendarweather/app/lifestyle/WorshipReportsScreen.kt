package com.calendarweather.app.lifestyle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
import com.calendarweather.app.premium.PremiumManager

/**
 * Private local Worship & Prayer Reports screen (Premium module D).
 * Records are strictly factual and local — never judgmental and never uploaded.
 */
@Composable
fun WorshipReportsScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.WORSHIP_REPORTS, entitlement)
    val store = remember(context) { LifestyleStore(context) }
    val todayJdn = remember { PersianDate.todayJdn() }
    var records by remember { mutableStateOf(store.loadWorshipRecords()) }

    val todayRecord = records.firstOrNull { it.jdn == todayJdn } ?: WorshipDayRecord(todayJdn)
    val weeklyCount = remember(records, todayJdn) {
        LifestyleStats.factualWorshipCount(records, todayJdn - 6, todayJdn)
    }
    val monthlyCount = remember(records, todayJdn) {
        LifestyleStats.factualWorshipCount(records, todayJdn - 29, todayJdn)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("worship_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "گزارش‌های عبادی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.WORSHIP_REPORTS,
                onOpenPremium = onOpenPremium
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ثبت خصوصی و بدون قضاوت", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "همه سوابق فقط روی گوشی شما نگهداری می‌شوند و صرفاً شمارش عددی ثبت‌های روزانه، هفتگی و ماهانه را نمایش می‌دهند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("امروز", "${PersianDate.faNum(todayRecord.completedSlots.size)} / ۵", Modifier.weight(1f))
                StatCard("۷ روز اخیر", PersianDate.faNum(weeklyCount), Modifier.weight(1f))
                StatCard("۳۰ روز اخیر", PersianDate.faNum(monthlyCount), Modifier.weight(1f))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("ثبت امروز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DailyPrayerSlot.entries.forEach { slot ->
                        val checked = todayRecord.completedSlots.contains(slot.name)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    val newSlots = if (isChecked) todayRecord.completedSlots + slot.name
                                    else todayRecord.completedSlots - slot.name
                                    val updated = records.filterNot { it.jdn == todayJdn } + WorshipDayRecord(todayJdn, newSlots)
                                    records = updated
                                    store.saveWorshipRecords(updated)
                                }
                            )
                            Text("نماز ${slot.labelFa}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
