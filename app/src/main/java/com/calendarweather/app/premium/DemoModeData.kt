package com.calendarweather.app.premium

import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.lifestyle.DashboardConfig
import com.calendarweather.app.lifestyle.DashboardConfigManager
import com.calendarweather.app.lifestyle.DashboardLayoutMode
import com.calendarweather.app.lifestyle.DailyPrayerSlot
import com.calendarweather.app.lifestyle.FamilyEventDraft
import com.calendarweather.app.lifestyle.HabitItem
import com.calendarweather.app.lifestyle.PlannerTask
import com.calendarweather.app.lifestyle.ReminderRepeat
import com.calendarweather.app.lifestyle.SmartReminder
import com.calendarweather.app.lifestyle.WorshipDayRecord
import com.calendarweather.app.weather.AirCurrent
import com.calendarweather.app.weather.DailyBlock
import java.util.Calendar

/**
 * Resolution mode for a Premium module screen.
 * DEMO_PREVIEW never grants real subscription entitlements and strictly isolates
 * all changes from persisted user data and system services.
 */
enum class ModuleAccessMode {
    UNLOCKED,
    DEMO_PREVIEW
}

/**
 * Pure access & isolation policy queried by every Premium module screen.
 */
object PremiumDemoAccessPolicy {

    fun resolveAccess(
        feature: PremiumFeature,
        entitlement: PremiumEntitlementState,
        premiumManager: PremiumManager = PremiumManager()
    ): ModuleAccessMode =
        if (premiumManager.isFeatureUnlocked(feature, entitlement)) {
            ModuleAccessMode.UNLOCKED
        } else {
            ModuleAccessMode.DEMO_PREVIEW
        }

    fun shouldPersistUserData(mode: ModuleAccessMode): Boolean =
        mode == ModuleAccessMode.UNLOCKED

    fun shouldScheduleNotifications(mode: ModuleAccessMode): Boolean =
        mode == ModuleAccessMode.UNLOCKED

    fun shouldAllowShareExport(mode: ModuleAccessMode): Boolean =
        mode == ModuleAccessMode.UNLOCKED

    fun shouldSyncCloud(): Boolean = false

    fun demoBannerNoteFa(feature: PremiumFeature): String = when (feature) {
        PremiumFeature.SMART_REMINDERS ->
            "در حالت آزمایشی می‌توانید یادآورهای نمونه بسازید، ویرایش و حذف کنید؛ اعلان واقعی زمان‌بندی نمی‌شود و اطلاعات واقعی شما تغییر نمی‌کند."
        PremiumFeature.WORSHIP_REPORTS ->
            "گزارش‌ها و نمودارها با داده‌های نمونه نمایش داده می‌شوند. تغییرات شما موقت هستند و در سوابق واقعی ذخیره نمی‌شوند."
        PremiumFeature.HABITS_PLANNER ->
            "کارها و عادت‌های نمایش‌داده‌شده داده نمونه هستند. می‌توانید آن‌ها را ویرایش و بررسی کنید بدون آنکه اطلاعات واقعی شما تغییر کند."
        PremiumFeature.OCCASION_CARDS ->
            "امکان انتخاب مناسبت نمونه، ویرایش متن و تغییر قالب فعال است. اشتراک‌گذاری تصویر نهایی پس از فعال‌سازی نسخه ویژه در دسترس خواهد بود."
        PremiumFeature.ADVANCED_WEATHER ->
            "در صورت نبود داده زنده از Open-Meteo، پیش‌بینی و کیفیت هوا با داده نمونه نمایش داده می‌شود."
        PremiumFeature.AGRICULTURE_MODE ->
            "داشبورد کشاورزی و برنامه‌ریزی آبیاری بر پایه داده زنده (یا داده نمونه در صورت عدم دسترسی) نمایش داده می‌شوند."
        PremiumFeature.FAMILY_CALENDAR ->
            "اعضا و رویدادها داده نمونه محلی هستند. همگام‌سازی ابری به سرور امن و احراز هویت نیاز دارد و در این نسخه غیرفعال است."
        PremiumFeature.SMART_ASSISTANT ->
            "سرویس هوش مصنوعی متصل نیست. تنها گفت‌وگوهای نمونه برای بررسی ظاهر و تجربه کاربری نمایش داده می‌شوند."
        PremiumFeature.ADVANCED_DASHBOARD ->
            "می‌توانید چیدمان، ترتیب و نمایش کارت‌ها را به‌صورت موقت آزمایش کنید؛ تنظیمات واقعی شما تغییر نمی‌کند."
        PremiumFeature.ADVANCED_WIDGETS ->
            "می‌توانید طرح‌ها، اندازه‌ها و تم‌های ویجت‌های پیشرفته را بررسی کنید. دو ویجت فعلی برنامه همچنان کاملاً رایگان هستند."
    }
}

data class DemoOccasionPreset(
    val id: String,
    val labelFa: String,
    val titleFa: String,
    val messageFa: String,
    val senderFa: String,
    val templateIndex: Int
)

data class DemoFamilyMember(
    val id: String,
    val nameFa: String,
    val roleFa: String
)

data class DemoAssistantMessage(
    val id: String,
    val fromUser: Boolean,
    val textFa: String
)

data class DemoWidgetSpec(
    val id: String,
    val titleFa: String,
    val descFa: String,
    val sizeLabelFa: String
)

enum class DemoWidgetTheme(val labelFa: String) {
    LIGHT("روشن"),
    DARK("تیره"),
    EMERALD("زمردی")
}

enum class DemoWidgetSize(val labelFa: String) {
    MEDIUM("متوسط (۴×۲)"),
    LARGE("بزرگ (۴×۳)")
}

enum class DemoCropType(val labelFa: String, val waterNeedNoteFa: String) {
    GRAINS("غلات و گندم", "نیاز آبی متوسط؛ آبیاری عمیق با فاصله بیشتر توصیه می‌شود."),
    ORCHARD("باغ میوه", "آبیاری قطره‌ای در ساعات خنک صبح یا عصر برای کاهش تبخیر مناسب است."),
    VEGETABLES("صیفی‌جات", "به رطوبت یکنواخت سطحی خاک حساس‌تر است؛ پایش روزانه رطوبت پیشنهاد می‌شود.")
}

enum class DemoSoilType(val labelFa: String, val retentionNoteFa: String) {
    SANDY("خاک شنی", "نفوذ سریع آب و نگهداری پایین رطوبت؛ نوبت‌های کوتاه‌تر و منظم‌تر مناسب است."),
    LOAM("خاک لومی", "تعادل خوب بین زهکشی و نگهداری آب؛ آبیاری با برنامه استاندارد توصیه می‌شود."),
    CLAY("خاک رسی", "نگهداری بالای رطوبت و نفوذ کند؛ از آبیاری بیش‌ازحد و آب‌ایستادگی جلوگیری شود.")
}

/**
 * Pure JVM sample data repository isolated exclusively for Preview / Demo Mode.
 * Zero reads or writes to SharedPreferences, WorkManager, or network services.
 */
object DemoModeData {

    fun sampleReminders(todayJdn: Int): List<SmartReminder> = listOf(
        SmartReminder(
            id = "demo_rem_1",
            title = "مطالعه صبحگاهی (نمونه)",
            hour = 7,
            minute = 30,
            repeat = ReminderRepeat.DAILY,
            enabled = true
        ),
        SmartReminder(
            id = "demo_rem_2",
            title = "جلسه خانوادگی هفتگی (نمونه)",
            hour = 20,
            minute = 0,
            repeat = ReminderRepeat.WEEKLY,
            enabled = true,
            selectedWeekdays = setOf(Calendar.THURSDAY, Calendar.FRIDAY)
        ),
        SmartReminder(
            id = "demo_rem_3",
            title = "یادآور پرداخت قبض (نمونه)",
            hour = 10,
            minute = 15,
            repeat = ReminderRepeat.ONCE,
            enabled = true,
            scheduledDateJdn = todayJdn + 2
        )
    )

    fun sampleWorshipRecords(todayJdn: Int): List<WorshipDayRecord> {
        val slots = DailyPrayerSlot.entries.map { it.name }
        val pattern = listOf(
            5, 4, 5, 3, 5, 5, 4,
            5, 5, 4, 3, 5, 4, 5,
            4, 5, 5, 2, 4, 5, 5,
            3, 4, 5, 5, 4, 5, 4,
            5, 4
        )
        return (29 downTo 0).mapIndexed { index, offset ->
            val count = pattern[index % pattern.size]
            WorshipDayRecord(
                jdn = todayJdn - offset,
                completedSlots = slots.take(count).toSet()
            )
        }
    }

    fun sampleHabits(todayJdn: Int): List<HabitItem> = listOf(
        HabitItem(
            id = "demo_habit_1",
            title = "مطالعه روزانه ۲۰ دقیقه (نمونه)",
            completedJdns = setOf(todayJdn, todayJdn - 1, todayJdn - 2, todayJdn - 4, todayJdn - 5)
        ),
        HabitItem(
            id = "demo_habit_2",
            title = "پیاده‌روی سبک (نمونه)",
            completedJdns = setOf(todayJdn - 1, todayJdn - 3, todayJdn - 4, todayJdn - 6)
        ),
        HabitItem(
            id = "demo_habit_3",
            title = "نوشیدن آب کافی (نمونه)",
            completedJdns = setOf(todayJdn, todayJdn - 1, todayJdn - 2, todayJdn - 3, todayJdn - 4, todayJdn - 5)
        ),
        HabitItem(
            id = "demo_habit_4",
            title = "برنامه‌ریزی فردا پیش از خواب (نمونه)",
            completedJdns = setOf(todayJdn - 2, todayJdn - 5)
        )
    )

    fun sampleTasks(todayJdn: Int): List<PlannerTask> = listOf(
        PlannerTask("demo_task_1", "مرور برنامه هفتگی (نمونه)", todayJdn, done = true),
        PlannerTask("demo_task_2", "خرید میوه و ملزومات منزل (نمونه)", todayJdn, done = false),
        PlannerTask("demo_task_3", "تماس با خانواده (نمونه)", todayJdn, done = true),
        PlannerTask("demo_task_4", "تنظیم یادداشت‌های کاری فردا (نمونه)", todayJdn, done = false)
    )

    fun sampleOccasionPresets(): List<DemoOccasionPreset> = listOf(
        DemoOccasionPreset(
            id = "norouz",
            labelFa = "تبریک نوروز",
            titleFa = "نوروز مبارک",
            messageFa = "سال نو را با آرزوی تندرستی، شادی و روزهایی سرشار از آرامش و برکت تبریک می‌گوییم.",
            senderFa = "خانواده رضایی (نمونه)",
            templateIndex = 0
        ),
        DemoOccasionPreset(
            id = "birthday",
            labelFa = "تبریک تولد",
            titleFa = "زادروزت خجسته باد",
            messageFa = "برایت سالی پر از سلامتی، موفقیت‌های درخشان و لبخندهای همیشگی آرزو می‌کنیم.",
            senderFa = "تقویم و آب‌وهوا (نمونه)",
            templateIndex = 2
        ),
        DemoOccasionPreset(
            id = "religious",
            labelFa = "مناسبت مذهبی",
            titleFa = "عید سعید مبارک",
            messageFa = "این مناسبت فرخنده را تبریک عرض نموده و بهترین‌ها را برای شما و عزیزانتان آرزومندیم.",
            senderFa = "مجموعه تقویم و آب‌وهوا",
            templateIndex = 0
        ),
        DemoOccasionPreset(
            id = "condolence",
            labelFa = "تسلیت",
            titleFa = "تسلیت و همدردی",
            messageFa = "درگذشت عزیز سفرکرده را صمیمانه تسلیت عرض نموده و برای بازماندگان صبر و آرامش مسئلت داریم.",
            senderFa = "دوستان و همراهان (نمونه)",
            templateIndex = 1
        )
    )

    fun sampleDailyForecast(): DailyBlock = DailyBlock(
        time = listOf("روز ۱", "روز ۲", "روز ۳", "روز ۴", "روز ۵", "روز ۶", "روز ۷"),
        weather_code = listOf(2, 61, 63, 3, 1, 0, 2),
        temperature_2m_max = listOf(14.0, 11.0, 9.5, 13.0, 17.5, 20.0, 18.5),
        temperature_2m_min = listOf(2.0, 1.5, 0.5, 3.0, 5.5, 7.0, 6.0),
        sunrise = listOf("06:58", "06:57", "06:56", "06:55", "06:54", "06:53", "06:52"),
        sunset = listOf("17:12", "17:13", "17:14", "17:15", "17:16", "17:17", "17:18"),
        uv_index_max = listOf(3.2, 2.1, 1.8, 3.0, 4.5, 5.1, 4.6),
        precipitation_probability_max = listOf(20, 65, 80, 30, 10, 5, 15),
        precipitation_sum = listOf(0.0, 4.2, 9.6, 0.8, 0.0, 0.0, 0.2),
        wind_speed_10m_max = listOf(24.0, 38.0, 32.0, 18.0, 14.0, 12.0, 19.0)
    )

    fun sampleAirQuality(): AirCurrent = AirCurrent(
        time = "نمونه آزمایشی",
        us_aqi = 68.0,
        pm2_5 = 21.4,
        pm10 = 39.2,
        ozone = 54.0
    )

    fun sampleFamilyMembers(): List<DemoFamilyMember> = listOf(
        DemoFamilyMember("m1", "رضا", "پدر"),
        DemoFamilyMember("m2", "مریم", "مادر"),
        DemoFamilyMember("m3", "سارا", "همسر"),
        DemoFamilyMember("m4", "مهدی", "فرزند")
    )

    fun sampleFamilyEvents(todayJdn: Int): List<FamilyEventDraft> = listOf(
        FamilyEventDraft(
            id = "fam_1",
            title = "دورهمی شام خانوادگی (نمونه)",
            assignee = "همه اعضا",
            jalaliDateText = PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn + 1))
        ),
        FamilyEventDraft(
            id = "fam_2",
            title = "نوبت معاینه پزشکی (نمونه)",
            assignee = "مریم",
            jalaliDateText = PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn + 3))
        ),
        FamilyEventDraft(
            id = "fam_3",
            title = "خرید لوازم مدرسه (نمونه)",
            assignee = "رضا",
            jalaliDateText = PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn + 5))
        ),
        FamilyEventDraft(
            id = "fam_4",
            title = "کلاس زبان هفتگی (نمونه)",
            assignee = "مهدی",
            jalaliDateText = PersianDate.faJalali(PersianDate.jdnToJalali(todayJdn + 2))
        )
    )

    fun sampleAssistantConversations(): List<DemoAssistantMessage> = listOf(
        DemoAssistantMessage(
            id = "a1",
            fromUser = true,
            textFa = "مناسبت‌های مهم این هفته کدام‌اند؟"
        ),
        DemoAssistantMessage(
            id = "a2",
            fromUser = false,
            textFa = "[پاسخ نمونه — هوش مصنوعی متصل نیست] در نسخه متصل، این بخش مناسبت‌های رسمی، مذهبی و رویدادهای شخصی هفته جاری را به‌صورت خلاصه و فارسی فهرست می‌کند."
        ),
        DemoAssistantMessage(
            id = "a3",
            fromUser = true,
            textFa = "بهترین زمان برای پیاده‌روی عصر امروز با توجه به هوا چه ساعتی است؟"
        ),
        DemoAssistantMessage(
            id = "a4",
            fromUser = false,
            textFa = "[پاسخ نمونه — هوش مصنوعی متصل نیست] پس از اتصال امن به سرویس هوش مصنوعی، پیشنهادهای زمانی با استفاده از داده‌های واقعی پیش‌بینی هوا و کیفیت هوای شهر انتخابی شما نمایش داده خواهد شد."
        )
    )

    fun sampleDashboardConfig(): DashboardConfig = DashboardConfigManager.normalize(
        DashboardConfig(layoutMode = DashboardLayoutMode.BALANCED)
    )

    fun sampleWidgetSpecs(): List<DemoWidgetSpec> = listOf(
        DemoWidgetSpec(
            id = "monthly_calendar",
            titleFa = "ویجت تقویم ماهانه فارسی",
            descFa = "نمای فشرده ماه جاری همراه با برجسته‌سازی تعطیلات رسمی و امروز",
            sizeLabelFa = "۴×۳"
        ),
        DemoWidgetSpec(
            id = "prayer_times",
            titleFa = "ویجت اوقات شرعی",
            descFa = "نمایش وقت اذان بعدی و ساعات شرعی روز روی صفحه اصلی",
            sizeLabelFa = "۴×۲"
        ),
        DemoWidgetSpec(
            id = "daily_combined",
            titleFa = "ویجت ترکیبی روزانه",
            descFa = "تاریخ سه‌گانه، وضعیت هوا، اوقات شرعی و رویداد مهم امروز در یک قاب",
            sizeLabelFa = "۴×۳"
        )
    )
}
