package com.calendarweather.app.data

import android.content.Context
import com.google.gson.Gson

/** مناسبت شخصی کاربر بر اساس تاریخ شمسی (مثل تولد و سالگرد) */
data class PersonalEvent(
    val id: String = "",
    val title: String = "",
    val month: Int = 1,
    val day: Int = 1,
    val remind: Boolean = true
)

/** ذخیره مناسبت‌های شخصی در SharedPreferences */
class PersonalEventStore(context: Context) {

    private val prefs = context.getSharedPreferences("personal_events_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): List<PersonalEvent> {
        val json = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        return runCatching {
            gson.fromJson(json, Array<PersonalEvent>::class.java).toList()
        }.getOrDefault(emptyList())
    }

    fun save(events: List<PersonalEvent>) {
        prefs.edit().putString(KEY_EVENTS, gson.toJson(events)).apply()
    }

    companion object {
        private const val KEY_EVENTS = "personal_events"
    }
}
