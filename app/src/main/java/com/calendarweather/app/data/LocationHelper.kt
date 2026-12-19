package com.calendarweather.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fetches current device location using native Android LocationManager (no Play Services required)
 * and resolves a localized Persian city name via Geocoder.
 */
object LocationHelper {

    private val executor = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val persianLocale: Locale = Locale.forLanguageTag("fa")

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Retrieves the current city and always invokes [onResult] on the main thread.
     */
    @SuppressLint("MissingPermission")
    fun fetchCity(context: Context, onResult: (City?) -> Unit) {
        if (!hasPermission(context)) {
            main.post { onResult(null) }
            return
        }
        val appContext = context.applicationContext
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        fun deliver(city: City?) = main.post { onResult(city) }

        fun addressToCity(location: Location, address: Address?): City = City(
            name = address?.locality ?: address?.subAdminArea ?: address?.adminArea ?: "موقعیت من",
            country = address?.countryName,
            admin1 = null,
            latitude = location.latitude,
            longitude = location.longitude
        )

        fun resolve(location: Location) {
            if (!Geocoder.isPresent()) {
                deliver(addressToCity(location, null))
                return
            }
            val geocoder = Geocoder(appContext, persianLocale)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    geocoder.getFromLocation(
                        location.latitude,
                        location.longitude,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                deliver(addressToCity(location, addresses.firstOrNull()))
                            }

                            override fun onError(errorMessage: String?) {
                                deliver(addressToCity(location, null))
                            }
                        }
                    )
                }.onFailure {
                    deliver(addressToCity(location, null))
                }
            } else {
                executor.execute {
                    val city = runCatching {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                        addressToCity(location, addresses?.firstOrNull())
                    }.getOrElse {
                        addressToCity(location, null)
                    }
                    deliver(city)
                }
            }
        }

        // Reuse a recent cached location if it is fresher than 15 minutes.
        val freshNanos = 15L * 60L * 1_000_000_000L
        for (provider in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (last != null &&
                SystemClock.elapsedRealtimeNanos() - last.elapsedRealtimeNanos < freshNanos
            ) {
                resolve(last)
                return
            }
        }

        val primaryProvider =
            if (runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                LocationManager.GPS_PROVIDER
            } else {
                LocationManager.NETWORK_PROVIDER
            }

        fun requestOnce(provider: String, onLoc: (Location?) -> Unit) {
            val done = AtomicBoolean(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                val timeoutRunnable = Runnable {
                    if (done.compareAndSet(false, true)) {
                        signal.cancel()
                        onLoc(null)
                    }
                }
                main.postDelayed(timeoutRunnable, 20_000L)
                val started = runCatching {
                    lm.getCurrentLocation(provider, signal, executor) { location ->
                        if (done.compareAndSet(false, true)) {
                            main.removeCallbacks(timeoutRunnable)
                            onLoc(location)
                        }
                    }
                }.isSuccess
                if (!started && done.compareAndSet(false, true)) {
                    main.removeCallbacks(timeoutRunnable)
                    onLoc(null)
                }
            } else {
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
                    lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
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
                }, 20_000L)
            }
        }

        requestOnce(primaryProvider) { loc ->
            if (loc != null) {
                resolve(loc)
            } else {
                val fallbackProvider = if (primaryProvider == LocationManager.GPS_PROVIDER) {
                    LocationManager.NETWORK_PROVIDER
                } else {
                    LocationManager.GPS_PROVIDER
                }
                requestOnce(fallbackProvider) { loc2 ->
                    if (loc2 != null) resolve(loc2) else deliver(null)
                }
            }
        }
    }
}
