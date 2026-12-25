package com.calendarweather.app

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendarweather.app.audio.AudioAlarmScheduler
import com.calendarweather.app.audio.AudioStore
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.AppSettings
import com.calendarweather.app.data.BackupCodec
import com.calendarweather.app.data.City
import com.calendarweather.app.data.CityStore
import com.calendarweather.app.data.PersonalEvent
import com.calendarweather.app.data.PersonalEventStore
import com.calendarweather.app.data.SettingsStore
import com.calendarweather.app.data.WeatherStore
import com.calendarweather.app.data.WeatherSummary
import com.calendarweather.app.data.WidgetDay
import com.calendarweather.app.lifestyle.LifestyleStore
import com.calendarweather.app.notify.SmartReminderWorker
import com.calendarweather.app.notify.WeatherNotifyWorker
import com.calendarweather.app.weather.AirClient
import com.calendarweather.app.weather.AirCurrent
import com.calendarweather.app.weather.ApiClient
import com.calendarweather.app.weather.ForecastResponse
import com.calendarweather.app.weather.GeoResult
import com.calendarweather.app.weather.PrayerApiClient
import com.calendarweather.app.weather.Timings
import com.calendarweather.app.weather.WeatherCodes
import com.calendarweather.app.widget.WeatherWidgetBig
import com.calendarweather.app.widget.WeatherWidgetProvider
import com.google.gson.Gson
import com.google.gson.JsonElement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Locale
import java.util.UUID

/**
 * Central application state holder for selected city, search, favorites,
 * weather forecast, prayer times, air quality, personal events, and settings.
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val cityStore = CityStore(app)
    private val eventStore = PersonalEventStore(app)
    private val settingsStore = SettingsStore(app)
    private val weatherStore = WeatherStore(app)
    private val lifestyleStore = LifestyleStore(app)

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

    data class CityWeatherInfo(
        val city: City,
        val temp: Double?,
        val code: Int?,
        val isDay: Boolean
    )

    data class CitiesWeatherState(
        val loading: Boolean = false,
        val error: String? = null,
        val items: List<CityWeatherInfo> = emptyList()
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

    private val _citiesWeather = MutableStateFlow(CitiesWeatherState())
    val citiesWeather: StateFlow<CitiesWeatherState> = _citiesWeather

    private val gson = Gson()

    init {
        refreshWeather()
    }

    fun refreshWeather() {
        refreshForecast()
        refreshPrayer()
        refreshAir()
    }

    private fun refreshForecast(clearExisting: Boolean = false) {
        val current = _city.value
        val previousData = if (clearExisting) null else _weather.value.data
        _weather.value = WeatherState(loading = true, error = null, data = previousData)
        viewModelScope.launch {
            runCatching {
                ApiClient.forecastApi.forecast(current.latitude, current.longitude)
            }.onSuccess { response ->
                _weather.value = WeatherState(loading = false, error = null, data = response)
                val cur = response.current
                val info = WeatherCodes.info(cur?.weather_code, (cur?.is_day ?: 1) == 1)
                val daily = response.daily
                weatherStore.save(
                    WeatherSummary(
                        city = current.name,
                        temp = cur?.temperature_2m,
                        desc = info.text,
                        max = daily?.temperature_2m_max?.getOrNull(0),
                        min = daily?.temperature_2m_min?.getOrNull(0),
                        code = cur?.weather_code,
                        isDay = cur?.is_day,
                        daily = daily?.time?.take(5)?.mapIndexed { i, date ->
                            WidgetDay(
                                date = date,
                                code = daily.weather_code.getOrNull(i),
                                max = daily.temperature_2m_max.getOrNull(i),
                                min = daily.temperature_2m_min.getOrNull(i)
                            )
                        }
                    )
                )
                WeatherWidgetProvider.pushAll(getApplication())
                WeatherWidgetBig.pushAll(getApplication())
            }.onFailure { e ->
                _weather.value = WeatherState(
                    loading = false,
                    error = errorText(e),
                    data = previousData
                )
            }
        }
    }

    private fun refreshPrayer(clearExisting: Boolean = false) {
        val current = _city.value
        val previousData = if (clearExisting) null else _prayer.value.data
        _prayer.value = PrayerState(loading = true, error = null, data = previousData)
        viewModelScope.launch {
            runCatching {
                val g = PersianDate.jdnToGregorian(PersianDate.todayJdn())
                val dateStr = String.format(Locale.US, "%02d-%02d-%04d", g.d, g.m, g.y)
                PrayerApiClient.api.timings(dateStr, current.latitude, current.longitude)
                    .data?.timings
            }.onSuccess { timings ->
                _prayer.value = PrayerState(loading = false, error = null, data = timings)
                if (timings != null) {
                    val app = getApplication<Application>()
                    AudioStore(app).saveLastPrayerTimings(timings, current.name)
                    AudioAlarmScheduler.reconcile(app, timingsOverride = timings, isDemoMode = false)
                }
            }.onFailure {
                _prayer.value = PrayerState(
                    loading = false,
                    error = if (previousData == null) "دریافت اوقات شرعی ناموفق بود" else null,
                    data = previousData
                )
            }
        }
    }

    private fun refreshAir(clearExisting: Boolean = false) {
        val current = _city.value
        val previousData = if (clearExisting) null else _air.value.data
        _air.value = AirState(loading = true, error = null, data = previousData)
        viewModelScope.launch {
            runCatching {
                AirClient.api.airQuality(current.latitude, current.longitude).current
            }.onSuccess { airCurrent ->
                _air.value = AirState(loading = false, error = null, data = airCurrent)
            }.onFailure {
                _air.value = AirState(
                    loading = false,
                    error = if (previousData == null) "دریافت کیفیت هوا ناموفق بود" else null,
                    data = previousData
                )
            }
        }
    }

    fun selectCity(c: City) {
        val cityChanged = c.name != _city.value.name ||
            c.latitude != _city.value.latitude ||
            c.longitude != _city.value.longitude
        _city.value = c
        cityStore.saveCurrent(c)
        refreshForecast(clearExisting = cityChanged)
        refreshPrayer(clearExisting = cityChanged)
        refreshAir(clearExisting = cityChanged)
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
        if (existing >= 0) {
            list.removeAt(existing)
        } else {
            list.add(c)
        }
        _favorites.value = list
        cityStore.saveFavorites(list)
        if (_citiesWeather.value.items.isNotEmpty()) {
            _citiesWeather.value = _citiesWeather.value.copy(
                items = _citiesWeather.value.items.filter { item ->
                    list.any {
                        it.name == item.city.name &&
                            it.latitude == item.city.latitude &&
                            it.longitude == item.city.longitude
                    }
                }
            )
        }
    }

    fun isFavorite(c: City): Boolean =
        _favorites.value.any {
            it.name == c.name && it.latitude == c.latitude && it.longitude == c.longitude
        }

    /**
     * Fetches current weather for all favorite cities.
     * Supports both single-object (1 city) and array (multiple cities) responses from Open-Meteo.
     */
    fun refreshCitiesWeather() {
        val favs = _favorites.value
        if (favs.isEmpty()) {
            _citiesWeather.value = CitiesWeatherState(loading = false, error = null, items = emptyList())
            return
        }
        val previousItems = _citiesWeather.value.items
        _citiesWeather.value = CitiesWeatherState(loading = true, error = null, items = previousItems)

        viewModelScope.launch {
            runCatching {
                val element = ApiClient.forecastApi.forecastMulti(
                    latitude = favs.joinToString(",") { it.latitude.toString() },
                    longitude = favs.joinToString(",") { it.longitude.toString() }
                )
                parseMultiForecast(element)
            }.onSuccess { responses ->
                val items = responses.mapIndexedNotNull { i, r ->
                    favs.getOrNull(i)?.let { c ->
                        CityWeatherInfo(
                            city = c,
                            temp = r.current?.temperature_2m,
                            code = r.current?.weather_code,
                            isDay = (r.current?.is_day ?: 1) == 1
                        )
                    }
                }
                _citiesWeather.value = CitiesWeatherState(
                    loading = false,
                    error = if (items.isEmpty()) "اطلاعاتی برای شهرهای انتخابی دریافت نشد" else null,
                    items = items
                )
            }.onFailure { e ->
                _citiesWeather.value = CitiesWeatherState(
                    loading = false,
                    error = errorText(e),
                    items = previousItems
                )
            }
        }
    }

    private fun parseMultiForecast(element: JsonElement): List<ForecastResponse> {
        return when {
            element.isJsonArray -> element.asJsonArray.mapNotNull { item ->
                runCatching { gson.fromJson(item, ForecastResponse::class.java) }.getOrNull()
            }
            element.isJsonObject -> listOfNotNull(
                runCatching { gson.fromJson(element, ForecastResponse::class.java) }.getOrNull()
            )
            else -> emptyList()
        }
    }

    // ---------- Personal Events ----------

    fun addPersonalEvent(title: String, month: Int, day: Int, remind: Boolean) {
        val id = UUID.randomUUID().toString()
        _personalEvents.value = _personalEvents.value +
            PersonalEvent(id = id, title = title, month = month, day = day, remind = remind)
        eventStore.save(_personalEvents.value)
    }

    fun removePersonalEvent(id: String) {
        _personalEvents.value = _personalEvents.value.filter { it.id != id }
        eventStore.save(_personalEvents.value)
    }

    /** Exports personal events and v3.0 lifestyle data as a versioned JSON backup off the main thread. */
    fun exportEvents(uri: android.net.Uri) {
        val app = getApplication<Application>()
        val eventsSnapshot = _personalEvents.value.toList()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val lifestyleSnapshot = BackupCodec.loadLifestyleFromStore(lifestyleStore)
                    val json = BackupCodec.encode(eventsSnapshot, lifestyleSnapshot, appVersion = "3.0")
                    val stream = app.contentResolver.openOutputStream(uri)
                        ?: error("Output stream unavailable")
                    stream.use { os ->
                        os.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
            }
            val message = if (result.isSuccess) {
                "پشتیبان‌گیری اطلاعات انجام شد"
            } else {
                "ذخیره فایل ناموفق بود"
            }
            Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Imports and validates either v3.0 versioned backups (personal events + lifestyle_prefs_v3)
     * or legacy v2.4 JSON array backups (personal events only) off the main thread.
     */
    fun importEvents(uri: android.net.Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = app.contentResolver.openInputStream(uri)
                        ?: error("Input stream unavailable")
                    val json = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                    val decoded = BackupCodec.decode(json)
                    val existingLifestyle = BackupCodec.loadLifestyleFromStore(lifestyleStore)
                    BackupCodec.merge(
                        existingEvents = _personalEvents.value,
                        existingLifestyle = existingLifestyle,
                        incoming = decoded
                    )
                }
            }
            result.onSuccess { merged ->
                if (merged.addedEventsCount == 0 && merged.addedLifestyleCount == 0) {
                    Toast.makeText(app, "مورد جدید معتبری در فایل پیدا نشد", Toast.LENGTH_SHORT).show()
                    return@onSuccess
                }
                if (merged.addedEventsCount > 0) {
                    _personalEvents.value = merged.personalEvents
                    eventStore.save(merged.personalEvents)
                }
                if (!merged.isLegacyFormat && merged.addedLifestyleCount > 0) {
                    BackupCodec.saveLifestyleToStore(lifestyleStore, merged.lifestyle)
                    if (merged.lifestyle.smartReminders.any { it.enabled && !it.completed && it.isValidSchedule() }) {
                        SmartReminderWorker.reconcileAll(app)
                    }
                }
                val message = when {
                    merged.addedEventsCount > 0 && merged.addedLifestyleCount > 0 ->
                        "${PersianDate.faNum(merged.addedEventsCount)} رویداد و ${PersianDate.faNum(merged.addedLifestyleCount)} مورد دیگر بازیابی شد"
                    merged.addedEventsCount > 0 ->
                        "${PersianDate.faNum(merged.addedEventsCount)} رویداد جدید بازیابی شد"
                    else ->
                        "${PersianDate.faNum(merged.addedLifestyleCount)} مورد از داده‌های نسخه ۳.۰ بازیابی شد"
                }
                Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(app, "خواندن فایل پشتیبان ناموفق بود", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ---------- Settings ----------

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

    fun setMorningNotify(on: Boolean) {
        _settings.value = _settings.value.copy(morningNotify = on)
        settingsStore.save(_settings.value)
        if (on) {
            WeatherNotifyWorker.schedule(getApplication(), forceUpdate = true)
        } else {
            WeatherNotifyWorker.cancel(getApplication())
        }
    }

    private fun errorText(e: Throwable): String = when (e) {
        is UnknownHostException -> "اتصال به اینترنت برقرار نیست"
        is SocketTimeoutException -> "پاسخی از سرور دریافت نشد؛ دوباره تلاش کنید"
        else -> "خطا در دریافت اطلاعات آب‌وهوا"
    }
}
