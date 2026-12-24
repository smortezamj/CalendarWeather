package com.calendarweather.app.rakat

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * SharedPreferences-backed persistence for Rakat Counter settings and session state.
 * Safely migrates or resets legacy 3-step-per-Rakat sessions to avoid misinterpreting counts.
 */
class RakatStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadSettings(): RakatSettings {
        val json = prefs.getString(KEY_SETTINGS, null) ?: return RakatSettings()
        return runCatching {
            val obj = JsonParser.parseString(json).asJsonObject
            val vibrationEnabled = obj.get("vibrationEnabled")
                ?.takeIf { !it.isJsonNull }
                ?.asBoolean
                ?: true
            RakatSettings(vibrationEnabled = vibrationEnabled)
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

            val updatedAt = obj.get("updatedAtMillis")
                ?.takeIf { !it.isJsonNull }
                ?.asLong
                ?: System.currentTimeMillis()

            // Legacy sessions stored under the older 3-step-per-Rakat format cannot be mapped
            // unambiguously to the 2-Sajdah-per-Rakat sequence, so keep only the selected prayer.
            val storedStepsPerRakat = obj.get("stepsPerRakat")
                ?.takeIf { !it.isJsonNull }
                ?.asInt
            if (storedStepsPerRakat != PrayerType.STEPS_PER_RAKAT) {
                return@runCatching RakatSession(
                    prayerType = prayerType,
                    completedSteps = 0,
                    status = RakatSessionStatus.READY,
                    updatedAtMillis = updatedAt
                )
            }

            val rawStatus = obj.get("status")?.takeIf { !it.isJsonNull }?.asString
            val parsedStatus = rawStatus
                ?.let { name -> RakatSessionStatus.entries.firstOrNull { it.name == name } }
                ?: RakatSessionStatus.READY

            val steps = obj.get("completedSteps")
                ?.takeIf { !it.isJsonNull }
                ?.asInt
                ?.coerceIn(0, prayerType.totalSteps)
                ?: 0

            val normalizedStatus = when {
                steps >= prayerType.totalSteps -> RakatSessionStatus.COMPLETED
                steps == 0 -> RakatSessionStatus.READY
                parsedStatus == RakatSessionStatus.PAUSED -> RakatSessionStatus.COUNTING
                else -> parsedStatus
            }

            val completionPhraseShown = obj.get("completionPhraseShown")
                ?.takeIf { !it.isJsonNull }
                ?.asBoolean
                ?: false

            RakatSession(
                prayerType = prayerType,
                completedSteps = steps,
                status = normalizedStatus,
                completionPhraseShown = if (normalizedStatus == RakatSessionStatus.COMPLETED) completionPhraseShown else false,
                updatedAtMillis = updatedAt
            )
        }.getOrNull()
    }

    fun saveSession(session: RakatSession) {
        val obj = JsonObject().apply {
            addProperty("prayerType", session.prayerType.name)
            addProperty("completedSteps", session.completedSteps.coerceIn(0, session.totalSteps))
            addProperty("status", session.status.name)
            addProperty("completionPhraseShown", session.completionPhraseShown)
            addProperty("updatedAtMillis", session.updatedAtMillis)
            addProperty("stepsPerRakat", PrayerType.STEPS_PER_RAKAT)
        }
        prefs.edit().putString(KEY_SESSION, gson.toJson(obj)).apply()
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
