package com.calendarweather.app.rakat

import android.content.Context
import com.google.gson.Gson

/**
 * SharedPreferences-backed persistence for Rakat Counter settings and session state.
 */
class RakatStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadSettings(): RakatSettings {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return RakatSettings()
        return runCatching {
            val loaded = gson.fromJson(json, RakatSettings::class.java) ?: RakatSettings()
            loaded.copy(
                cooldownSeconds = loaded.cooldownSeconds.coerceIn(2, 20)
            )
        }.getOrDefault(RakatSettings())
    }

    fun saveSettings(settings: RakatSettings) {
        prefs.edit().putString(KEY_SETTINGS, gson.toJson(settings)).apply()
    }

    fun loadSession(): RakatSession? {
        val json = prefs.getString(KEY_SESSION, null) ?: return null
        return runCatching {
            val loaded = gson.fromJson(json, RakatSession::class.java) ?: return null
            val target = loaded.targetRakats.takeIf { it in VALID_TARGETS } ?: 4
            loaded.copy(
                targetRakats = target,
                currentRakat = loaded.currentRakat.coerceIn(0, target)
            )
        }.getOrNull()
    }

    fun saveSession(session: RakatSession) {
        prefs.edit().putString(KEY_SESSION, gson.toJson(session)).apply()
    }

    fun clearSession() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    companion object {
        private const val PREFS_NAME = "rakat_counter_prefs"
        private const val KEY_SETTINGS = "rakat_settings"
        private const val KEY_SESSION = "rakat_session"
        val VALID_TARGETS = listOf(2, 3, 4)
    }
}
