package com.calendarweather.app.premium

/**
 * Single source of truth for CalendarWeather 3.0 premium modules.
 * Core free features (calendar, holidays, prayer times, Qibla, Rakat Counter,
 * weather, AQI, city search, existing 2 widgets, personal events, backup,
 * and appearance settings) are intentionally excluded from this enum.
 */
enum class PremiumFeature(
    val id: String,
    val titleFa: String,
    val shortDescFa: String,
    val benefitsFa: List<String>,
    val requiresExternalBackend: Boolean = false
) {
    ADVANCED_DASHBOARD(
        id = "advanced_dashboard",
        titleFa = "داشبورد پیشرفته",
        shortDescFa = "چیدمان شخصی‌سازی‌شده کارت‌ها، چند نمای متفاوت و خلاصه روزانه ترکیبی.",
        benefitsFa = listOf(
            "مرتب‌سازی و نمایش انتخابی کارت‌های داشبورد",
            "چند چیدمان آماده (متراکم، متوازن، تمرکز عبادی)",
            "نمایش یکپارچه هوا، اوقات شرعی و رویدادهای پیش‌رو"
        )
    ),
    ADVANCED_WIDGETS(
        id = "advanced_widgets",
        titleFa = "ویجت‌های پیشرفته",
        shortDescFa = "اندازه‌ها و طرح‌های بیشتر برای تقویم، اوقات شرعی و نمای روزانه ترکیبی.",
        benefitsFa = listOf(
            "ویجت‌های جدید با تمرکز بر اوقات شرعی و تقویم",
            "نمای ترکیبی روزانه همراه با وضعیت آب‌وهوا",
            "دو ویجت فعلی برنامه برای همیشه رایگان باقی می‌مانند"
        )
    ),
    SMART_REMINDERS(
        id = "smart_reminders",
        titleFa = "یادآورهای هوشمند",
        shortDescFa = "زمان‌بندی سفارشی برای رویدادها، نمازها و برنامه‌های تکراری روزانه و هفتگی.",
        benefitsFa = listOf(
            "تعریف یادآور با تکرار روزانه، هفتگی یا یک‌بار",
            "مدیریت دقیق زمان و احترام کامل به مجوز اعلان اندروید",
            "زمان‌بندی محلی پایدار با WorkManager"
        )
    ),
    WORSHIP_REPORTS(
        id = "worship_reports",
        titleFa = "گزارش‌های عبادی",
        shortDescFa = "ثبت محلی و کاملاً خصوصی سوابق نمازهای روزانه با خلاصه هفتگی و ماهانه.",
        benefitsFa = listOf(
            "ثبت واقعی و بدون قضاوت داده‌ها روی دستگاه شما",
            "گزارش عددی روزانه، هفتگی و ماهانه",
            "امکان تنظیم یادآور اختیاری ثبت روزانه"
        )
    ),
    HABITS_PLANNER(
        id = "habits_planner",
        titleFa = "عادت‌ها و برنامه‌ریز روزانه",
        shortDescFa = "مدیریت کارهای روزانه، وظایف تکراری، عادت‌ها و تاریخچه پیشرفت.",
        benefitsFa = listOf(
            "لیست کارهای روزانه و تکراری با اولویت‌بندی",
            "پیگیری عادت‌ها و نمایش درصد پیشرفت هفتگی و ماهانه",
            "همراهی با تقویم شمسی برای برنامه‌ریزی دقیق‌تر"
        )
    ),
    OCCASION_CARDS(
        id = "occasion_cards",
        titleFa = "کارت‌های مناسبت قابل اشتراک",
        shortDescFa = "طراحی و ذخیره تصویر تبریک یا تسلیت فارسی با قالب‌های متنوع مذهبی و ملی.",
        benefitsFa = listOf(
            "قالب‌های فارسی و راست‌به‌چپ برای مناسبت‌های مختلف",
            "ویرایش دلخواه عنوان، متن و نام ارسال‌کننده",
            "اشتراک‌گذاری مستقیم تصویر بدون نیاز به مجوز حافظه"
        )
    ),
    ADVANCED_WEATHER(
        id = "advanced_weather",
        titleFa = "آب‌وهوای پیشرفته",
        shortDescFa = "تحلیل گسترده‌تر پیش‌بینی ۷ روزه، بارش، روند دما و باد بر پایه داده‌های واقعی.",
        benefitsFa = listOf(
            "تفکیک دقیق احتمال و حجم بارش و بیشینه باد",
            "روند دما و شاخص فرابنفش از داده‌های Open-Meteo",
            "مقایسه یکپارچه شهرهای ذخیره‌شده و جزئیات AQI"
        )
    ),
    AGRICULTURE_MODE(
        id = "agriculture_mode",
        titleFa = "حالت کشاورزی",
        shortDescFa = "شاخص‌های تخمینی سرمازدگی، تنش گرمایی، باد و نکات آبیاری بر پایه داده‌های واقعی.",
        benefitsFa = listOf(
            "برآورد خطر سرمازدگی شبانه و تنش گرمایی",
            "مرور بارش و سرعت باد برای برنامه‌ریزی آبیاری",
            "جداسازی شفاف داده‌های واقعی از تخمین‌های راهنما"
        )
    ),
    FAMILY_CALENDAR(
        id = "family_calendar",
        titleFa = "تقویم هوشمند خانواده",
        shortDescFa = "ساختار محلی برای اشتراک رویدادها و تقسیم کارهای خانوادگی با حفظ حریم خصوصی.",
        benefitsFa = listOf(
            "مدیریت نقش‌ها و رویدادهای مشترک روی دستگاه",
            "یادداشت و یادآور هماهنگ برای اعضای خانواده",
            "همگام‌سازی ابری پس از اتصال سرور و احراز هویت فعال می‌شود"
        ),
        requiresExternalBackend = true
    ),
    SMART_ASSISTANT(
        id = "smart_assistant",
        titleFa = "دستیار هوشمند فارسی",
        shortDescFa = "واسط ماژولار برای پرسش‌وپاسخ تقویم، برنامه‌ریزی و توضیح وضعیت آب‌وهوا.",
        benefitsFa = listOf(
            "آماده اتصال امن به ارائه‌دهنده هوش مصنوعی در آینده",
            "پشتیبانی از دستورات برنامه‌ریزی، مناسبت‌ها و هوا",
            "بدون ذخیره کلید API و بدون پاسخ ساختگی"
        ),
        requiresExternalBackend = true
    );

    companion object {
        fun fromId(id: String): PremiumFeature? = entries.firstOrNull { it.id == id }
    }
}

sealed interface BillingConnectionState {
    data object Disconnected : BillingConnectionState
    data object Connecting : BillingConnectionState
    data object Connected : BillingConnectionState
    data class Unavailable(val reasonFa: String) : BillingConnectionState
}

sealed interface PurchaseResult {
    data class Success(val verifiedEntitlementIds: Set<String>) : PurchaseResult
    data object Cancelled : PurchaseResult
    data class Unavailable(val reasonFa: String) : PurchaseResult
    data class Failed(val reasonFa: String) : PurchaseResult
}

sealed interface RestoreResult {
    data class Restored(val activeEntitlementIds: Set<String>) : RestoreResult
    data class Unavailable(val reasonFa: String) : RestoreResult
    data class Failed(val reasonFa: String) : RestoreResult
}

data class PremiumEntitlementState(
    val billingState: BillingConnectionState = BillingConnectionState.Unavailable(
        "سرویس پرداخت (کافه‌بازار / مایکت) هنوز به این نسخه متصل نشده است."
    ),
    val providerNameFa: String = "اتصال پرداخت پیکربندی نشده",
    val activeEntitlementIds: Set<String> = emptySet(),
    val lastCheckedAtMillis: Long? = null,
    val statusMessageFa: String = "همه امکانات رایگان بدون محدودیت فعال هستند."
) {
    val hasVerifiedSubscription: Boolean
        get() = activeEntitlementIds.isNotEmpty()
}
