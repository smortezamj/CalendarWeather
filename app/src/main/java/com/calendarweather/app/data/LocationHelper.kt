package com.calendarweather.app.data

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.location.LocationManagerCompat
import androidx.core.content.ContextCompat
import android.Manifest
import android.content.pm.PackageManager
import java.util.Locale
import java.util.concurrent.Executors

/**
 * تشخیص موقعیت فعلی کاربر با GPS/شبکه گوشی (بدون سرویس گوگل پلی)
 * و تبدیل مختصات به نام شهر با Geocoder سیستم اندروید
 */
object LocationHelper {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    /** آیا مجوز موقعیت داده شده است؟ */
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * دریافت موقعیت و ساخت City از آن.
     * نتیجه همیشه روی رشته اصلی (main thread) تحویل داده می‌شود.
     */
    fun fetchCity(context: Context, onResult: (City?) -> Unit) {
        if (!hasPermission(context)) {
            onResult(null)
            return
        }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        fun deliver(city: City?) = main.post { onResult(city) }

        fun resolve(location: Location) {
            executor.execute {
                val city = runCatching {
                    if (Geocoder.isPresent()) {
                        val addresses = Geocoder(context, Locale("fa"))
                            .getFromLocation(location.latitude, location.longitude, 1)
                        val a = addresses?.firstOrNull()
                        City(
                            name = a?.locality ?: a?.subAdminArea ?: a?.adminArea ?: "موقعیت من",
                            country = a?.countryName,
                            admin1 = null,
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                    } else {
                        City(
                            name = "موقعیت من",
                            country = null,
                            admin1 = null,
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                    }
                }.getOrElse {
                    City(
                        name = "موقعیت من",
                        country = null,
                        admin1 = null,
                        latitude = location.latitude,
                        longitude = location.longitude
                    )
                }
                deliver(city)
            }
        }

        // اگر موقعیت تازه‌ای در حافظه گوشی موجود است، همان را بدون صبر استفاده کن
        val fresh = 15 * 60 * 1000_000_000L // ۱۵ دقیقه بر حسب نانوثانیه
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (p in providers) {
            val last = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (last != null &&
                SystemClock.elapsedRealtimeNanos() - last.elapsedRealtimeNanos < fresh
            ) {
                resolve(last)
                return
            }
        }

        val provider = when {
            runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false) ->
                LocationManager.GPS_PROVIDER
            else -> LocationManager.NETWORK_PROVIDER
        }

        // ساخت صریح Consumer برای جلوگیری از ابهام overload در LocationManagerCompat
        val consumer = java.util.function.Consumer<Location> { loc ->
            if (loc == null) {
                // تلاش با فراهم‌کننده دیگر
                val alt = if (provider == LocationManager.GPS_PROVIDER)
                    LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
                val altConsumer = java.util.function.Consumer<Location> { loc2 ->
                    deliver(
                        if (loc2 != null) City(
                            name = "موقعیت من",
                            country = null,
                            admin1 = null,
                            latitude = loc2.latitude,
                            longitude = loc2.longitude
                        ) else null
                    )
                }
                runCatching {
                    LocationManagerCompat.getCurrentLocation(lm, alt, null, executor, altConsumer)
                }.onFailure { deliver(null) }
            } else {
                resolve(loc)
            }
        }
        runCatching {
            LocationManagerCompat.getCurrentLocation(lm, provider, null, executor, consumer)
        }.onFailure { deliver(null) }
    }
}
