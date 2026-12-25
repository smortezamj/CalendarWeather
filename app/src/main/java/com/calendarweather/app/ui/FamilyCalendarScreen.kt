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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.calendarweather.app.lifestyle.FamilyEventDraft
import com.calendarweather.app.lifestyle.LifestyleStore
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.DemoStatusNotice
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import java.util.UUID

/**
 * Smart Family Calendar module (Premium module I).
 * Local contract and demo preview only — cloud sync is intentionally disabled
 * until a secure backend and authentication system are connected.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FamilyCalendarScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.FAMILY_CALENDAR,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW
    val store = remember(context) { LifestyleStore(context) }
    val todayJdn = remember { PersianDate.todayJdn() }

    val members = remember { DemoModeData.sampleFamilyMembers() }
    var selectedFilter by remember { mutableStateOf("همه") }
    var events by remember(isDemo) {
        mutableStateOf(
            if (isDemo) DemoModeData.sampleFamilyEvents(todayJdn)
            else store.loadFamilyDrafts()
        )
    }
    var newTitle by remember { mutableStateOf("") }
    var newAssignee by remember { mutableStateOf(members.first().nameFa) }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    val filteredEvents = remember(events, selectedFilter) {
        if (selectedFilter == "همه") events
        else events.filter { it.assignee == selectedFilter || it.assignee == "همه اعضا" }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("family_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "تقویم هوشمند خانواده",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.FAMILY_CALENDAR,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        DemoStatusNotice(
            text = "همگام‌سازی ابری غیرفعال است. رویدادهای این بخش فقط به‌صورت محلی (و در حالت آزمایشی به‌صورت موقت) نمایش داده می‌شوند."
        )

        // Family members strip
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اعضای خانواده", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (isDemo) DemoNoticeChip("اعضای نمونه")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedFilter == "همه",
                        onClick = { selectedFilter = "همه" },
                        label = { Text("همه") }
                    )
                    members.forEach { member ->
                        FilterChip(
                            selected = selectedFilter == member.nameFa,
                            onClick = { selectedFilter = member.nameFa },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${member.nameFa} (${member.roleFa})") }
                        )
                    }
                }
            }
        }

        // Add temporary event form
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (isDemo) "افزودن رویداد موقت (آزمایشی)" else "افزودن رویداد خانوادگی",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it.take(80) },
                    label = { Text("عنوان رویداد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (members.map { it.nameFa } + "همه اعضا").forEach { name ->
                        FilterChip(
                            selected = newAssignee == name,
                            onClick = { newAssignee = name },
                            label = { Text(name) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (newTitle.isNotBlank()) {
                                val next = events + FamilyEventDraft(
                                    id = UUID.randomUUID().toString(),
                                    title = newTitle.trim(),
                                    assignee = newAssignee,
                                    jalaliDateText = PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn + 1))
                                )
                                events = next
                                if (PremiumDemoAccessPolicy.shouldPersistUserData(accessMode)) {
                                    store.saveFamilyDrafts(next)
                                }
                                newTitle = ""
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(if (isDemo) "افزودن موقت" else "ثبت رویداد") }

                    OutlinedButton(
                        onClick = {
                            syncNotice =
                                "سرویس همگام‌سازی ابری متصل نیست. برای اشتراک‌گذاری واقعی بین دستگاه‌ها، ابتدا سرور امن و احراز هویت باید راه‌اندازی شود."
                        }
                    ) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("همگام‌سازی")
                    }
                }
                if (syncNotice != null) {
                    DemoStatusNotice(text = syncNotice.orEmpty())
                }
            }
        }

        // Shared events list
        filteredEvents.forEach { ev ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ev.title, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${ev.jalaliDateText} • مسئول: ${ev.assignee}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = {
                        val next = events.filterNot { it.id == ev.id }
                        events = next
                        if (PremiumDemoAccessPolicy.shouldPersistUserData(accessMode)) {
                            store.saveFamilyDrafts(next)
                        }
                    }) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف رویداد", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
