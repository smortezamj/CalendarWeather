package com.calendarweather.app.agriculture

import android.content.Context

/**
 * Dedicated SharedPreferences store for free Agriculture Irrigation Management.
 * Uses an isolated preferences file (`irrigation_prefs_v1`) so existing v2.4/v3.0
 * user data and backup schemas remain untouched and fully safe.
 */
class IrrigationStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSchedules(): List<IrrigationSchedule> =
        IrrigationCodec.decodeSchedules(prefs.getString(KEY_SCHEDULES, null))

    fun saveSchedules(items: List<IrrigationSchedule>) {
        prefs.edit().putString(KEY_SCHEDULES, IrrigationCodec.encodeSchedules(items)).apply()
    }

    fun loadHistory(): List<IrrigationHistoryEntry> =
        IrrigationCodec.decodeHistory(prefs.getString(KEY_HISTORY, null))

    fun saveHistory(items: List<IrrigationHistoryEntry>) {
        // Keep the latest 300 entries to prevent unbounded SharedPreferences growth.
        val trimmed = items.sortedByDescending { it.recordedAtMillis }.take(MAX_HISTORY_ENTRIES)
        prefs.edit().putString(KEY_HISTORY, IrrigationCodec.encodeHistory(trimmed)).apply()
    }

    companion object {
        const val PREFS_NAME = "irrigation_prefs_v1"
        private const val KEY_SCHEDULES = "schedules_json"
        private const val KEY_HISTORY = "history_json"
        private const val MAX_HISTORY_ENTRIES = 300
    }
}
