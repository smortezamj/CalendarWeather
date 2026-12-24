package com.calendarweather.app.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
import com.calendarweather.app.premium.PremiumManager

/**
 * Advanced Widgets preview & configuration screen (Premium module B).
 * The 2 existing free widgets remain untouched and free.
 */
@Composable
fun AdvancedWidgetsScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.ADVANCED_WIDGETS, entitlement)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("widgets_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "ویجت‌های پیشرفته",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.ADVANCED_WIDGETS,
                onOpenPremium = onOpenPremium
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "ویجت‌های رایگان فعلی (بدون تغییر)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text("• ویجت ساده آب‌وهوا و تاریخ", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                Text("• ویجت بزرگ با پیش‌بینی ۴ روزه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }

        listOf(
            "ویجت تقویم ماهانه فارسی" to "نمای فشرده ماه جاری با علامت‌گذاری تعطیلات رسمی",
            "ویجت اوقات شرعی" to "نمایش وقت بعدی و ساعت اذان‌های امروز روی صفحه اصلی",
            "ویجت ترکیبی روزانه" to "تاریخ سه‌گانه، هوا، اوقات شرعی و رویداد امروز در یک قاب"
        ).forEach { (title, desc) ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
