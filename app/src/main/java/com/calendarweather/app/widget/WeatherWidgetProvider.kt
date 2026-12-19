package com.calendarweather.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.calendarweather.app.MainActivity
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.WeatherStore

/**
 * Small home-screen widget displaying today's Persian date and latest weather summary.
 */
class WeatherWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        render(context, appWidgetManager, appWidgetIds)
    }

    companion object {

        fun render(context: Context, awm: AppWidgetManager, ids: IntArray) {
            val summary = WeatherStore(context).load()
            val jdn = PersianDate.todayJdn()
            val dateText =
                "${PersianDate.weekdayName(jdn)} ${PersianDate.faJalali(PersianDate.jdnToJalali(jdn))}"

            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            views.setTextViewText(R.id.tv_date, dateText)

            if (summary != null) {
                views.setTextViewText(R.id.tv_city, summary.city)
                views.setTextViewText(R.id.tv_temp, PersianDate.faTemp(summary.temp))
                views.setTextViewText(
                    R.id.tv_desc,
                    "${summary.desc} — بیشینه ${PersianDate.faTemp(summary.max)} / کمینه ${PersianDate.faTemp(summary.min)}"
                )
            } else {
                views.setTextViewText(R.id.tv_city, "")
                views.setTextViewText(R.id.tv_temp, "برای نمایش هوا، برنامه را باز کنید")
                views.setTextViewText(R.id.tv_desc, "")
            }
            awm.updateAppWidget(ids, views)
        }

        fun pushAll(context: Context) {
            val awm = AppWidgetManager.getInstance(context)
            val ids = awm.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(context, awm, ids)
        }
    }
}
