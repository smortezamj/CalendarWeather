package com.calendarweather.app.lifestyle

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager

/**
 * Private local Worship & Prayer Reports screen (Premium module D).
 * Records are strictly factual and local — never judgmental and never uploaded.
 * In Demo Mode, displays 30 days of isolated sample records and a 7-day bar chart.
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
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.WORSHIP_REPORTS,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW
    val store = remember(context) { LifestyleStore(context) }
    val todayJdn = remember { PersianDate.todayJdn() }

    var records by remember(isDemo) {
        mutableStateOf(
            if (isDemo) DemoModeData.sampleWorshipRecords(todayJdn)
            else store.loadWorshipRecords()
        )
    }

    val todayRecord = records.firstOrNull { it.jdn == todayJdn } ?: WorshipDayRecord(todayJdn)
    val weeklyCount = remember(records, todayJdn) {
        LifestyleStats.factualWorshipCount(records, todayJdn - 6, todayJdn)
    }
    val monthlyCount = remember(records, todayJdn) {
        LifestyleStats.factualWorshipCount(records, todayJdn - 29, todayJdn)
    }
    val last7Days = remember(records, todayJdn) {
        (6 downTo 0).map { offset ->
            val jdn = todayJdn - offset
            val count = records.firstOrNull { it.jdn == jdn }?.completedSlots?.size ?: 0
            val label = PersianDate.weekdayName(jdn).take(1)
            Triple(jdn, label, count)
        }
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

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.WORSHIP_REPORTS,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("امروز", "${PersianDate.faNum(todayRecord.completedSlots.size)} / ۵", Modifier.weight(1f))
            StatCard("۷ روز اخیر", PersianDate.faNum(weeklyCount), Modifier.weight(1f))
            StatCard("۳۰ روز اخیر", PersianDate.faNum(monthlyCount), Modifier.weight(1f))
        }

        // 7-day factual bar chart
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نمودار ۷ روز اخیر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isDemo) DemoNoticeChip("داده نمونه")
                }
                val barColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val slotWidth = size.width / last7Days.size.coerceAtLeast(1)
                    val barWidth = (slotWidth * 0.48f).coerceAtMost(28.dp.toPx())
                    last7Days.forEachIndexed { idx, (_, _, count) ->
                        val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, size.height),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )
                        val fillRatio = (count.toFloat() / 5f).coerceIn(0f, 1f)
                        val fillHeight = size.height * fillRatio
                        if (fillHeight > 0f) {
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(left, size.height - fillHeight),
                                size = Size(barWidth, fillHeight),
                                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth()) {
                    last7Days.forEach { (_, label, count) ->
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = PersianDate.faNum(count),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ثبت امروز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isDemo) DemoNoticeChip("موقت")
                }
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
                                if (PremiumDemoAccessPolicy.shouldPersistUserData(accessMode)) {
                                    store.saveWorshipRecords(updated)
                                }
                            }
                        )
                        Text("نماز ${slot.labelFa}", style = MaterialTheme.typography.bodyMedium)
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
