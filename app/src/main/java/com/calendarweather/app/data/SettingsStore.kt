package com.calendarweather.app.data

import android.content.Context

/**
 * تنظیمات برنامه: تم برنامه، رنگ اصلی، اندازه متن و اعلان صبحگاهی آب‌وهوا
 */
data class AppSettings(
    val themeMode: Int = 0, // ۰=سیستم، ۱=روشن، ۲=تیره
    val accent: Int = 0,    // شماره رنگ اصلی
    val fontIndex: Int = 1, // ۰=کوچک، ۱=معمولی، ۲=بزرگ
    val morningNotify: Boolean = true // اعلان صبحگاهی آب‌وهوا
) {
    fun fontScale(): Float = when (fontIndex) {
        0 -> 0.9f
        2 -> 1.15f
        else -> 1.0f
    }
}

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        themeMode = prefs.getInt(KEY_THEME, 0),
        accent = prefs.getInt(KEY_ACCENT, 0),
        fontIndex = prefs.getInt(KEY_FONT, 1),
        morningNotify = prefs.getBoolean(KEY_MORNING, true)
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putInt(KEY_THEME, settings.themeMode)
            .putInt(KEY_ACCENT, settings.accent)
            .putInt(KEY_FONT, settings.fontIndex)
            .putBoolean(KEY_MORNING, settings.morningNotify)
            .apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_ACCENT = "accent"
        private const val KEY_FONT = "font_index"
        private const val KEY_MORNING = "morning_notify"
    }
}
