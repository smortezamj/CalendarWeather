package com.calendarweather.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.data.WeatherStore

/**
 * ویجت صفحه اصلی: تاریخ امروز (شمسی) + آخرین وضعیت هوای شهر انتخابی
 * داده هوا از آخرین بروزرسانی برنامه خوانده می‌شود؛ تاریخ همیشه از ساعت گوشی تازه است.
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

        /** بروزرسانی همه ویجت‌ها — بعد از هر دریافت موفق هوا صدا زده می‌شود */
        fun pushAll(context: Context) {
            val awm = AppWidgetManager.getInstance(context)
            val ids = awm.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
            if (ids.isNotEmpty()) render(context, awm, ids)
        }
    }
}
