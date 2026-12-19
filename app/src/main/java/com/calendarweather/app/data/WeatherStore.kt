package com.calendarweather.app.data

import android.content.Context
import com.google.gson.Gson

/**
 * خلاصه آخرین وضعیت هوا برای نمایش در ویجت‌های صفحه اصلی
 * (ویجت بدون باز کردن برنامه از این حافظه می‌خواند)
 */

/** خلاصه یک روز برای ویجت بزرگ (پیش‌بینی چند روز آینده) */
data class WidgetDay(
    val date: String? = null,
    val code: Int? = null,
    val max: Double? = null,
    val min: Double? = null
)

data class WeatherSummary(
    val city: String = "",
    val temp: Double? = null,
    val desc: String = "",
    val max: Double? = null,
    val min: Double? = null,
    val code: Int? = null,
    val isDay: Int? = null,
    val daily: List<WidgetDay>? = null
)

class WeatherStore(context: Context) {

    private val prefs = context.getSharedPreferences("weather_summary_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): WeatherSummary? {
        val json = prefs.getString(KEY_SUMMARY, null) ?: return null
        return runCatching { gson.fromJson(json, WeatherSummary::class.java) }.getOrNull()
    }

    fun save(summary: WeatherSummary) {
        prefs.edit().putString(KEY_SUMMARY, gson.toJson(summary)).apply()
    }

    companion object {
        private const val KEY_SUMMARY = "last_summary"
    }
}
