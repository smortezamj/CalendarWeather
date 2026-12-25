package com.calendarweather.app.audio

import android.content.Context
import com.calendarweather.app.weather.Timings
import com.google.gson.Gson

/**
 * Isolated SharedPreferences store for the free Islamic Audio Center.
 * Uses `islamic_audio_prefs_v1` so existing v2.4/v3.0 preferences remain untouched.
 */
class AudioStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadSettings(): IslamicAudioSettings =
        IslamicAudioSettings.fromJson(prefs.getString(KEY_SETTINGS, null))

    fun saveSettings(settings: IslamicAudioSettings) {
        prefs.edit().putString(KEY_SETTINGS, IslamicAudioSettings.toJson(settings)).apply()
    }

    fun loadCachedCatalog(): AudioCatalog {
        val raw = prefs.getString(KEY_CACHED_CATALOG, null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { AudioCatalogParser.parse(raw).catalog }.getOrNull()
            if (parsed != null && parsed.tracks.isNotEmpty()) {
                return parsed
            }
        }
        return AudioSampleCatalog.create()
    }

    fun hasRemoteCachedCatalog(): Boolean =
        !prefs.getString(KEY_CACHED_CATALOG, null).isNullOrBlank()

    fun saveCachedCatalogJson(json: String) {
        prefs.edit().putString(KEY_CACHED_CATALOG, json).apply()
    }

    fun clearCachedCatalog() {
        prefs.edit().remove(KEY_CACHED_CATALOG).apply()
    }

    fun saveLastPrayerTimings(timings: Timings, cityName: String) {
        prefs.edit()
            .putString(KEY_LAST_TIMINGS, gson.toJson(timings))
            .putString(KEY_LAST_CITY, cityName)
            .apply()
    }

    fun loadLastPrayerTimings(): Timings? {
        val raw = prefs.getString(KEY_LAST_TIMINGS, null) ?: return null
        return runCatching { gson.fromJson(raw, Timings::class.java) }.getOrNull()
    }

    fun loadLastCityName(): String = prefs.getString(KEY_LAST_CITY, "").orEmpty()

    /**
     * Marks an audio schedule event key as already executed to prevent duplicate playback.
     */
    fun markEventPlayed(eventKey: String): Boolean {
        val current = loadSettings()
        if (eventKey in current.playedEventKeys) return false
        saveSettings(current.copy(playedEventKeys = (current.playedEventKeys + eventKey).toList().takeLast(60).toSet()))
        return true
    }

    companion object {
        const val PREFS_NAME = "islamic_audio_prefs_v1"
        private const val KEY_SETTINGS = "audio_settings_json"
        private const val KEY_CACHED_CATALOG = "cached_catalog_json"
        private const val KEY_LAST_TIMINGS = "last_prayer_timings_json"
        private const val KEY_LAST_CITY = "last_prayer_city"
    }
}
