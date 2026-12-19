package com.calendarweather.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.PersonalEventStore

/**
 * یادآور مناسبت‌های شخصی: هر ۲۴ ساعت یک‌بار مناسبت‌های امروز و فردا را بررسی و اعلان می‌دهد
 */
class ReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val events = PersonalEventStore(applicationContext).load()
        if (events.isEmpty()) return Result.success()

        val today = PersianDate.jdnToJalali(PersianDate.todayJdn())
        val tomorrow = PersianDate.jdnToJalali(PersianDate.todayJdn() + 1)

        events.filter { it.remind && it.month == today.m && it.day == today.d }.forEach {
            notify(
                "مناسبت امروز",
                "${it.title} — ${PersianDate.faNum(today.d)} ${PersianDate.jalaliMonths[today.m - 1]}"
            )
        }
        events.filter { it.remind && it.month == tomorrow.m && it.day == tomorrow.d }.forEach {
            notify(
                "مناسبت فردا",
                "${it.title} — ${PersianDate.faNum(tomorrow.d)} ${PersianDate.jalaliMonths[tomorrow.m - 1]}"
            )
        }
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
                    "یادآور مناسبت‌های شخصی",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pi = PendingIntent.getActivity(
            context, 0, launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify((title + text).hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "personal_events"
        const val WORK_NAME = "personalEventReminder"
    }
}
