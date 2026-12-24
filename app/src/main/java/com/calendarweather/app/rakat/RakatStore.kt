package com.calendarweather.app.rakat

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser

/**
 * SharedPreferences-backed persistence for Rakat Counter settings and session state.
 */
class RakatStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadSettings(): RakatSettings {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return RakatSettings()
        return runCatching {
            val obj = JsonParser.parseString(json).asJsonObject
            val mode = obj.get("mode")
                ?.takeIf { !it.isJsonNull }
                ?.asString
                ?.let { name -> RakatCountMode.entries.firstOrNull { it.name == name } }
                ?: RakatCountMode.MANUAL
            val vibrationEnabled = obj.get("vibrationEnabled")
                ?.takeIf { !it.isJsonNull }
                ?.asBoolean
                ?: true
            val sensitivity = obj.get("sensitivity")
                ?.takeIf { !it.isJsonNull }
                ?.asString
                ?.let { name -> RakatSensitivity.entries.firstOrNull { it.name == name } }
                ?: RakatSensitivity.BALANCED
            val cooldownSeconds = obj.get("cooldownSeconds")
                ?.takeIf { !it.isJsonNull }
                ?.asInt
                ?.coerceIn(2, 20)
                ?: 5
            RakatSettings(
                mode = mode,
                vibrationEnabled = vibrationEnabled,
                sensitivity = sensitivity,
                cooldownSeconds = cooldownSeconds
            )
        }.getOrDefault(RakatSettings())
    }

    fun saveSettings(settings: RakatSettings) {
        prefs.edit().putString(KEY_SETTINGS, gson.toJson(settings)).apply()
    }

    fun loadSession(): RakatSession? {
        val json = prefs.getString(KEY_SESSION, null) ?: return null
        return runCatching {
            val obj = JsonParser.parseString(json).asJsonObject
            val prayerName = obj.get("prayerType")?.takeIf { !it.isJsonNull }?.asString
            val prayerType = prayerName
                ?.let { name -> PrayerType.entries.firstOrNull { it.name == name } }
                ?: when (obj.get("targetRakats")?.takeIf { !it.isJsonNull }?.asInt) {
                    2 -> PrayerType.FAJR
                    3 -> PrayerType.MAGHRIB
                    else -> PrayerType.DHUHR
                }

            val rawStatus = obj.get("status")?.takeIf { !it.isJsonNull }?.asString
            val parsedStatus = rawStatus
                ?.let { name -> RakatSessionStatus.entries.firstOrNull { it.name == name } }
                ?: RakatSessionStatus.READY

            val steps = when {
                obj.has("completedSteps") && !obj.get("completedSteps").isJsonNull -> {
                    obj.get("completedSteps").asInt.coerceIn(0, prayerType.totalSteps)
                }
                obj.has("currentRakat") && !obj.get("currentRakat").isJsonNull -> {
                    val legacyRakat = obj.get("currentRakat").asInt.coerceIn(0, prayerType.totalRakats)
                    if (parsedStatus == RakatSessionStatus.COMPLETED) {
                        prayerType.totalSteps
                    } else {
                        (legacyRakat * PrayerType.STEPS_PER_RAKAT).coerceIn(0, prayerType.totalSteps)
                    }
                }
                else -> 0
            }

            val normalizedStatus = if (steps >= prayerType.totalSteps) {
                RakatSessionStatus.COMPLETED
            } else {
                parsedStatus
            }

            val updatedAt = obj.get("updatedAtMillis")
                ?.takeIf { !it.isJsonNull }
                ?.asLong
                ?: System.currentTimeMillis()

            RakatSession(
                prayerType = prayerType,
                completedSteps = steps,
                status = normalizedStatus,
                updatedAtMillis = updatedAt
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
    }
}
