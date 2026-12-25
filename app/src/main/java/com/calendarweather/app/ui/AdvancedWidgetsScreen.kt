package com.calendarweather.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.DemoStatusNotice
import com.calendarweather.app.premium.DemoWidgetSize
import com.calendarweather.app.premium.DemoWidgetTheme
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager

/**
 * Advanced Widgets preview & configuration screen (Premium module B).
 * The 2 existing free widgets remain untouched and free.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdvancedWidgetsScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.ADVANCED_WIDGETS,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW

    val specs = remember { DemoModeData.sampleWidgetSpecs() }
    var selectedSpecIdx by remember { mutableIntStateOf(0) }
    var selectedSize by remember { mutableStateOf(DemoWidgetSize.LARGE) }
    var selectedTheme by remember { mutableStateOf(DemoWidgetTheme.EMERALD) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val selectedSpec = specs[selectedSpecIdx]
    val todayJalali = remember { PersianDate.jdnToJalali(PersianDate.todayJdn()) }

    val previewBg = when (selectedTheme) {
        DemoWidgetTheme.LIGHT -> Color(0xFFF6F7F9)
        DemoWidgetTheme.DARK -> Color(0xFF1F2329)
        DemoWidgetTheme.EMERALD -> Color(0xFF0E4B3E)
    }
    val previewFg = when (selectedTheme) {
        DemoWidgetTheme.LIGHT -> Color(0xFF1D2228)
        DemoWidgetTheme.DARK, DemoWidgetTheme.EMERALD -> Color(0xFFF7F8FA)
    }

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

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.ADVANCED_WIDGETS,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        // Interactive widget preview card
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
                    Text(
                        text = "پیش‌نمایش تعاملی ویجت",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isDemo) DemoNoticeChip("داده نمونه")
                }

                // Selector chips for widget type
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    specs.forEachIndexed { idx, spec ->
                        FilterChip(
                            selected = selectedSpecIdx == idx,
                            onClick = {
                                selectedSpecIdx = idx
                                feedbackMessage = null
                            },
                            label = { Text(spec.titleFa.removePrefix("ویجت ")) },
                            modifier = Modifier.testTag("widget_spec_${spec.id}")
                        )
                    }
                }

                // Size & theme selectors
                Text("اندازه و تم ظاهری", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DemoWidgetSize.entries.forEach { size ->
                        FilterChip(
                            selected = selectedSize == size,
                            onClick = { selectedSize = size },
                            label = { Text(size.labelFa) }
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DemoWidgetTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme },
                            label = { Text(theme.labelFa) }
                        )
                    }
                }

                // Live visual preview of the selected widget
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = previewBg,
                    border = BorderStroke(1.dp, previewFg.copy(alpha = 0.14f))
                ) {
                    Column(
                        modifier = Modifier.padding(
                            horizontal = 16.dp,
                            vertical = if (selectedSize == DemoWidgetSize.LARGE) 20.dp else 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = selectedSpec.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = previewFg
                            )
                            Text(
                                text = selectedSize.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = previewFg.copy(alpha = 0.78f)
                            )
                        }
                        Text(
                            text = PersianDate.faJalali(todayJalali),
                            style = MaterialTheme.typography.bodyMedium,
                            color = previewFg.copy(alpha = 0.90f)
                        )
                        when (selectedSpec.id) {
                            "monthly_calendar" -> Text(
                                text = "جمعه • تعطیلات رسمی برجسته شده • نمایش فشرده روزهای ماه (نمونه)",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewFg.copy(alpha = 0.80f)
                            )
                            "prayer_times" -> Text(
                                text = "صبح ۰۵:۲۲ • ظهر ۱۲:۰۴ • عصر ۱۴:۴۸ • مغرب ۱۷:۱۱ • عشاء ۱۸:۳۲ (نمونه)",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewFg.copy(alpha = 0.86f)
                            )
                            else -> Text(
                                text = "۱۴°C نیمه‌ابری • اذان بعدی: مغرب ۱۷:۱۱ • رویداد امروز (نمونه)",
                                style = MaterialTheme.typography.bodySmall,
                                color = previewFg.copy(alpha = 0.86f)
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        feedbackMessage = if (isDemo) {
                            "در حالت پیش‌نمایش امکان افزودن ویجت جدید به صفحه اصلی فعال نیست. دو ویجت فعلی برنامه کاملاً رایگان و فعال هستند."
                        } else {
                            "افزودن ویجت‌های پیشرفته به صفحه اصلی در نسخه‌های بعدی فعال خواهد شد."
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("widget_pin_preview_button")
                ) {
                    Text(if (isDemo) "بررسی افزودن به صفحه اصلی (نیازمند اشتراک)" else "افزودن به صفحه اصلی")
                }

                if (feedbackMessage != null) {
                    DemoStatusNotice(text = feedbackMessage.orEmpty(), icon = Icons.Filled.Info)
                }
            }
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

        Spacer(modifier = Modifier.height(8.dp))
    }
}
