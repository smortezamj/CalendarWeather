package com.calendarweather.app.weather

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * سرویس رایگان اوقات شرعی Aladhan
 * روش ۷ = مؤسسه ژئوفیزیک دانشگاه تهران (روش رسمی ایران)
 */
data class Timings(
    val Fajr: String? = null,
    val Sunrise: String? = null,
    val Dhuhr: String? = null,
    val Asr: String? = null,
    val Sunset: String? = null,
    val Maghrib: String? = null,
    val Isha: String? = null
)

data class PrayerData(val timings: Timings? = null)

data class PrayerResponse(val data: PrayerData? = null)

interface AladhanApi {

    @GET("v1/timings/{date}")
    suspend fun timings(
        @Path("date") date: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 7
    ): PrayerResponse
}

object PrayerApiClient {

    val api: AladhanApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.aladhan.com/")
            .client(ApiClient.httpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AladhanApi::class.java)
    }

    /** جهت قبله بر حسب درجه از شمال (حساب محلی، بدون اینترنت) */
    fun qiblaDirection(lat: Double, lng: Double): Int {
        val kaabaLat = Math.toRadians(21.4225)
        val kaabaLng = Math.toRadians(39.8262)
        val phi = Math.toRadians(lat)
        val dLng = kaabaLng - Math.toRadians(lng)
        val y = Math.sin(dLng)
        val x = Math.cos(phi) * Math.tan(kaabaLat) - Math.sin(phi) * Math.cos(dLng)
        val deg = Math.toDegrees(Math.atan2(y, x))
        return (((deg % 360) + 360) % 360).toInt()
    }

    /** پاکسازی رشته ساعت (حذف پسوند منطقه زمانی مثل « (IRST)») */
    fun cleanTime(raw: String?): String {
        if (raw.isNullOrBlank()) return "--"
        return raw.trim().split(" ").firstOrNull() ?: "--"
    }
}
