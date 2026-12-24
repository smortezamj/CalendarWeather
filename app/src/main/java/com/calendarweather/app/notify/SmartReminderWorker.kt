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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.calendarweather.app.R
import com.calendarweather.app.lifestyle.LifestyleStore
import com.calendarweather.app.lifestyle.ReminderScheduler
import com.calendarweather.app.lifestyle.SmartReminder
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker scheduling exact per-reminder [OneTimeWorkRequest] jobs.
 *
 * - ONCE: delivered once, then marked disabled + completed (never rescheduled).
 * - DAILY / WEEKLY: next valid occurrence is scheduled strictly after delivery.
 * - Permission denied: never marks a reminder as delivered or falsely reports success.
 */
class SmartReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID) ?: return Result.success()
        val store = LifestyleStore(applicationContext)
        val all = store.loadReminders()
        val reminder = all.firstOrNull { it.id == reminderId } ?: return Result.success()

        if (!reminder.enabled || reminder.completed || !reminder.isValidSchedule()) {
            return Result.success()
        }

        if (!hasNotificationPermission(applicationContext)) {
            // Do not mark delivered or spam retries when user denied notifications.
            return Result.success()
        }

        val delivered = showNotification(
            id = reminder.id.hashCode(),
            title = reminder.title,
            body = "یادآور برنامه‌ریزی‌شده (${reminder.repeat.labelFa})"
        )
        if (!delivered) return Result.success()

        val nowMillis = System.currentTimeMillis()
        val updated = ReminderScheduler.afterDelivery(reminder, nowMillis)
        val nextList = all.map { if (it.id == reminder.id) updated else it }
        store.saveReminders(nextList)

        if (updated.enabled && !updated.completed) {
            scheduleReminder(applicationContext, updated, nowMillis)
        } else {
            cancelReminder(applicationContext, updated.id)
        }
        return Result.success()
    }

    private fun showNotification(id: Int, title: String, body: String): Boolean {
        val context = applicationContext
        if (!hasNotificationPermission(context)) return false

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "یادآورهای هوشمند",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return false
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
        return true
    }

    companion object {
        const val CHANNEL_ID = "smart_reminders_v3"
        const val KEY_REMINDER_ID = "reminder_id"
        private const val LEGACY_PERIODIC_WORK = "smartReminderPeriodicWork"

        fun hasNotificationPermission(context: Context): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

        /**
         * Schedules the next valid occurrence for a single reminder using a unique work name.
         * Returns the scheduled trigger epoch millis, or `null` if cancelled / not schedulable.
         */
        fun scheduleReminder(
            context: Context,
            reminder: SmartReminder,
            nowMillis: Long = System.currentTimeMillis()
        ): Long? {
            val wm = WorkManager.getInstance(context)
            val workName = ReminderScheduler.uniqueWorkName(reminder.id)
            val triggerAt = ReminderScheduler.nextTriggerMillis(reminder, nowMillis)
            if (triggerAt == null) {
                wm.cancelUniqueWork(workName)
                return null
            }
            val delayMillis = (triggerAt - nowMillis).coerceAtLeast(1_000L)
            val request = OneTimeWorkRequestBuilder<SmartReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_REMINDER_ID to reminder.id))
                .build()
            wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
            return triggerAt
        }

        fun cancelReminder(context: Context, reminderId: String) {
            WorkManager.getInstance(context).cancelUniqueWork(ReminderScheduler.uniqueWorkName(reminderId))
        }

        /**
         * Reconciles all stored reminders after app start/update and cancels the legacy
         * periodic polling job to prevent duplicate scheduling and battery drain.
         */
        fun reconcileAll(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(LEGACY_PERIODIC_WORK)
            val reminders = LifestyleStore(context).loadReminders()
            val nowMillis = System.currentTimeMillis()
            reminders.forEach { reminder ->
                if (reminder.enabled && !reminder.completed && reminder.isValidSchedule()) {
                    scheduleReminder(context, reminder, nowMillis)
                } else {
                    cancelReminder(context, reminder.id)
                }
            }
        }
    }
}
