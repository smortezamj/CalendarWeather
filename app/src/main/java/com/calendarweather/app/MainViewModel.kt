package com.calendarweather.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calendarweather.app.data.City
import com.calendarweather.app.data.CityStore
import com.calendarweather.app.weather.ApiClient
import com.calendarweather.app.weather.ForecastResponse
import com.calendarweather.app.weather.GeoResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * لایه وضعیت اپلیکیشن: مدیریت شهر، جستجو، علاقه‌مندی‌ها و دریافت آب‌وهوا
 */
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val store = CityStore(app)

    data class WeatherState(
        val loading: Boolean = false,
        val error: String? = null,
        val data: ForecastResponse? = null
    )

    private val _city = MutableStateFlow(store.loadCurrent())
    val city: StateFlow<City> = _city

    private val _favorites = MutableStateFlow(store.loadFavorites())
    val favorites: StateFlow<List<City>> = _favorites

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather

    private val _searchResults = MutableStateFlow<List<GeoResult>>(emptyList())
    val searchResults: StateFlow<List<GeoResult>> = _searchResults

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching

    init {
        refreshWeather()
    }

    fun refreshWeather() {
        val current = _city.value
        _weather.value = WeatherState(loading = true)
        viewModelScope.launch {
            runCatching {
                ApiClient.forecastApi.forecast(current.latitude, current.longitude)
            }.onSuccess { response ->
                _weather.value = WeatherState(data = response)
            }.onFailure { e ->
                _weather.value = WeatherState(error = errorText(e))
            }
        }
    }

    fun selectCity(c: City) {
        _city.value = c
        store.saveCurrent(c)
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
        val existing = list.indexOfFirst { it.name == c.name && it.latitude == c.latitude && it.longitude == c.longitude }
        if (existing >= 0) list.removeAt(existing) else list.add(c)
        _favorites.value = list
        store.saveFavorites(list)
    }

    fun isFavorite(c: City): Boolean =
        _favorites.value.any { it.name == c.name && it.latitude == c.latitude && it.longitude == c.longitude }

    private fun errorText(e: Throwable): String = when (e) {
        is UnknownHostException -> "اتصال به اینترنت برقرار نیست"
        is SocketTimeoutException -> "پاسخی از سرور دریافت نشد؛ دوباره تلاش کنید"
        else -> "خطا در دریافت اطلاعات آب‌وهوا"
    }
}
