package com.calendarweather.app.weather

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * کلاینت سرویس رایگان Open-Meteo (بدون نیاز به کلید API)
 * - جستجوی شهر: geocoding-api.open-meteo.com
 * - پیش‌بینی هوا: api.open-meteo.com
 */

data class GeoResult(
    val name: String?,
    val country: String?,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String?
)

data class GeoResponse(val results: List<GeoResult>?)

data class CurrentBlock(
    val time: String?,
    val temperature_2m: Double?,
    val apparent_temperature: Double?,
    val relative_humidity_2m: Int?,
    val is_day: Int?,
    val precipitation: Double?,
    val weather_code: Int?,
    val wind_speed_10m: Double?,
    val wind_direction_10m: Int?
)

data class HourlyBlock(
    val time: List<String> = emptyList(),
    val temperature_2m: List<Double> = emptyList(),
    val weather_code: List<Int> = emptyList(),
    val wind_speed_10m: List<Double> = emptyList(),
    val relative_humidity_2m: List<Double> = emptyList()
)

data class DailyBlock(
    val time: List<String> = emptyList(),
    val weather_code: List<Int> = emptyList(),
    val temperature_2m_max: List<Double> = emptyList(),
    val temperature_2m_min: List<Double> = emptyList(),
    val sunrise: List<String> = emptyList(),
    val sunset: List<String> = emptyList(),
    val uv_index_max: List<Double?> = emptyList(),
    val precipitation_probability_max: List<Int?> = emptyList(),
    val precipitation_sum: List<Double?> = emptyList(),
    val wind_speed_10m_max: List<Double?> = emptyList()
)

data class ForecastResponse(
    val timezone: String?,
    val current: CurrentBlock?,
    val hourly: HourlyBlock?,
    val daily: DailyBlock?
)

interface OpenMeteoApi {

    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "fa",
        @Query("format") format: String = "json"
    ): GeoResponse

    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String =
            "temperature_2m,apparent_temperature,relative_humidity_2m,is_day," +
                "precipitation,weather_code,wind_speed_10m,wind_direction_10m",
        @Query("hourly") hourly: String =
            "temperature_2m,weather_code,wind_speed_10m,relative_humidity_2m",
        @Query("daily") daily: String =
            "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset," +
                "uv_index_max,precipitation_probability_max,precipitation_sum,wind_speed_10m_max",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") days: Int = 7
    ): ForecastResponse

    /** وضعیت فعلی چند شهر همزمان (ویژگی چند شهره Open-Meteo) */
    @GET("v1/forecast")
    suspend fun forecastMulti(
        @Query("latitude") latitude: String,
        @Query("longitude") longitude: String,
        @Query("current") current: String = "temperature_2m,weather_code,is_day",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") days: Int = 1
    ): List<ForecastResponse>
}

object ApiClient {

    private val gsonFactory = GsonConverterFactory.create()

    /** API پیش‌بینی آب‌وهوا */
    val forecastApi: OpenMeteoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(gsonFactory)
            .build()
            .create(OpenMeteoApi::class.java)
    }

    /** API جستجوی شهر */
    val geocodingApi: OpenMeteoApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .addConverterFactory(gsonFactory)
            .build()
            .create(OpenMeteoApi::class.java)
    }
}
