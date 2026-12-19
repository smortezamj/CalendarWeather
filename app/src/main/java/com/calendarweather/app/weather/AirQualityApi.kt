package com.calendarweather.app.weather

import androidx.compose.ui.graphics.Color
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * سرویس رایگان کیفیت هوای Open-Meteo (شاخص استاندارد آمریکا US AQI)
 */
data class AirCurrent(
    val time: String? = null,
    val us_aqi: Double? = null,
    val pm2_5: Double? = null,
    val pm10: Double? = null,
    val ozone: Double? = null
)

data class AirQualityResponse(val current: AirCurrent? = null)

data class AqiCategory(val label: String, val color: Color)

interface AirQualityApi {

    @GET("v1/air-quality")
    suspend fun airQuality(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "us_aqi,pm2_5,pm10,ozone",
        @Query("timezone") timezone: String = "auto"
    ): AirQualityResponse
}

object AirClient {

    val api: AirQualityApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://air-quality-api.open-meteo.com/")
            .client(ApiClient.httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AirQualityApi::class.java)
    }

    /** دسته‌بندی استاندارد شاخص کیفیت هوا */
    fun category(aqi: Double): AqiCategory = when {
        aqi <= 50 -> AqiCategory("خوب", Color(0xFF43A047))
        aqi <= 100 -> AqiCategory("متوسط", Color(0xFFF9A825))
        aqi <= 150 -> AqiCategory("ناسالم برای گروه‌های حساس", Color(0xFFFB8C00))
        aqi <= 200 -> AqiCategory("ناسالم", Color(0xFFE53935))
        aqi <= 300 -> AqiCategory("خیلی ناسالم", Color(0xFF8E24AA))
        else -> AqiCategory("خطرناک", Color(0xFFB71C1C))
    }
}
