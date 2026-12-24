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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.calendarweather.app.R
import com.calendarweather.app.lifestyle.LifestyleStore
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Reliable WorkManager worker for custom Smart Reminders.
 * Respects Android 13+ POST_NOTIFICATIONS permission strictly.
 */
class SmartReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminders = LifestyleStore(applicationContext).loadReminders().filter { it.enabled && it.isValidSchedule() }
        if (reminders.isEmpty()) return Result.success()

        val now = Calendar.getInstance()
        val hour = now.get(Calendar.HOUR_OF_DAY)
        val minute = now.get(Calendar.MINUTE)

        reminders.filter { r -> r.hour == hour && kotlin.math.abs(r.minute - minute) <= 15 }
            .forEach { reminder ->
                showNotification(reminder.id.hashCode(), reminder.title, "یادآور برنامه‌ریزی‌شده (${reminder.repeat.labelFa})")
            }

        return Result.success()
    }

    private fun showNotification(id: Int, title: String, body: String) {
        val context = applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "یادآورهای هوشمند",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pi = PendingIntent.getActivity(
            context,
            id,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(id, notification)
    }

    companion object {
        const val CHANNEL_ID = "smart_reminders_v3"
        const val WORK_NAME = "smartReminderPeriodicWork"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<SmartReminderWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
