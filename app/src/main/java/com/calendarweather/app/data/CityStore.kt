package com.calendarweather.app.data

import android.content.Context
import com.google.gson.Gson

/** شهر انتخابی یا علاقه‌مندی کاربر */
data class City(
    val name: String = "",
    val country: String? = null,
    val admin1: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
) {
    /** توضیح کوتاه مثل: تهران، ایران */
    fun subtitle(): String =
        listOfNotNull(
            admin1?.takeIf { it.isNotBlank() && it != name },
            country?.takeIf { it.isNotBlank() }
        ).joinToString("، ")
}

/** ذخیره شهر انتخاب‌شده و شهرهای علاقه‌مندی در SharedPreferences */
class CityStore(context: Context) {

    private val prefs = context.getSharedPreferences("calendar_weather_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val defaultCity = City(
        name = "تهران",
        country = "ایران",
        admin1 = null,
        latitude = 35.6892,
        longitude = 51.3890
    )

    fun loadCurrent(): City {
        val json = prefs.getString(KEY_CURRENT, null) ?: return defaultCity
        return runCatching { gson.fromJson(json, City::class.java) }.getOrNull() ?: defaultCity
    }

    fun saveCurrent(city: City) {
        prefs.edit().putString(KEY_CURRENT, gson.toJson(city)).apply()
    }

    fun loadFavorites(): List<City> {
        val json = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching {
            gson.fromJson(json, Array<City>::class.java).toList()
        }.getOrDefault(emptyList())
    }

    fun saveFavorites(cities: List<City>) {
        prefs.edit().putString(KEY_FAVORITES, gson.toJson(cities)).apply()
    }

    companion object {
        private const val KEY_CURRENT = "current_city"
        private const val KEY_FAVORITES = "favorite_cities"
    }
}
