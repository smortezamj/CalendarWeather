package com.calendarweather.app.data

import com.calendarweather.app.lifestyle.DailyPrayerSlot
import com.calendarweather.app.lifestyle.DashboardConfig
import com.calendarweather.app.lifestyle.DashboardConfigManager
import com.calendarweather.app.lifestyle.FamilyEventDraft
import com.calendarweather.app.lifestyle.HabitItem
import com.calendarweather.app.lifestyle.LifestyleStore
import com.calendarweather.app.lifestyle.PlannerTask
import com.calendarweather.app.lifestyle.ReminderRepeat
import com.calendarweather.app.lifestyle.SmartReminder
import com.calendarweather.app.lifestyle.WorshipDayRecord
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.util.UUID

/**
 * Snapshot of all v3.0 lifestyle preferences stored in `lifestyle_prefs_v3`.
 */
data class LifestyleBackupData(
    val smartReminders: List<SmartReminder> = emptyList(),
    val worshipRecords: List<WorshipDayRecord> = emptyList(),
    val habits: List<HabitItem> = emptyList(),
    val plannerTasks: List<PlannerTask> = emptyList(),
    val familyDrafts: List<FamilyEventDraft> = emptyList(),
    val dashboardConfig: DashboardConfig? = null
) {
    fun totalItemCount(): Int =
        smartReminders.size + worshipRecords.size + habits.size + plannerTasks.size + familyDrafts.size +
            if (dashboardConfig != null) 1 else 0
}

/**
 * Versioned backup envelope supporting both personal events and v3.0 lifestyle data.
 * Backward compatible with legacy v2.4 JSON array backups (`List<PersonalEvent>`).
 */
data class AppBackupPayload(
    val schemaVersion: Int = BackupCodec.CURRENT_SCHEMA_VERSION,
    val appVersion: String = "3.0",
    val personalEvents: List<PersonalEvent> = emptyList(),
    val lifestyle: LifestyleBackupData? = null
)

data class MergedBackupResult(
    val personalEvents: List<PersonalEvent>,
    val addedEventsCount: Int,
    val lifestyle: LifestyleBackupData,
    val addedLifestyleCount: Int,
    val isLegacyFormat: Boolean
)

/**
 * Pure JVM codec for encoding, decoding, validating, and merging CalendarWeather backups.
 */
object BackupCodec {

    const val CURRENT_SCHEMA_VERSION = 2
    const val MAX_BACKUP_CHARS = 5_000_000

    private val gson = Gson()
    private val validPrayerSlots = DailyPrayerSlot.entries.map { it.name }.toSet()

    fun encode(
        personalEvents: List<PersonalEvent>,
        lifestyle: LifestyleBackupData,
        appVersion: String = "3.0"
    ): String {
        val payload = AppBackupPayload(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            appVersion = appVersion,
            personalEvents = personalEvents,
            lifestyle = lifestyle
        )
        return gson.toJson(payload)
    }

    /**
     * Parses either:
     * - v2.4 legacy JSON array (`[...]`) containing `PersonalEvent` items only
     * - v3.0 JSON object (`{...}`) containing `personalEvents` and optional `lifestyle`
     */
    fun decode(json: String): AppBackupPayload {
        require(json.length <= MAX_BACKUP_CHARS) { "Backup file too large" }
        val trimmed = json.trim()
        require(trimmed.isNotEmpty()) { "Empty backup file" }

        val root = JsonParser.parseString(trimmed)
        return when {
            root.isJsonArray -> {
                val events = parsePersonalEvents(root.asJsonArray)
                AppBackupPayload(
                    schemaVersion = 1,
                    appVersion = "2.4",
                    personalEvents = events,
                    lifestyle = null
                )
            }
            root.isJsonObject -> {
                val obj = root.asJsonObject
                val schemaVersion = obj.optInt("schemaVersion") ?: CURRENT_SCHEMA_VERSION
                val appVersion = obj.optString("appVersion") ?: "3.0"
                val events = obj.optArray("personalEvents")?.let(::parsePersonalEvents).orEmpty()
                val lifestyle = obj.get("lifestyle")
                    ?.takeIf { it.isJsonObject }
                    ?.asJsonObject
                    ?.let(::parseLifestyle)
                AppBackupPayload(
                    schemaVersion = schemaVersion,
                    appVersion = appVersion,
                    personalEvents = events,
                    lifestyle = lifestyle
                )
            }
            else -> throw IllegalArgumentException("Unsupported backup JSON format")
        }
    }

    /**
     * Safely merges decoded backup data into existing device data without deleting
     * or overwriting user records.
     */
    fun merge(
        existingEvents: List<PersonalEvent>,
        existingLifestyle: LifestyleBackupData,
        incoming: AppBackupPayload
    ): MergedBackupResult {
        val existingEventIds = existingEvents.map { it.id }.toSet()
        val newEvents = incoming.personalEvents.filter { it.id !in existingEventIds }
            .distinctBy { it.id }
        val mergedEvents = existingEvents + newEvents

        val incomingLifestyle = incoming.lifestyle
        if (incomingLifestyle == null) {
            return MergedBackupResult(
                personalEvents = mergedEvents,
                addedEventsCount = newEvents.size,
                lifestyle = existingLifestyle,
                addedLifestyleCount = 0,
                isLegacyFormat = true
            )
        }

        // Reminders: append by unique id
        val existingReminderIds = existingLifestyle.smartReminders.map { it.id }.toSet()
        val newReminders = incomingLifestyle.smartReminders
            .filter { it.id !in existingReminderIds }
            .distinctBy { it.id }
        val mergedReminders = existingLifestyle.smartReminders + newReminders

        // Worship records: merge by jdn using union of completed slots
        val worshipMap = LinkedHashMap<Int, MutableSet<String>>()
        existingLifestyle.worshipRecords.forEach { record ->
            worshipMap.getOrPut(record.jdn) { LinkedHashSet() }
                .addAll(record.completedSlots.filter { it in validPrayerSlots })
        }
        var addedWorshipEntries = 0
        incomingLifestyle.worshipRecords.forEach { record ->
            val set = worshipMap[record.jdn]
            if (set == null) {
                val filtered = record.completedSlots.filter { it in validPrayerSlots }.toMutableSet()
                if (filtered.isNotEmpty()) {
                    worshipMap[record.jdn] = filtered
                    addedWorshipEntries++
                }
            } else {
                val before = set.size
                set.addAll(record.completedSlots.filter { it in validPrayerSlots })
                if (set.size > before) addedWorshipEntries++
            }
        }
        val mergedWorship = worshipMap.entries.map { (jdn, slots) -> WorshipDayRecord(jdn, slots.toSet()) }

        // Habits: union completedJdns for matching id, append new habits
        val habitMap = LinkedHashMap<String, HabitItem>()
        existingLifestyle.habits.forEach { habitMap[it.id] = it }
        var addedHabits = 0
        incomingLifestyle.habits.forEach { habit ->
            val existing = habitMap[habit.id]
            if (existing == null) {
                habitMap[habit.id] = habit
                addedHabits++
            } else {
                val union = existing.completedJdns + habit.completedJdns
                if (union.size > existing.completedJdns.size) {
                    habitMap[habit.id] = existing.copy(completedJdns = union)
                    addedHabits++
                }
            }
        }
        val mergedHabits = habitMap.values.toList()

        // Tasks: append by unique id
        val existingTaskIds = existingLifestyle.plannerTasks.map { it.id }.toSet()
        val newTasks = incomingLifestyle.plannerTasks
            .filter { it.id !in existingTaskIds }
            .distinctBy { it.id }
        val mergedTasks = existingLifestyle.plannerTasks + newTasks

        // Family drafts: append by unique id
        val existingFamilyIds = existingLifestyle.familyDrafts.map { it.id }.toSet()
        val newFamily = incomingLifestyle.familyDrafts
            .filter { it.id !in existingFamilyIds }
            .distinctBy { it.id }
        val mergedFamily = existingLifestyle.familyDrafts + newFamily

        val mergedDashboard = incomingLifestyle.dashboardConfig?.let(DashboardConfigManager::normalize)
            ?: existingLifestyle.dashboardConfig
        val dashboardChanged = incomingLifestyle.dashboardConfig != null &&
            mergedDashboard != existingLifestyle.dashboardConfig

        val addedLifestyleCount =
            newReminders.size + addedWorshipEntries + addedHabits + newTasks.size + newFamily.size +
                if (dashboardChanged) 1 else 0

        return MergedBackupResult(
            personalEvents = mergedEvents,
            addedEventsCount = newEvents.size,
            lifestyle = LifestyleBackupData(
                smartReminders = mergedReminders,
                worshipRecords = mergedWorship,
                habits = mergedHabits,
                plannerTasks = mergedTasks,
                familyDrafts = mergedFamily,
                dashboardConfig = mergedDashboard
            ),
            addedLifestyleCount = addedLifestyleCount,
            isLegacyFormat = false
        )
    }

    fun loadLifestyleFromStore(store: LifestyleStore): LifestyleBackupData = LifestyleBackupData(
        smartReminders = store.loadReminders(),
        worshipRecords = store.loadWorshipRecords(),
        habits = store.loadHabits(),
        plannerTasks = store.loadTasks(),
        familyDrafts = store.loadFamilyDrafts(),
        dashboardConfig = store.loadDashboardConfig()
    )

    fun saveLifestyleToStore(store: LifestyleStore, data: LifestyleBackupData) {
        store.saveReminders(data.smartReminders)
        store.saveWorshipRecords(data.worshipRecords)
        store.saveHabits(data.habits)
        store.saveTasks(data.plannerTasks)
        store.saveFamilyDrafts(data.familyDrafts)
        if (data.dashboardConfig != null) {
            store.saveDashboardConfig(data.dashboardConfig)
        }
    }

    private fun parsePersonalEvents(array: JsonArray): List<PersonalEvent> =
        array.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val title = o.optString("title")?.trim()?.take(120).orEmpty()
            val month = o.optInt("month") ?: return@mapNotNull null
            val day = o.optInt("day") ?: return@mapNotNull null
            if (title.isBlank() || month !in 1..12 || day !in 1..31) return@mapNotNull null
            val id = o.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val remind = o.optBoolean("remind") ?: true
            PersonalEvent(id = id, title = title, month = month, day = day, remind = remind)
        }

    private fun parseLifestyle(obj: JsonObject): LifestyleBackupData {
        val reminders = obj.optArray("smartReminders")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val title = o.optString("title")?.trim()?.take(80).orEmpty()
            val hour = o.optInt("hour") ?: return@mapNotNull null
            val minute = o.optInt("minute") ?: return@mapNotNull null
            if (title.isBlank() || hour !in 0..23 || minute !in 0..59) return@mapNotNull null
            val repeatName = o.optString("repeat")
            val repeat = ReminderRepeat.entries.firstOrNull { it.name == repeatName }
                ?: ReminderRepeat.DAILY
            val weekdays = o.optArray("selectedWeekdays")
                ?.mapNotNull { it.optIntOrNull()?.takeIf { d -> d in 1..7 } }
                ?.toSet()
                .orEmpty()
            if (repeat == ReminderRepeat.WEEKLY && weekdays.isEmpty()) return@mapNotNull null
            val scheduledDateJdn = o.optInt("scheduledDateJdn")?.takeIf { it > 0 }
            val completed = o.optBoolean("completed") ?: false
            val lastDelivered = o.get("lastDeliveredAtMillis")
                ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                ?.let { runCatching { it.asLong }.getOrNull() }
            val id = o.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val enabled = if (completed && repeat == ReminderRepeat.ONCE) false else (o.optBoolean("enabled") ?: true)
            SmartReminder(
                id = id,
                title = title,
                hour = hour,
                minute = minute,
                repeat = repeat,
                enabled = enabled,
                selectedWeekdays = weekdays,
                scheduledDateJdn = scheduledDateJdn,
                completed = completed,
                lastDeliveredAtMillis = lastDelivered
            )
        }.orEmpty()

        val worship = obj.optArray("worshipRecords")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val jdn = o.optInt("jdn") ?: return@mapNotNull null
            if (jdn <= 0) return@mapNotNull null
            val slots = o.optArray("completedSlots")
                ?.mapNotNull { slotEl -> slotEl.optStringOrNull()?.takeIf { it in validPrayerSlots } }
                ?.toSet()
                .orEmpty()
            if (slots.isEmpty()) return@mapNotNull null
            WorshipDayRecord(jdn = jdn, completedSlots = slots)
        }.orEmpty()

        val habits = obj.optArray("habits")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val title = o.optString("title")?.trim()?.take(80).orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val id = o.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val jdns = o.optArray("completedJdns")
                ?.mapNotNull { it.optIntOrNull()?.takeIf { j -> j > 0 } }
                ?.toSet()
                .orEmpty()
            HabitItem(id = id, title = title, completedJdns = jdns)
        }.orEmpty()

        val tasks = obj.optArray("plannerTasks")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val title = o.optString("title")?.trim()?.take(100).orEmpty()
            val dueJdn = o.optInt("dueJdn") ?: 0
            if (title.isBlank()) return@mapNotNull null
            val id = o.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val recurring = o.optBoolean("recurringDaily") ?: false
            val done = o.optBoolean("done") ?: false
            PlannerTask(id = id, title = title, dueJdn = dueJdn, recurringDaily = recurring, done = done)
        }.orEmpty()

        val family = obj.optArray("familyDrafts")?.mapNotNull { el ->
            if (!el.isJsonObject) return@mapNotNull null
            val o = el.asJsonObject
            val title = o.optString("title")?.trim()?.take(100).orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val id = o.optString("id")?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            val assignee = o.optString("assignee")?.trim()?.take(60).orEmpty()
            val dateText = o.optString("jalaliDateText")?.trim()?.take(40).orEmpty()
            FamilyEventDraft(id = id, title = title, assignee = assignee, jalaliDateText = dateText)
        }.orEmpty()

        val dashboardConfig = obj.get("dashboardConfig")
            ?.takeIf { it.isJsonObject }
            ?.let { DashboardConfigManager.decodeJson(it.toString()) }

        return LifestyleBackupData(
            smartReminders = reminders,
            worshipRecords = worship,
            habits = habits,
            plannerTasks = tasks,
            familyDrafts = family,
            dashboardConfig = dashboardConfig
        )
    }

    private fun JsonObject.optArray(key: String): JsonArray? =
        get(key)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonObject.optString(key: String): String? =
        get(key)?.optStringOrNull()

    private fun JsonObject.optInt(key: String): Int? =
        get(key)?.optIntOrNull()

    private fun JsonObject.optBoolean(key: String): Boolean? =
        get(key)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean

    private fun JsonElement.optStringOrNull(): String? =
        takeIf { isJsonPrimitive && asJsonPrimitive.isString }?.asString

    private fun JsonElement.optIntOrNull(): Int? =
        runCatching {
            if (isJsonPrimitive && asJsonPrimitive.isNumber) asInt else null
        }.getOrNull()
}
