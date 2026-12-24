package com.calendarweather.app.lifestyle

import android.content.Context
import com.google.gson.Gson

enum class ReminderRepeat(val labelFa: String) {
    ONCE("یک‌بار"),
    DAILY("روزانه"),
    WEEKLY("هفتگی")
}

data class SmartReminder(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val repeat: ReminderRepeat = ReminderRepeat.DAILY,
    val enabled: Boolean = true,
    /** Selected weekdays for WEEKLY repeat using Calendar.DAY_OF_WEEK (1=Sun..7=Sat). */
    val selectedWeekdays: Set<Int> = emptySet(),
    /** Optional target JDN for ONCE reminders (null = next occurrence of hour:minute). */
    val scheduledDateJdn: Int? = null,
    /** True after a ONCE reminder was successfully delivered (prevents rescheduling). */
    val completed: Boolean = false,
    /** Timestamp of last actual notification delivery (null if only scheduled). */
    val lastDeliveredAtMillis: Long? = null
) {
    fun isValidSchedule(): Boolean {
        if (title.isBlank() || hour !in 0..23 || minute !in 0..59) return false
        if (repeat == ReminderRepeat.WEEKLY && selectedWeekdays.none { it in 1..7 }) return false
        return true
    }
}

enum class DailyPrayerSlot(val labelFa: String) {
    FAJR("صبح"),
    DHUHR("ظهر"),
    ASR("عصر"),
    MAGHRIB("مغرب"),
    ISHA("عشاء")
}

data class WorshipDayRecord(
    val jdn: Int,
    val completedSlots: Set<String> = emptySet()
)

data class HabitItem(
    val id: String,
    val title: String,
    val completedJdns: Set<Int> = emptySet()
)

data class PlannerTask(
    val id: String,
    val title: String,
    val dueJdn: Int,
    val recurringDaily: Boolean = false,
    val done: Boolean = false
)

data class FamilyEventDraft(
    val id: String,
    val title: String,
    val assignee: String,
    val jalaliDateText: String
)

enum class DashboardLayoutMode(val labelFa: String) {
    BALANCED("متوازن"),
    COMPACT("متراکم"),
    PRAYER_FOCUS("تمرکز عبادی")
}

/**
 * Pure factual analytics helpers for lifestyle modules (easy to unit test).
 */
object LifestyleStats {

    fun factualWorshipCount(records: List<WorshipDayRecord>, fromJdn: Int, toJdn: Int): Int =
        records.filter { it.jdn in fromJdn..toJdn }
            .sumOf { it.completedSlots.size }

    fun habitCompletionPercent(habit: HabitItem, lastDays: Int, todayJdn: Int): Int {
        if (lastDays <= 0) return 0
        val start = todayJdn - lastDays + 1
        val completed = habit.completedJdns.count { it in start..todayJdn }
        return ((completed * 100.0) / lastDays).toInt().coerceIn(0, 100)
    }

    fun taskCompletionSummary(tasks: List<PlannerTask>): Pair<Int, Int> =
        tasks.count { it.done } to tasks.size
}

/**
 * Isolated SharedPreferences + Gson store for v3.0 lifestyle modules.
 * Uses a dedicated preferences file so existing v2.4 data is never altered or reset.
 */
class LifestyleStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadReminders(): List<SmartReminder> {
        val raw = prefs.getString(KEY_REMINDERS, null) ?: return emptyList()
        return runCatching {
            val array = com.google.gson.JsonParser.parseString(raw).asJsonArray
            array.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val o = el.asJsonObject
                val id = o.get("id")?.takeIf { it.isJsonPrimitive }?.asString ?: return@mapNotNull null
                val title = o.get("title")?.takeIf { it.isJsonPrimitive }?.asString ?: return@mapNotNull null
                val hour = o.get("hour")?.takeIf { it.isJsonPrimitive }?.asInt ?: return@mapNotNull null
                val minute = o.get("minute")?.takeIf { it.isJsonPrimitive }?.asInt ?: return@mapNotNull null
                val repeatName = o.get("repeat")?.takeIf { it.isJsonPrimitive }?.asString
                val repeat = ReminderRepeat.entries.firstOrNull { it.name == repeatName } ?: ReminderRepeat.DAILY
                val enabled = o.get("enabled")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: true
                val weekdays = o.get("selectedWeekdays")
                    ?.takeIf { it.isJsonArray }
                    ?.asJsonArray
                    ?.mapNotNull { d -> runCatching { d.asInt }.getOrNull()?.takeIf { it in 1..7 } }
                    ?.toSet()
                    .orEmpty()
                val scheduledDateJdn = o.get("scheduledDateJdn")
                    ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                    ?.asInt
                val completed = o.get("completed")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
                val lastDelivered = o.get("lastDeliveredAtMillis")
                    ?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }
                    ?.asLong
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
            }
        }.getOrDefault(emptyList())
    }
    fun saveReminders(items: List<SmartReminder>) = saveJson(KEY_REMINDERS, items)

    fun loadWorshipRecords(): List<WorshipDayRecord> = loadList(KEY_WORSHIP, Array<WorshipDayRecord>::class.java)
    fun saveWorshipRecords(items: List<WorshipDayRecord>) = saveJson(KEY_WORSHIP, items)

    fun loadHabits(): List<HabitItem> = loadList(KEY_HABITS, Array<HabitItem>::class.java)
    fun saveHabits(items: List<HabitItem>) = saveJson(KEY_HABITS, items)

    fun loadTasks(): List<PlannerTask> = loadList(KEY_TASKS, Array<PlannerTask>::class.java)
    fun saveTasks(items: List<PlannerTask>) = saveJson(KEY_TASKS, items)

    fun loadFamilyDrafts(): List<FamilyEventDraft> = loadList(KEY_FAMILY, Array<FamilyEventDraft>::class.java)
    fun saveFamilyDrafts(items: List<FamilyEventDraft>) = saveJson(KEY_FAMILY, items)

    fun loadDashboardConfig(): DashboardConfig {
        val raw = prefs.getString(KEY_DASHBOARD_CONFIG, null) ?: return DashboardConfigManager.defaultConfig()
        return DashboardConfigManager.decodeJson(raw) ?: DashboardConfigManager.defaultConfig()
    }

    fun saveDashboardConfig(config: DashboardConfig) {
        prefs.edit().putString(KEY_DASHBOARD_CONFIG, DashboardConfigManager.encodeJson(config)).apply()
    }

    private fun <T> loadList(key: String, clazz: Class<Array<T>>): List<T> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching { gson.fromJson(raw, clazz).toList() }.getOrDefault(emptyList())
    }

    private fun saveJson(key: String, value: Any) {
        prefs.edit().putString(key, gson.toJson(value)).apply()
    }

    companion object {
        private const val PREFS_NAME = "lifestyle_prefs_v3"
        private const val KEY_REMINDERS = "smart_reminders"
        private const val KEY_WORSHIP = "worship_records"
        private const val KEY_HABITS = "habits"
        private const val KEY_TASKS = "planner_tasks"
        private const val KEY_FAMILY = "family_drafts"
        private const val KEY_DASHBOARD_CONFIG = "dashboard_config"
    }
}
