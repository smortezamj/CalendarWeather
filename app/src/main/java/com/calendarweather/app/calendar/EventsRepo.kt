package com.calendarweather.app.calendar

/**
 * فهرست جامع آفلاین مناسبت‌های رسمی ایران، اسلامی و شیعی
 *
 * منابع اصلی:
 * ۱. تقویم رسمی کشور (مؤسسه ژئوفیزیک دانشگاه تهران و شورای فرهنگ عمومی)
 * ۲. منابع معتبر تاریخی و شیعی برای مناسبت‌های مشهور با اختلاف روایت
 *
 * نکته: ماه‌های قمری سال‌های ۱۴۴۷ و ۱۴۴۸ (۱۴۰۴ و ۱۴۰۵ شمسی) در PersianDate بر اساس
 * تقویم رسمی ایران کالیبره شده‌اند. برای سال‌های دیگر محاسبه تبولی به‌کار می‌رود.
 */
object EventsRepo {

    enum class EventType(val labelFa: String) {
        HOLIDAY_CELEBRATION("عید و جشن"),
        BIRTH("ولادت"),
        MARTYRDOM_DEATH("شهادت / وفات"),
        RELIGIOUS_DAY("مناسبت مذهبی"),
        NATIONAL("مناسبت ملی")
    }

    enum class EventConfidence(val labelFa: String) {
        OFFICIAL("تقویم رسمی ایران"),
        HISTORICAL_VARIANT("روایت مشهور")
    }

    data class DayEvent(
        val title: String,
        val isHoliday: Boolean,
        val type: EventType = EventType.RELIGIOUS_DAY,
        val confidence: EventConfidence = EventConfidence.OFFICIAL
    )

    /** مناسبت‌های ثابت شمسی — کلید: «ماه/روز» */
    private val solarEvents: Map<String, List<DayEvent>> = mapOf(
        "1/1" to listOf(DayEvent("جشن نوروز؛ آغاز سال نو", true, EventType.HOLIDAY_CELEBRATION)),
        "1/2" to listOf(DayEvent("عید نوروز", true, EventType.HOLIDAY_CELEBRATION)),
        "1/3" to listOf(DayEvent("عید نوروز", true, EventType.HOLIDAY_CELEBRATION)),
        "1/4" to listOf(DayEvent("عید نوروز", true, EventType.HOLIDAY_CELEBRATION)),
        "1/12" to listOf(DayEvent("روز جمهوری اسلامی ایران", true, EventType.NATIONAL)),
        "1/13" to listOf(DayEvent("سیزده‌بدر؛ روز طبیعت", true, EventType.NATIONAL)),
        "1/20" to listOf(DayEvent("روز ملی فناوری هسته‌ای و روز هنر انقلاب اسلامی", false, EventType.NATIONAL)),
        "1/29" to listOf(DayEvent("روز ارتش جمهوری اسلامی ایران", false, EventType.NATIONAL)),
        "2/1" to listOf(DayEvent("روز بزرگداشت سعدی", false, EventType.NATIONAL)),
        "2/10" to listOf(DayEvent("روز ملی خلیج فارس", false, EventType.NATIONAL)),
        "2/12" to listOf(DayEvent("روز معلم", false, EventType.NATIONAL)),
        "2/25" to listOf(DayEvent("روز بزرگداشت فردوسی", false, EventType.NATIONAL)),
        "3/3" to listOf(DayEvent("فتح خرمشهر؛ روز مقاومت، ایثار و پیروزی", false, EventType.NATIONAL)),
        "3/14" to listOf(DayEvent("رحلت حضرت امام خمینی (ره)", true, EventType.MARTYRDOM_DEATH)),
        "3/15" to listOf(DayEvent("قیام ۱۵ خرداد", true, EventType.NATIONAL)),
        "6/1" to listOf(DayEvent("روز بزرگداشت ابوعلی سینا و روز پزشک", false, EventType.NATIONAL)),
        "6/27" to listOf(DayEvent("روز شعر و ادب پارسی و بزرگداشت استاد شهریار", false, EventType.NATIONAL)),
        "8/13" to listOf(DayEvent("۱۳ آبان؛ روز دانش‌آموز و مبارزه با استکبار", false, EventType.NATIONAL)),
        "9/16" to listOf(DayEvent("روز دانشجو", false, EventType.NATIONAL)),
        "9/30" to listOf(DayEvent("شب یلدا", false, EventType.HOLIDAY_CELEBRATION)),
        "10/20" to listOf(DayEvent("سالروز شهادت امیرکبیر", false, EventType.NATIONAL)),
        "11/12" to listOf(DayEvent("بازگشت امام خمینی (ره) و آغاز دهه فجر", false, EventType.NATIONAL)),
        "11/22" to listOf(DayEvent("پیروزی انقلاب اسلامی ایران", true, EventType.NATIONAL)),
        "12/29" to listOf(DayEvent("روز ملی شدن صنعت نفت ایران", true, EventType.NATIONAL))
    )

    /** مناسبت‌های قمری اسلامی و شیعی — کلید: «ماه/روز» */
    private val lunarEvents: Map<String, List<DayEvent>> = mapOf(
        // محرم
        "1/1" to listOf(DayEvent("آغاز سال هجری قمری و ماه محرم", false, EventType.RELIGIOUS_DAY)),
        "1/2" to listOf(DayEvent("ورود کاروان امام حسین (ع) به کربلا", false, EventType.RELIGIOUS_DAY)),
        "1/9" to listOf(DayEvent("تاسوعای حسینی", true, EventType.MARTYRDOM_DEATH)),
        "1/10" to listOf(DayEvent("عاشورای حسینی؛ شهادت امام حسین (ع) و یارانش", true, EventType.MARTYRDOM_DEATH)),
        "1/12" to listOf(
            DayEvent(
                "شهادت امام سجاد (ع)",
                false,
                EventType.MARTYRDOM_DEATH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),
        "1/25" to listOf(DayEvent("شهادت امام سجاد (ع)", false, EventType.MARTYRDOM_DEATH)),

        // صفر
        "2/1" to listOf(DayEvent("آغاز ماه صفر و ورود اسرای کربلا به شام", false, EventType.RELIGIOUS_DAY)),
        "2/5" to listOf(
            DayEvent(
                "شهادت حضرت رقیه (س)",
                false,
                EventType.MARTYRDOM_DEATH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),
        "2/7" to listOf(
            DayEvent(
                "شهادت امام حسن مجتبی (ع)",
                false,
                EventType.MARTYRDOM_DEATH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),
        "2/20" to listOf(DayEvent("اربعین حسینی", true, EventType.MARTYRDOM_DEATH)),
        "2/28" to listOf(DayEvent("رحلت پیامبر اکرم (ص) و شهادت امام حسن مجتبی (ع)", true, EventType.MARTYRDOM_DEATH)),

        // ربیع‌الاول
        "3/1" to listOf(DayEvent("هجرت پیامبر اکرم (ص) از مکه به مدینه و لیلةالمبیت", false, EventType.RELIGIOUS_DAY)),
        "3/8" to listOf(DayEvent("شهادت امام حسن عسکری (ع)", true, EventType.MARTYRDOM_DEATH)),
        "3/9" to listOf(DayEvent("آغاز امامت حضرت ولی‌عصر (عج)", false, EventType.HOLIDAY_CELEBRATION)),
        "3/12" to listOf(
            DayEvent(
                "ولادت پیامبر اکرم (ص) به روایت اهل سنت و آغاز هفته وحدت",
                false,
                EventType.BIRTH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),
        "3/17" to listOf(DayEvent("ولادت پیامبر اکرم (ص) و امام جعفر صادق (ع)", true, EventType.BIRTH)),

        // ربیع‌الثانی
        "4/8" to listOf(DayEvent("ولادت امام حسن عسکری (ع)", false, EventType.BIRTH)),
        "4/10" to listOf(DayEvent("وفات حضرت فاطمه معصومه (س)", false, EventType.MARTYRDOM_DEATH)),

        // جمادی‌الاول
        "5/5" to listOf(DayEvent("ولادت حضرت زینب کبری (س) و روز پرستار", false, EventType.BIRTH)),
        "5/13" to listOf(
            DayEvent(
                "شهادت حضرت فاطمه زهرا (س) — فاطمیه اول",
                false,
                EventType.MARTYRDOM_DEATH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),

        // جمادی‌الثانی
        "6/3" to listOf(DayEvent("شهادت حضرت فاطمه زهرا (س) — فاطمیه دوم", true, EventType.MARTYRDOM_DEATH)),
        "6/13" to listOf(DayEvent("وفات حضرت ام‌البنین (س) و روز تکریم مادران و همسران شهدا", false, EventType.MARTYRDOM_DEATH)),
        "6/20" to listOf(DayEvent("ولادت حضرت فاطمه زهرا (س)، روز زن و روز مادر", true, EventType.BIRTH)),

        // رجب
        "7/1" to listOf(DayEvent("آغاز ماه رجب و ولادت امام محمد باقر (ع)", false, EventType.BIRTH)),
        "7/3" to listOf(DayEvent("شهادت امام علی‌النقی الهادی (ع)", false, EventType.MARTYRDOM_DEATH)),
        "7/10" to listOf(DayEvent("ولادت امام محمد تقی جوادالائمه (ع)", false, EventType.BIRTH)),
        "7/13" to listOf(DayEvent("ولادت امام علی (ع) و روز پدر؛ آغاز ایام البیض و اعتکاف", true, EventType.BIRTH)),
        "7/15" to listOf(DayEvent("وفات حضرت زینب کبری (سلام‌الله‌علیها)", false, EventType.MARTYRDOM_DEATH)),
        "7/25" to listOf(DayEvent("شهادت امام موسی کاظم (ع)", false, EventType.MARTYRDOM_DEATH)),
        "7/27" to listOf(DayEvent("عید سعید مبعث حضرت رسول اکرم (ص)", true, EventType.HOLIDAY_CELEBRATION)),

        // شعبان
        "8/3" to listOf(DayEvent("ولادت امام حسین (ع) و روز پاسدار", false, EventType.BIRTH)),
        "8/4" to listOf(DayEvent("ولادت حضرت ابوالفضل العباس (ع) و روز جانباز", false, EventType.BIRTH)),
        "8/5" to listOf(DayEvent("ولادت امام زین‌العابدین (ع)", false, EventType.BIRTH)),
        "8/11" to listOf(DayEvent("ولادت حضرت علی‌اکبر (ع) و روز جوان", false, EventType.BIRTH)),
        "8/15" to listOf(DayEvent("عید بزرگ نیمه شعبان؛ ولادت امام مهدی (عج)", true, EventType.BIRTH)),

        // رمضان
        "9/1" to listOf(DayEvent("آغاز ماه مبارک رمضان", false, EventType.RELIGIOUS_DAY)),
        "9/10" to listOf(DayEvent("وفات حضرت خدیجه کبری (س)", false, EventType.MARTYRDOM_DEATH)),
        "9/15" to listOf(DayEvent("ولادت امام حسن مجتبی (ع)", false, EventType.BIRTH)),
        "9/19" to listOf(DayEvent("ضربت خوردن امام علی (ع) و شب قدر", false, EventType.MARTYRDOM_DEATH)),
        "9/21" to listOf(DayEvent("شهادت امام علی (ع) و شب قدر", true, EventType.MARTYRDOM_DEATH)),
        "9/23" to listOf(DayEvent("شب قدر", false, EventType.RELIGIOUS_DAY)),

        // شوال
        "10/1" to listOf(DayEvent("عید سعید فطر", true, EventType.HOLIDAY_CELEBRATION)),
        "10/2" to listOf(DayEvent("تعطیل عید سعید فطر", true, EventType.HOLIDAY_CELEBRATION)),
        "10/8" to listOf(DayEvent("سالروز تخریب حرم ائمه بقیع (ع)", false, EventType.MARTYRDOM_DEATH)),
        "10/15" to listOf(
            DayEvent(
                "شهادت حضرت حمزه سیدالشهدا (ع)",
                false,
                EventType.MARTYRDOM_DEATH,
                EventConfidence.HISTORICAL_VARIANT
            )
        ),
        "10/25" to listOf(DayEvent("شهادت امام جعفر صادق (ع)", true, EventType.MARTYRDOM_DEATH)),

        // ذی‌القعده
        "11/1" to listOf(DayEvent("ولادت حضرت فاطمه معصومه (س) و روز دختر؛ آغاز دهه کرامت", false, EventType.BIRTH)),
        "11/11" to listOf(DayEvent("ولادت امام رضا (ع)", false, EventType.BIRTH)),
        "11/23" to listOf(DayEvent("روز زیارتی مخصوص امام رضا (ع)", false, EventType.RELIGIOUS_DAY)),
        "11/25" to listOf(DayEvent("روز دحوالارض", false, EventType.RELIGIOUS_DAY)),

        // ذی‌الحجه
        "12/1" to listOf(DayEvent("سالروز ازدواج امام علی (ع) و حضرت فاطمه زهرا (س)", false, EventType.HOLIDAY_CELEBRATION)),
        "12/7" to listOf(DayEvent("شهادت امام محمد باقر (ع)", false, EventType.MARTYRDOM_DEATH)),
        "12/8" to listOf(DayEvent("روز ترویه؛ حرکت امام حسین (ع) به سوی کربلا", false, EventType.RELIGIOUS_DAY)),
        "12/9" to listOf(DayEvent("روز عرفه و شهادت حضرت مسلم بن عقیل (ع)", false, EventType.RELIGIOUS_DAY)),
        "12/10" to listOf(DayEvent("عید سعید قربان", true, EventType.HOLIDAY_CELEBRATION)),
        "12/15" to listOf(DayEvent("ولادت امام علی‌النقی الهادی (ع)", false, EventType.BIRTH)),
        "12/18" to listOf(DayEvent("عید سعید غدیر خم", true, EventType.HOLIDAY_CELEBRATION)),
        "12/20" to listOf(DayEvent("ولادت امام موسی کاظم (ع)", false, EventType.BIRTH)),
        "12/24" to listOf(DayEvent("روز مباهله پیامبر اکرم (ص)", false, EventType.RELIGIOUS_DAY)),
        "12/25" to listOf(DayEvent("روز نزول سوره هل‌اتی (انسان) در شأن اهل‌بیت (ع)", false, EventType.RELIGIOUS_DAY))
    )

    /** مناسبت‌های یک روز مشخص (پشتیبانی کامل از چند مناسبت در یک روز) */
    fun eventsFor(jalali: Ymd, hijri: Ymd): List<DayEvent> {
        val list = mutableListOf<DayEvent>()
        list += solarEvents["${jalali.m}/${jalali.d}"].orEmpty()
        list += lunarEvents["${hijri.m}/${hijri.d}"].orEmpty()
        // «آخر صفر»: شهادت امام رضا (ع) — روز پایانی ماه صفر (۲۹ یا ۳۰ بسته به طول ماه)
        if (hijri.m == 2 && hijri.d == PersianDate.hijriMonthLength(hijri.y, 2)) {
            list += DayEvent("شهادت امام رضا (ع)", true, EventType.MARTYRDOM_DEATH)
        }
        // «آخر ذی‌القعده»: شهادت امام محمد تقی جوادالائمه (ع)
        if (hijri.m == 11 && hijri.d == PersianDate.hijriMonthLength(hijri.y, 11)) {
            list += DayEvent("شهادت امام محمد تقی جوادالائمه (ع)", false, EventType.MARTYRDOM_DEATH)
        }
        return list
    }

    /** آیا این روز تعطیل رسمی است؟ */
    fun isHoliday(jalali: Ymd, hijri: Ymd): Boolean =
        eventsFor(jalali, hijri).any { it.isHoliday }

    /** تعداد کل مناسبت‌های ثبت‌شده آفلاین (شمسی + قمری + پایان ماه‌های قمری) */
    fun totalEventCount(): Int =
        solarEvents.values.sumOf { it.size } + lunarEvents.values.sumOf { it.size } + 2
}
