package com.calendarweather.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.CityStore
import com.calendarweather.app.data.SettingsStore
import com.calendarweather.app.weather.ApiClient
import com.calendarweather.app.weather.WeatherAlerts
import com.calendarweather.app.weather.WeatherCodes
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Daily morning weather notification worker scheduled for 7:00 AM local time.
 */
class WeatherNotifyWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext).load()
        if (!settings.morningNotify) return Result.success()

        val city = CityStore(applicationContext).loadCurrent()
        val response = runCatching {
            ApiClient.forecastApi.forecast(city.latitude, city.longitude)
        }.getOrElse {
            return if (runAttemptCount < 3) Result.retry() else Result.failure()
        }

        val cur = response.current
        val isDay = (cur?.is_day ?: 1) == 1
        val info = WeatherCodes.info(cur?.weather_code, isDay)
        val t = cur?.temperature_2m
        val maxT = response.daily?.temperature_2m_max?.getOrNull(0)
        val minT = response.daily?.temperature_2m_min?.getOrNull(0)

        var text = "${info.text} — ${PersianDate.faTemp(t)}"
        if (maxT != null && minT != null) {
            text += " (بیشینه ${PersianDate.faTemp(maxT)} / کمینه ${PersianDate.faTemp(minT)})"
        }
        val alert = WeatherAlerts.forForecast(response.daily).firstOrNull()
        if (alert != null) {
            text += " — هشدار: ${alert.title}"
        }

        notify("آب‌وهوای امروز در ${city.name}", text)
        return Result.success()
    }

    private fun notify(title: String, text: String) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "اعلان صبحگاهی آب‌وهوا",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pi = PendingIntent.getActivity(
            context,
            1,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "morning_weather"
        const val WORK_NAME = "morningWeatherNotification"
        private const val NOTIFICATION_ID = 2001

        /**
         * Schedules daily weather notification for 7:00 AM.
         * Pass forceUpdate = false on app startup to avoid unnecessarily resetting an active schedule.
         */
        fun schedule(context: Context, forceUpdate: Boolean = false) {
            val now = Calendar.getInstance()
            val next = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 7)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<WeatherNotifyWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(next.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                if (forceUpdate) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
