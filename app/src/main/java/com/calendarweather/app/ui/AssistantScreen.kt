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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.DemoStatusNotice
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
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
 * Displays clearly labeled example conversations and strictly honest disconnected AI status.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit,
    provider: AssistantProvider = UnconfiguredAssistantProvider()
) {
    BackHandler(onBack = onBack)

    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.SMART_ASSISTANT,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW

    val sampleMessages = remember { DemoModeData.sampleAssistantConversations() }
    var draftPrompt by remember { mutableStateOf("") }
    var sendNotice by remember { mutableStateOf<String?>(null) }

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

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.SMART_ASSISTANT,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        DemoStatusNotice(
            text = provider.statusMessageFa,
            icon = Icons.Filled.CloudOff
        )

        // Example conversations (clearly labeled as sample / disconnected)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("گفت‌وگوهای نمونه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    DemoNoticeChip("سرویس AI متصل نیست")
                }

                sampleMessages.forEach { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.Start else Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            Text(
                                text = msg.textFa,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (msg.fromUser) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Interactive prompt box (never generates fake AI answers)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("آزمایش رابط پرسش", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "هوای فردا چطور است؟",
                        "رویدادهای این هفته",
                        "برنامه‌ریزی روزانه"
                    ).forEach { suggestion ->
                        AssistChip(
                            onClick = {
                                draftPrompt = suggestion
                                sendNotice = null
                            },
                            label = { Text(suggestion) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = draftPrompt,
                        onValueChange = {
                            draftPrompt = it.take(160)
                            sendNotice = null
                        },
                        label = { Text("پرسش نمونه خود را بنویسید…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            sendNotice =
                                "سرویس هوش مصنوعی هنوز متصل نشده است. در حالت پیش‌نمایش هیچ پیامی ارسال نمی‌شود و پاسخی تولید نمی‌گردد."
                        },
                        modifier = Modifier.testTag("assistant_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "ارسال پرسش",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (sendNotice != null) {
                    DemoStatusNotice(text = sendNotice.orEmpty(), icon = Icons.Filled.CloudOff)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
