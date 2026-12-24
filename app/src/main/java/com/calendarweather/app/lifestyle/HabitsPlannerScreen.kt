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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
import com.calendarweather.app.premium.PremiumManager
import java.util.UUID

/**
 * Habits & Daily Planner screen (Premium module E).
 */
@Composable
fun HabitsPlannerScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.HABITS_PLANNER, entitlement)
    val store = remember(context) { LifestyleStore(context) }
    val todayJdn = remember { PersianDate.todayJdn() }

    var habits by remember { mutableStateOf(store.loadHabits()) }
    var tasks by remember { mutableStateOf(store.loadTasks()) }
    var newHabit by remember { mutableStateOf("") }
    var newTask by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("habits_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "عادت‌ها و برنامه‌ریز روزانه",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.HABITS_PLANNER,
                onOpenPremium = onOpenPremium
            )
        } else {
            // Tasks section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("کارهای امروز", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTask,
                            onValueChange = { newTask = it.take(100) },
                            label = { Text("کار جدید") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newTask.isNotBlank()) {
                                    val next = tasks + PlannerTask(UUID.randomUUID().toString(), newTask.trim(), todayJdn)
                                    tasks = next
                                    store.saveTasks(next)
                                    newTask = ""
                                }
                            }
                        ) { Text("ثبت") }
                    }
                    tasks.forEach { task ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.done,
                                onCheckedChange = { done ->
                                    val next = tasks.map { if (it.id == task.id) it.copy(done = done) else it }
                                    tasks = next
                                    store.saveTasks(next)
                                }
                            )
                            Text(task.title, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                val next = tasks.filterNot { it.id == task.id }
                                tasks = next
                                store.saveTasks(next)
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "حذف کار", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Habits section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("عادت‌های هفتگی", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newHabit,
                            onValueChange = { newHabit = it.take(80) },
                            label = { Text("عادت جدید") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newHabit.isNotBlank()) {
                                    val next = habits + HabitItem(UUID.randomUUID().toString(), newHabit.trim())
                                    habits = next
                                    store.saveHabits(next)
                                    newHabit = ""
                                }
                            }
                        ) { Text("ثبت") }
                    }
                    habits.forEach { habit ->
                        val doneToday = habit.completedJdns.contains(todayJdn)
                        val percent = LifestyleStats.habitCompletionPercent(habit, 7, todayJdn)
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = doneToday,
                                    onCheckedChange = { checked ->
                                        val jdns = if (checked) habit.completedJdns + todayJdn else habit.completedJdns - todayJdn
                                        val next = habits.map { if (it.id == habit.id) it.copy(completedJdns = jdns) else it }
                                        habits = next
                                        store.saveHabits(next)
                                    }
                                )
                                Text(habit.title, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${PersianDate.faNum(percent)}٪", style = MaterialTheme.typography.labelSmall)
                            }
                            LinearProgressIndicator(
                                progress = { percent / 100f },
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
