package com.calendarweather.app.calendar

/**
 * فهرست مناسبت‌های رسمی ایران (تعطیلات ثابت شمسی + مناسبت‌های قمری مذهبی)
 *
 * نکته: مناسبت‌های قمری بر اساس تقویم قمری محاسباتی (تبولی) تعیین می‌شوند و
 * ممکن است با تقویم رسمی ایران یک روز اختلاف داشته باشند.
 */
object EventsRepo {

    data class DayEvent(val title: String, val isHoliday: Boolean)

    /** مناسبت‌های ثابت شمسی — کلید: «ماه/روز» */
    private val solarEvents: Map<String, List<DayEvent>> = mapOf(
        "1/1" to listOf(DayEvent("جشن نوروز؛ آغاز سال نو", true)),
        "1/2" to listOf(DayEvent("عید نوروز", true)),
        "1/3" to listOf(DayEvent("عید نوروز", true)),
        "1/4" to listOf(DayEvent("عید نوروز", true)),
        "1/12" to listOf(DayEvent("روز جمهوری اسلامی", true)),
        "1/13" to listOf(DayEvent("سیزده‌بدر؛ روز طبیعت", true)),
        "3/14" to listOf(DayEvent("رحلت امام خمینی", true)),
        "3/15" to listOf(DayEvent("قیام ۱۵ خرداد", true)),
        "8/13" to listOf(DayEvent("۱۳ آبان؛ روز دانش‌آموز", false)),
        "9/30" to listOf(DayEvent("شب یلدا", false)),
        "11/22" to listOf(DayEvent("پیروزی انقلاب اسلامی", true)),
        "12/29" to listOf(DayEvent("ملی شدن صنعت نفت", true))
    )

    /** مناسبت‌های قمری مذهبی — کلید: «ماه/روز» */
    private val lunarEvents: Map<String, List<DayEvent>> = mapOf(
        "1/9" to listOf(DayEvent("تاسوعای حسینی", true)),
        "1/10" to listOf(DayEvent("عاشورای حسینی", true)),
        "2/20" to listOf(DayEvent("اربعین حسینی", true)),
        "2/28" to listOf(DayEvent("رحلت پیامبر اکرم (ص) و شهادت امام حسن (ع)", true)),
        "3/17" to listOf(DayEvent("میلاد پیامبر اکرم (ص) و امام صادق (ع)", true)),
        "6/3" to listOf(DayEvent("شهادت حضرت فاطمه زهرا (س)", true)),
        "6/20" to listOf(DayEvent("میلاد حضرت فاطمه (س) و روز زن", true)),
        "7/13" to listOf(DayEvent("میلاد امام علی (ع) و روز پدر", true)),
        "7/27" to listOf(DayEvent("عید سعید مبعث", true)),
        "8/15" to listOf(DayEvent("میلاد امام مهدی (ع)؛ نیمه شعبان", true)),
        "9/1" to listOf(DayEvent("آغاز ماه رمضان", false)),
        "9/19" to listOf(DayEvent("شب قدر", false)),
        "9/21" to listOf(DayEvent("شهادت امام علی (ع) و شب قدر", true)),
        "9/23" to listOf(DayEvent("شب قدر", false)),
        "10/1" to listOf(DayEvent("عید سعید فطر", true)),
        "10/2" to listOf(DayEvent("تعطیل عید سعید فطر", true)),
        "12/10" to listOf(DayEvent("عید سعید قربان", true)),
        "12/18" to listOf(DayEvent("عید سعید غدیر خم", true))
    )

    /** مناسبت‌های یک روز مشخص */
    fun eventsFor(jalali: Ymd, hijri: Ymd): List<DayEvent> {
        val list = mutableListOf<DayEvent>()
        list += solarEvents["${jalali.m}/${jalali.d}"].orEmpty()
        list += lunarEvents["${hijri.m}/${hijri.d}"].orEmpty()
        // «آخر صفر»: شهادت امام رضا (ع) — روز پایانی ماه صفر
        if (hijri.m == 2 && hijri.d == PersianDate.hijriMonthLength(hijri.y, 2)) {
            list += DayEvent("شهادت امام رضا (ع)", true)
        }
        return list
    }

    /** آیا این روز تعطیل رسمی است؟ */
    fun isHoliday(jalali: Ymd, hijri: Ymd): Boolean =
        eventsFor(jalali, hijri).any { it.isHoliday }
}
