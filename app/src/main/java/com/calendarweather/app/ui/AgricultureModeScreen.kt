package com.calendarweather.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.DemoCropType
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.DemoSoilType
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import com.calendarweather.app.weather.DailyBlock

data class AgricultureIndicator(
    val titleFa: String,
    val detailFa: String,
    val isWarning: Boolean
)

/**
 * Pure transparent analyzer deriving approximate agricultural indicators strictly
 * from daily forecast data. Clearly framed as estimates.
 */
object AgricultureAnalyzer {

    fun analyze(daily: DailyBlock?): List<AgricultureIndicator> {
        if (daily == null || daily.time.isEmpty()) return emptyList()
        val indicators = mutableListOf<AgricultureIndicator>()

        val minToday = daily.temperature_2m_min.getOrNull(0)
        val maxToday = daily.temperature_2m_max.getOrNull(0)
        val precipSum = daily.precipitation_sum?.getOrNull(0) ?: 0.0
        val precipProb = daily.precipitation_probability_max?.getOrNull(0) ?: 0
        val windMax = daily.wind_speed_10m_max?.getOrNull(0) ?: 0.0

        if (minToday != null && minToday <= 2.0) {
            indicators += AgricultureIndicator(
                titleFa = "تخمین خطر سرمازدگی",
                detailFa = "کمینه دمای پیش‌بینی‌شده ${PersianDate.faTemp(minToday)} است؛ بررسی محافظت از محصولات حساس توصیه می‌شود.",
                isWarning = true
            )
        } else if (minToday != null) {
            indicators += AgricultureIndicator(
                titleFa = "وضعیت دمای شبانه",
                detailFa = "کمینه دما حدود ${PersianDate.faTemp(minToday)} پیش‌بینی شده و در بازه عادی برای خطر سرمازدگی نیست.",
                isWarning = false
            )
        }

        if (maxToday != null && maxToday >= 35.0) {
            indicators += AgricultureIndicator(
                titleFa = "تخمین تنش گرمایی",
                detailFa = "بیشینه دما ${PersianDate.faTemp(maxToday)} است؛ پایش رطوبت خاک و آبیاری در ساعات خنک پیشنهاد می‌شود.",
                isWarning = true
            )
        }

        if (windMax >= 35.0) {
            indicators += AgricultureIndicator(
                titleFa = "احتیاط باد در سم‌پاشی/آبیاری",
                detailFa = "بیشینه باد حدود ${PersianDate.faDecimal(windMax, 0)} کیلومتر بر ساعت پیش‌بینی شده است.",
                isWarning = true
            )
        }

        val irrigationText = if (precipSum >= 3.0 || precipProb >= 60) {
            "احتمال بارش ${PersianDate.faNum(precipProb)}٪ (حدود ${PersianDate.faDecimal(precipSum, 1)} میلی‌متر) است؛ پیش از آبیاری وضعیت واقعی خاک را بررسی کنید."
        } else {
            "بارش قابل توجهی برای امروز پیش‌بینی نشده؛ برنامه آبیاری را بر اساس رطوبت واقعی خاک تنظیم کنید."
        }
        indicators += AgricultureIndicator(
            titleFa = "یادداشت تخمینی آبیاری",
            detailFa = irrigationText,
            isWarning = false
        )

        return indicators
    }
}

/**
 * Agriculture Mode screen (Premium module H).
 * In Demo Mode, displays interactive crop/soil planning controls and sample weather
 * indicators whenever live forecast data is unavailable.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AgricultureModeScreen(
    viewModel: MainViewModel,
    premiumManager: PremiumManager,
    onOpenIrrigationManagement: (() -> Unit)? = null,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.AGRICULTURE_MODE,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW

    val city by viewModel.city.collectAsState()
    val weather by viewModel.weather.collectAsState()
    val liveDaily = weather.data?.daily
    val usingSampleData = isDemo && (liveDaily == null || liveDaily.time.isEmpty())
    val effectiveDaily = remember(liveDaily, usingSampleData) {
        if (usingSampleData) DemoModeData.sampleDailyForecast() else liveDaily
    }
    val indicators = remember(effectiveDaily) { AgricultureAnalyzer.analyze(effectiveDaily) }

    var selectedCrop by remember { mutableStateOf(DemoCropType.ORCHARD) }
    var selectedSoil by remember { mutableStateOf(DemoSoilType.LOAM) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("agri_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Column {
                Text(
                    text = "حالت کشاورزی",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (usingSampleData) "نمایش آزمایشی با داده نمونه" else "مبنا: پیش‌بینی Open-Meteo برای ${city.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.AGRICULTURE_MODE,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        if (onOpenIrrigationManagement != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "مدیریت کامل آبیاری (رایگان)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "ساخت چندین برنامه آبیاری، محاسبه نوبت بعدی و تأخیر، ثبت سوابق و یادآور خودکار برای همه کاربران رایگان است.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = onOpenIrrigationManagement,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("agri_open_irrigation_management")
                    ) {
                        Icon(Icons.Filled.WaterDrop, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("ورود به مدیریت آبیاری")
                    }
                }
            }
        }

        // Interactive irrigation planning controls
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("برنامه‌ریزی تخمینی آبیاری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isDemo) DemoNoticeChip("تعاملی")
                }
                Text("نوع محصول", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DemoCropType.entries.forEach { crop ->
                        FilterChip(
                            selected = selectedCrop == crop,
                            onClick = { selectedCrop = crop },
                            label = { Text(crop.labelFa) }
                        )
                    }
                }
                Text("بافت خاک", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DemoSoilType.entries.forEach { soil ->
                        FilterChip(
                            selected = selectedSoil == soil,
                            onClick = { selectedSoil = soil },
                            label = { Text(soil.labelFa) }
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "• ${selectedCrop.labelFa}: ${selectedCrop.waterNeedNoteFa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "• ${selectedSoil.labelFa}: ${selectedSoil.retentionNoteFa}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        if (indicators.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "هنوز داده واقعی هوا برای محاسبه شاخص‌ها دریافت نشده است.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            indicators.forEach { ind ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ind.titleFa,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (ind.isWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            if (usingSampleData) DemoNoticeChip("داده نمونه")
                        }
                        Text(
                            text = ind.detailFa,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "توجه: شاخص‌های فوق برآوردهای ساده بر پایه داده‌های پیش‌بینی (یا داده نمونه در حالت آزمایشی) هستند و جایگزین توصیه تخصصی کشاورزی یا پایش میدانی خاک نیستند.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
