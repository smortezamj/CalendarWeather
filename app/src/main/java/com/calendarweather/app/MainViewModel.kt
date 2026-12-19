package com.calendarweather.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.AppSettings
import com.calendarweather.app.data.City
import com.calendarweather.app.data.CityStore
import com.calendarweather.app.data.PersonalEvent
import com.calendarweather.app.data.PersonalEventStore
import com.calendarweather.app.data.SettingsStore
import com.calendarweather.app.data.WeatherStore
import com.calendarweather.app.data.WeatherSummary
import com.calendarweather.app.weather.AirClient
import com.calendarweather.app.weather.AirCurrent
import com.calendarweather.app.weather.ApiClient
import com.calendarweather.app.weather.ForecastResponse
import com.calendarweather.app.weather.GeoResult
import com.calendarweather.app.weather.PrayerApiClient
import com.calendarweather.app.weather.Timings
import com.calendarweather.app.weather.WeatherCodes
import com.calendarweather.app.widget.WeatherWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * لایه وضعیت اپلیکیشن: شهر، جستجو، علاقه‌مندی‌ها، آب‌وهوا، اوقات شرعی،
 * کیفیت هوا، مناسبت‌های شخصی و تنظیمات
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val cityStore = CityStore(app)
    private val eventStore = PersonalEventStore(app)
    private val settingsStore = SettingsStore(app)
    private val weatherStore = WeatherStore(app)

    data class WeatherState(
        val loading: Boolean = false,
        val error: String? = null,
        val data: ForecastResponse? = null
    )

    data class PrayerState(
        val loading: Boolean = false,
        val error: String? = null,
        val data: Timings? = null
    )

    data class AirState(
        val loading: Boolean = false,
        val error: String? = null,
        val data: AirCurrent? = null
    )

    private val _city = MutableStateFlow(cityStore.loadCurrent())
    val city: StateFlow<City> = _city

    private val _favorites = MutableStateFlow(cityStore.loadFavorites())
    val favorites: StateFlow<List<City>> = _favorites

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather

    private val _prayer = MutableStateFlow(PrayerState())
    val prayer: StateFlow<PrayerState> = _prayer

    private val _air = MutableStateFlow(AirState())
    val air: StateFlow<AirState> = _air

    private val _searchResults = MutableStateFlow<List<GeoResult>>(emptyList())
    val searchResults: StateFlow<List<GeoResult>> = _searchResults

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching

    private val _personalEvents = MutableStateFlow(eventStore.load())
    val personalEvents: StateFlow<List<PersonalEvent>> = _personalEvents

    private val _settings = MutableStateFlow(settingsStore.load())
    val settings: StateFlow<AppSettings> = _settings

    init {
        refreshWeather()
    }

    fun refreshWeather() {
        refreshForecast()
        refreshPrayer()
        refreshAir()
    }

    private fun refreshForecast() {
        val current = _city.value
        _weather.value = WeatherState(loading = true)
        viewModelScope.launch {
            runCatching {
                ApiClient.forecastApi.forecast(current.latitude, current.longitude)
            }.onSuccess { response ->
                _weather.value = WeatherState(data = response)
                // ذخیره خلاصه هوا برای ویجت + بروزرسانی ویجت‌ها
                val cur = response.current
                val info = WeatherCodes.info(cur?.weather_code, (cur?.is_day ?: 1) == 1)
                weatherStore.save(
                    WeatherSummary(
                        city = current.name,
                        temp = cur?.temperature_2m,
                        desc = info.text,
                        max = response.daily?.temperature_2m_max?.getOrNull(0),
                        min = response.daily?.temperature_2m_min?.getOrNull(0)
                    )
                )
                WeatherWidgetProvider.pushAll(getApplication())
            }.onFailure { e ->
                _weather.value = WeatherState(error = errorText(e))
            }
        }
    }

    private fun refreshPrayer() {
        val current = _city.value
        _prayer.value = PrayerState(loading = true)
        viewModelScope.launch {
            runCatching {
                val g = PersianDate.jdnToGregorian(PersianDate.todayJdn())
                val dateStr =
                    String.format(java.util.Locale.US, "%02d-%02d-%04d", g.d, g.m, g.y)
                PrayerApiClient.api.timings(dateStr, current.latitude, current.longitude)
                    .data?.timings
            }.onSuccess { timings ->
                _prayer.value = PrayerState(data = timings)
            }.onFailure {
                _prayer.value = PrayerState(error = "دریافت اوقات شرعی ناموفق بود")
            }
        }
    }

    private fun refreshAir() {
        val current = _city.value
        _air.value = AirState(loading = true)
        viewModelScope.launch {
            runCatching {
                AirClient.api.airQuality(current.latitude, current.longitude).current
            }.onSuccess { airCurrent ->
                _air.value = AirState(data = airCurrent)
            }.onFailure {
                _air.value = AirState(error = "دریافت کیفیت هوا ناموفق بود")
            }
        }
    }

    fun selectCity(c: City) {
        _city.value = c
        cityStore.saveCurrent(c)
        refreshWeather()
    }

    fun search(query: String) {
        viewModelScope.launch {
            _searching.value = true
            runCatching {
                ApiClient.geocodingApi.searchCity(query)
            }.onSuccess { response ->
                _searchResults.value = response.results ?: emptyList()
            }.onFailure {
                _searchResults.value = emptyList()
            }
            _searching.value = false
        }
    }

    fun clearSearch() {
        _searchResults.value = emptyList()
        _searching.value = false
    }

    fun toggleFavorite(c: City) {
        val list = _favorites.value.toMutableList()
        val existing = list.indexOfFirst {
            it.name == c.name && it.latitude == c.latitude && it.longitude == c.longitude
        }
        if (existing >= 0) list.removeAt(existing) else list.add(c)
        _favorites.value = list
        cityStore.saveFavorites(list)
    }

    fun isFavorite(c: City): Boolean =
        _favorites.value.any {
            it.name == c.name && it.latitude == c.latitude && it.longitude == c.longitude
        }

    // ---------- مناسبت‌های شخصی ----------

    fun addPersonalEvent(title: String, month: Int, day: Int, remind: Boolean) {
        val id = java.util.UUID.randomUUID().toString()
        _personalEvents.value = _personalEvents.value +
            PersonalEvent(id = id, title = title, month = month, day = day, remind = remind)
        eventStore.save(_personalEvents.value)
    }

    fun removePersonalEvent(id: String) {
        _personalEvents.value = _personalEvents.value.filter { it.id != id }
        eventStore.save(_personalEvents.value)
    }

    // ---------- تنظیمات ----------

    fun setThemeMode(mode: Int) {
        _settings.value = _settings.value.copy(themeMode = mode)
        settingsStore.save(_settings.value)
    }

    fun setAccent(index: Int) {
        _settings.value = _settings.value.copy(accent = index)
        settingsStore.save(_settings.value)
    }

    fun setFontIndex(index: Int) {
        _settings.value = _settings.value.copy(fontIndex = index)
        settingsStore.save(_settings.value)
    }

    private fun errorText(e: Throwable): String = when (e) {
        is UnknownHostException -> "اتصال به اینترنت برقرار نیست"
        is SocketTimeoutException -> "پاسخی از سرور دریافت نشد؛ دوباره تلاش کنید"
        else -> "خطا در دریافت اطلاعات آب‌وهوا"
    }
}
