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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
 * Clean abstraction for future secure Persian AI assistant integration.
 * No API key is embedded and no fake AI responses are generated.
 */
interface AssistantProvider {
    val isConnected: Boolean
    val statusMessageFa: String
    suspend fun ask(prompt: String): String
}

class UnconfiguredAssistantProvider : AssistantProvider {
    override val isConnected: Boolean = false
    override val statusMessageFa: String =
        "ارائه‌دهنده هوش مصنوعی هنوز متصل نشده است. در این نسخه هیچ کلید API ذخیره نشده و پاسخ ساختگی تولید نمی‌شود."

    override suspend fun ask(prompt: String): String = statusMessageFa
}

/**
 * Persian Smart Assistant module screen (Premium module J).
 */
@Composable
fun AssistantScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit,
    provider: AssistantProvider = UnconfiguredAssistantProvider()
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.SMART_ASSISTANT, entitlement)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("assistant_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "دستیار هوشمند فارسی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.SMART_ASSISTANT,
                onOpenPremium = onOpenPremium
            )
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = provider.statusMessageFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("قابلیت‌های برنامه‌ریزی‌شده پس از اتصال امن", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("• پاسخ به پرسش‌های تقویم شمسی، قمری و مناسبت‌ها", style = MaterialTheme.typography.bodySmall)
                Text("• توضیح وضعیت آب‌وهوا و پیشنهاد زمان مناسب برنامه روزانه", style = MaterialTheme.typography.bodySmall)
                Text("• سازماندهی یادآورها و کارهای روزانه", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
