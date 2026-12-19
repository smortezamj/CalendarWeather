package com.calendarweather.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * تشخیص موقعیت فعلی کاربر با GPS/شبکه گوشی (فقط API خود اندروید، بدون سرویس گوگل)
 * و تبدیل مختصات به نام شهر با Geocoder سیستم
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
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            val last = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (last != null &&
                SystemClock.elapsedRealtimeNanos() - last.elapsedRealtimeNanos < fresh
            ) {
                resolve(last)
                return
            }
        }

        val provider =
            if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false))
                LocationManager.GPS_PROVIDER
            else LocationManager.NETWORK_PROVIDER

        /** یک تلاش واحد برای گرفتن موقعیت تازه، با وقفه زمانی ۲۰ ثانیه */
        fun singleUpdate(p: String, onLoc: (Location?) -> Unit) {
            val done = AtomicBoolean(false)
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (done.compareAndSet(false, true)) {
                        lm.removeUpdates(this)
                        onLoc(location)
                    }
                }

                override fun onProviderDisabled(p2: String) {
                    if (done.compareAndSet(false, true)) {
                        lm.removeUpdates(this)
                        onLoc(null)
                    }
                }

                override fun onProviderEnabled(p2: String) {}

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(p2: String?, status: Int, extras: Bundle?) {}
            }
            val started = runCatching {
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(p, listener, Looper.getMainLooper())
            }.isSuccess
            if (!started) {
                if (done.compareAndSet(false, true)) onLoc(null)
                return
            }
            main.postDelayed({
                if (done.compareAndSet(false, true)) {
                    lm.removeUpdates(listener)
                    onLoc(null)
                }
            }, 20000)
        }

        singleUpdate(provider) { loc ->
            if (loc != null) {
                resolve(loc)
            } else {
                // تلاش با فراهم‌کننده دیگر (GPS ↔ شبکه)
                val alt = if (provider == LocationManager.GPS_PROVIDER)
                    LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
                singleUpdate(alt) { loc2 ->
                    if (loc2 != null) resolve(loc2) else deliver(null)
                }
            }
        }
    }
}
