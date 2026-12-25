package com.calendarweather.app.agriculture

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.notify.SmartReminderWorker
import java.util.Calendar
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Pure JVM delay calculation for irrigation reminders so scheduling logic is unit-testable.
 */
object IrrigationReminderTimeCalculator {

    fun nextReminderTriggerMillis(
        schedule: IrrigationSchedule,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        if (!schedule.reminderEnabled || !schedule.isValid()) return null

        val nextJdn = IrrigationCalculator.nextIrrigationJdn(schedule)
        val gregorian = PersianDate.jdnToGregorian(nextJdn)

        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, gregorian.y)
            set(Calendar.MONTH, gregorian.m - 1)
            set(Calendar.DAY_OF_MONTH, gregorian.d)
            set(Calendar.HOUR_OF_DAY, schedule.reminderHour)
            set(Calendar.MINUTE, schedule.reminderMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If the target date is overdue or already passed today, notify shortly after now
        // only once for that next scheduled run (replaced on edit/complete to prevent duplicates).
        val targetMillis = cal.timeInMillis
        return if (targetMillis > nowMillis + 15_000L) {
            targetMillis
        } else {
            val todayJdn = PersianDate.todayJdn(timeZone)
            if (nextJdn <= todayJdn) {
                // Schedule for the next occurrence of reminderHour:reminderMinute today or tomorrow
                val nextAttempt = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.HOUR_OF_DAY, schedule.reminderHour)
                    set(Calendar.MINUTE, schedule.reminderMinute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (nextAttempt.timeInMillis <= nowMillis + 60_000L) {
                    nextAttempt.add(Calendar.DAY_OF_MONTH, 1)
                }
                nextAttempt.timeInMillis
            } else {
                null
            }
        }
    }
}

/**
 * WorkManager worker delivering single deduplicated irrigation reminder notifications.
 */
class IrrigationReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val scheduleId = inputData.getString(KEY_SCHEDULE_ID) ?: return Result.success()
        val store = IrrigationStore(applicationContext)
        val schedule = store.loadSchedules().firstOrNull { it.id == scheduleId }
            ?: return Result.success()

        if (!schedule.reminderEnabled || !schedule.isValid()) return Result.success()
        if (!SmartReminderWorker.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val todayJdn = PersianDate.todayJdn()
        val summary = IrrigationCalculator.summarize(schedule, todayJdn)
        if (summary.status == IrrigationStatus.UPCOMING) {
            // Re-align schedule if date was updated after job was enqueued.
            scheduleFor(applicationContext, schedule, isDemoMode = false)
            return Result.success()
        }

        val title = "یادآور آبیاری: ${schedule.fieldName}"
        val statusText = if (summary.status == IrrigationStatus.OVERDUE) {
            "${PersianDate.faNum(-summary.remainingDays)} روز عقب‌افتاده"
        } else {
            "نوبت آبیاری امروز"
        }
        val body = "${schedule.cropType.labelFa} • $statusText • مدت پیشنهادی ${PersianDate.faNum(schedule.durationMinutes)} دقیقه. پیش از آبیاری رطوبت خاک را بررسی کنید."

        showNotification(
            context = applicationContext,
            notificationId = notificationIdFor(schedule.id),
            title = title,
            body = body
        )
        return Result.success()
    }

    private fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "یادآورهای آبیاری کشاورزی",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "اطلاع‌رسانی نوبت‌های آبیاری برنامه‌ریزی‌شده"
                }
            )
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify(notificationId, notification)
    }

    companion object {
        const val CHANNEL_ID = "irrigation_reminders_v1"
        const val KEY_SCHEDULE_ID = "schedule_id"

        fun notificationIdFor(scheduleId: String): Int =
            41_000 + (scheduleId.hashCode() and 0x7FFF)

        /**
         * Enqueues a unique WorkManager reminder for a single schedule.
         * Strictly returns null and performs zero work when [isDemoMode] is true.
         */
        fun scheduleFor(
            context: Context,
            schedule: IrrigationSchedule,
            isDemoMode: Boolean,
            nowMillis: Long = System.currentTimeMillis()
        ): Long? {
            if (isDemoMode) return null
            val wm = WorkManager.getInstance(context)
            val workName = IrrigationCalculator.uniqueWorkName(schedule.id)
            val triggerAt = IrrigationReminderTimeCalculator.nextReminderTriggerMillis(schedule, nowMillis)
            if (triggerAt == null) {
                wm.cancelUniqueWork(workName)
                return null
            }
            val delayMillis = (triggerAt - nowMillis).coerceAtLeast(15_000L)
            val request = OneTimeWorkRequestBuilder<IrrigationReminderWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_SCHEDULE_ID to schedule.id))
                .build()
            wm.enqueueUniqueWork(workName, ExistingWorkPolicy.REPLACE, request)
            return triggerAt
        }

        fun cancelFor(context: Context, scheduleId: String, isDemoMode: Boolean) {
            if (isDemoMode) return
            WorkManager.getInstance(context)
                .cancelUniqueWork(IrrigationCalculator.uniqueWorkName(scheduleId))
        }

        fun reconcileAll(context: Context) {
            val schedules = IrrigationStore(context).loadSchedules()
            val nowMillis = System.currentTimeMillis()
            schedules.forEach { schedule ->
                if (schedule.reminderEnabled && schedule.isValid()) {
                    scheduleFor(context, schedule, isDemoMode = false, nowMillis = nowMillis)
                } else {
                    cancelFor(context, schedule.id, isDemoMode = false)
                }
            }
        }
    }
}
