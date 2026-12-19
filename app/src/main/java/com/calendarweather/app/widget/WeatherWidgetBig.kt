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
 * ویجت بزرگ صفحه اصلی (۴×۲): تاریخ امروز + وضعیت هوا + پیش‌بینی ۴ روز آینده
 */
class WeatherWidgetBig : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        render(context, appWidgetManager, appWidgetIds)
    }

    companion object {

        private val dayIds = listOf(R.id.tv_d0, R.id.tv_d1, R.id.tv_d2, R.id.tv_d3)
        private val rangeIds = listOf(R.id.tv_r0, R.id.tv_r1, R.id.tv_r2, R.id.tv_r3)

        fun render(context: Context, awm: AppWidgetManager, ids: IntArray) {
            val summary = WeatherStore(context).load()
            val jdn = PersianDate.todayJdn()
            val views = RemoteViews(context.packageName, R.layout.widget_weather_big)

            views.setTextViewText(
                R.id.tv_b_date,
                "${PersianDate.weekdayName(jdn)} ${PersianDate.faJalali(PersianDate.jdnToJalali(jdn))}"
            )

            if (summary == null) {
                views.setTextViewText(R.id.tv_b_city, "برای نمایش هوا، برنامه را باز کنید")
                views.setTextViewText(R.id.tv_b_temp, "")
                views.setTextViewText(R.id.tv_b_desc, "")
                for (i in 0..3) {
                    views.setTextViewText(dayIds[i], "")
                    views.setTextViewText(rangeIds[i], "")
                }
            } else {
                views.setTextViewText(R.id.tv_b_city, summary.city)
                views.setTextViewText(R.id.tv_b_temp, PersianDate.faTemp(summary.temp))
                views.setTextViewText(R.id.tv_b_desc, summary.desc)

                // پیش‌بینی ۴ روز بعد از امروز
                val upcoming = summary.daily?.drop(1)?.take(4) ?: emptyList()
                for (i in 0..3) {
                    val day = upcoming.getOrNull(i)
                    val dateStr = day?.date
                    if (dateStr != null) {
                        val p = dateStr.split("-")
                        val d = PersianDate.gregorianToJdn(
                            p.getOrNull(0)?.toIntOrNull() ?: 0,
                            p.getOrNull(1)?.toIntOrNull() ?: 0,
                            p.getOrNull(2)?.toIntOrNull() ?: 0
                        )
                        val jal = PersianDate.jdnToJalali(d)
                        views.setTextViewText(
                            dayIds[i],
                            "${PersianDate.weekdayName(d)} ${PersianDate.faNum(jal.d)} ${PersianDate.jalaliMonths[jal.m - 1]}"
                        )
                        views.setTextViewText(
                            rangeIds[i],
                            "${PersianDate.faTemp(day?.max)} / ${PersianDate.faTemp(day?.min)}"
                        )
                    } else {
                        views.setTextViewText(dayIds[i], "")
                        views.setTextViewText(rangeIds[i], "")
                    }
                }
            }
            awm.updateAppWidget(ids, views)
        }

        /** بروزرسانی همه ویجت‌های بزرگ — بعد از هر دریافت موفق هوا */
        fun pushAll(context: Context) {
            val awm = AppWidgetManager.getInstance(context)
            val ids = awm.getAppWidgetIds(ComponentName(context, WeatherWidgetBig::class.java))
            if (ids.isNotEmpty()) render(context, awm, ids)
        }
    }
}
