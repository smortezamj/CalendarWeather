package com.calendarweather.app.agriculture

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.UUID

/**
 * Supported crop types for irrigation scheduling.
 * Notes are general guidance and never replace actual soil moisture measurements.
 */
enum class CropType(
    val labelFa: String,
    val suggestedIntervalDays: Int,
    val waterNeedNoteFa: String
) {
    GRAINS(
        labelFa = "غلات و گندم",
        suggestedIntervalDays = 10,
        waterNeedNoteFa = "نیاز آبی متوسط؛ آبیاری عمیق با فاصله بیشتر معمولاً مناسب است."
    ),
    ORCHARD(
        labelFa = "باغ میوه",
        suggestedIntervalDays = 7,
        waterNeedNoteFa = "آبیاری قطره‌ای در ساعات خنک صبح یا عصر به کاهش تبخیر کمک می‌کند."
    ),
    VEGETABLES(
        labelFa = "صیفی‌جات",
        suggestedIntervalDays = 3,
        waterNeedNoteFa = "به رطوبت یکنواخت سطحی خاک حساس‌تر است؛ پایش روزانه رطوبت خاک توصیه می‌شود."
    ),
    GREENHOUSE(
        labelFa = "محصولات گلخانه‌ای",
        suggestedIntervalDays = 2,
        waterNeedNoteFa = "نیاز به پایش منظم دما، رطوبت نسبی و بستر کشت دارد."
    ),
    LEGUMES(
        labelFa = "حبوبات",
        suggestedIntervalDays = 7,
        waterNeedNoteFa = "از آب‌ایستادگی پرهیز شود؛ آبیاری متناسب با مرحله رشد انجام گیرد."
    ),
    SAFFRON(
        labelFa = "زعفران",
        suggestedIntervalDays = 14,
        waterNeedNoteFa = "در فصل خواب تابستانه نیاز آبی بسیار کمی دارد؛ زمان‌بندی فصلی مهم است."
    ),
    OTHER(
        labelFa = "سایر محصولات",
        suggestedIntervalDays = 5,
        waterNeedNoteFa = "دوره آبیاری را بر اساس نوع گیاه و رطوبت واقعی خاک تنظیم کنید."
    )
}

/**
 * Soil texture categories affecting drainage and moisture retention notes.
 */
enum class SoilType(
    val labelFa: String,
    val retentionNoteFa: String
) {
    SANDY(
        labelFa = "خاک شنی",
        retentionNoteFa = "نفوذ سریع آب و نگهداری پایین رطوبت؛ نوبت‌های کوتاه‌تر و منظم‌تر مناسب است."
    ),
    LOAM(
        labelFa = "خاک لومی",
        retentionNoteFa = "تعادل مناسب بین زهکشی و نگهداری آب؛ آبیاری با برنامه استاندارد توصیه می‌شود."
    ),
    CLAY(
        labelFa = "خاک رسی",
        retentionNoteFa = "نگهداری بالای رطوبت و نفوذ کند؛ از آبیاری بیش‌ازحد و آب‌ایستادگی جلوگیری شود."
    ),
    SILTY(
        labelFa = "خاک سیلتی (لای)",
        retentionNoteFa = "نگهداری متوسط تا خوب رطوبت؛ بررسی سله بستن سطح خاک مفید است."
    )
}

/**
 * Persistent irrigation schedule for a field or garden zone.
 */
data class IrrigationSchedule(
    val id: String = UUID.randomUUID().toString(),
    val fieldName: String,
    val cropType: CropType = CropType.ORCHARD,
    val soilType: SoilType = SoilType.LOAM,
    val lastIrrigationJdn: Int,
    val intervalDays: Int,
    val durationMinutes: Int,
    val notes: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun isValid(): Boolean =
        fieldName.isNotBlank() &&
            lastIrrigationJdn > 0 &&
            intervalDays in 1..365 &&
            durationMinutes in 1..1440 &&
            reminderHour in 0..23 &&
            reminderMinute in 0..59
}

/**
 * Historical log entry created whenever an irrigation event is marked completed.
 */
data class IrrigationHistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val scheduleId: String,
    val fieldName: String,
    val cropLabelFa: String,
    val irrigatedJdn: Int,
    val durationMinutes: Int,
    val notes: String = "",
    val recordedAtMillis: Long = System.currentTimeMillis()
)

enum class IrrigationStatus(val labelFa: String) {
    OVERDUE("عقب‌افتاده"),
    DUE_TODAY("امروز"),
    UPCOMING("آینده")
}

data class IrrigationTaskSummary(
    val schedule: IrrigationSchedule,
    val nextIrrigationJdn: Int,
    val remainingDays: Int,
    val status: IrrigationStatus
)

data class IrrigationCompletionResult(
    val updatedSchedule: IrrigationSchedule,
    val historyEntry: IrrigationHistoryEntry
)

/**
 * Pure JVM calculator for irrigation due dates, status classification, and completion updates.
 * All recommendations are approximate schedule calculations and do not replace real soil checks.
 */
object IrrigationCalculator {

    const val DISCLAIMER_FA =
        "توجه: محاسبات و زمان‌بندی‌های آبیاری برآوردهای کمکی بر اساس بازه ثبت‌شده هستند و جایگزین بررسی واقعی رطوبت خاک یا مشاوره کارشناسی نیستند."

    fun nextIrrigationJdn(schedule: IrrigationSchedule): Int =
        schedule.lastIrrigationJdn + schedule.intervalDays.coerceAtLeast(1)

    fun remainingDays(schedule: IrrigationSchedule, todayJdn: Int): Int =
        nextIrrigationJdn(schedule) - todayJdn

    fun statusOf(remainingDays: Int): IrrigationStatus = when {
        remainingDays < 0 -> IrrigationStatus.OVERDUE
        remainingDays == 0 -> IrrigationStatus.DUE_TODAY
        else -> IrrigationStatus.UPCOMING
    }

    fun summarize(schedule: IrrigationSchedule, todayJdn: Int): IrrigationTaskSummary {
        val next = nextIrrigationJdn(schedule)
        val remaining = next - todayJdn
        return IrrigationTaskSummary(
            schedule = schedule,
            nextIrrigationJdn = next,
            remainingDays = remaining,
            status = statusOf(remaining)
        )
    }

    fun summarizeAll(
        schedules: List<IrrigationSchedule>,
        todayJdn: Int
    ): List<IrrigationTaskSummary> =
        schedules
            .map { summarize(it, todayJdn) }
            .sortedWith(compareBy<IrrigationTaskSummary> { it.remainingDays }.thenBy { it.schedule.fieldName })

    fun overdueTasks(
        schedules: List<IrrigationSchedule>,
        todayJdn: Int
    ): List<IrrigationTaskSummary> =
        summarizeAll(schedules, todayJdn).filter { it.status == IrrigationStatus.OVERDUE }

    fun todayTasks(
        schedules: List<IrrigationSchedule>,
        todayJdn: Int
    ): List<IrrigationTaskSummary> =
        summarizeAll(schedules, todayJdn).filter { it.status == IrrigationStatus.DUE_TODAY }

    fun upcomingTasks(
        schedules: List<IrrigationSchedule>,
        todayJdn: Int
    ): List<IrrigationTaskSummary> =
        summarizeAll(schedules, todayJdn).filter { it.status == IrrigationStatus.UPCOMING }

    fun completeIrrigation(
        schedule: IrrigationSchedule,
        completedJdn: Int,
        durationMinutes: Int = schedule.durationMinutes,
        notes: String = "",
        recordedAtMillis: Long = System.currentTimeMillis(),
        entryId: String = UUID.randomUUID().toString()
    ): IrrigationCompletionResult {
        val safeDuration = durationMinutes.coerceIn(1, 1440)
        val updatedSchedule = schedule.copy(
            lastIrrigationJdn = completedJdn
        )
        val entry = IrrigationHistoryEntry(
            id = entryId,
            scheduleId = schedule.id,
            fieldName = schedule.fieldName,
            cropLabelFa = schedule.cropType.labelFa,
            irrigatedJdn = completedJdn,
            durationMinutes = safeDuration,
            notes = notes.trim().take(240),
            recordedAtMillis = recordedAtMillis
        )
        return IrrigationCompletionResult(updatedSchedule, entry)
    }

    fun uniqueWorkName(scheduleId: String): String = "irrigation_reminder_$scheduleId"
}

/**
 * Pure JVM JSON serialization helper shared by [IrrigationStore] and unit tests.
 */
object IrrigationCodec {

    private val gson = Gson()
    private val scheduleListType = object : TypeToken<List<IrrigationSchedule>>() {}.type
    private val historyListType = object : TypeToken<List<IrrigationHistoryEntry>>() {}.type

    fun encodeSchedules(items: List<IrrigationSchedule>): String = gson.toJson(items)

    fun decodeSchedules(json: String?): List<IrrigationSchedule> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val parsed: List<IrrigationSchedule>? = gson.fromJson(json, scheduleListType)
            parsed.orEmpty().filter { it.isValid() }
        }.getOrDefault(emptyList())
    }

    fun encodeHistory(items: List<IrrigationHistoryEntry>): String = gson.toJson(items)

    fun decodeHistory(json: String?): List<IrrigationHistoryEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val parsed: List<IrrigationHistoryEntry>? = gson.fromJson(json, historyListType)
            parsed.orEmpty().filter {
                it.fieldName.isNotBlank() && it.irrigatedJdn > 0 && it.durationMinutes > 0
            }
        }.getOrDefault(emptyList())
    }

    /**
     * In-memory sample data strictly for isolated Preview / Demo Mode.
     */
    fun sampleSchedules(todayJdn: Int): List<IrrigationSchedule> = listOf(
        IrrigationSchedule(
            id = "demo_irr_1",
            fieldName = "باغ سیب شمالی (نمونه)",
            cropType = CropType.ORCHARD,
            soilType = SoilType.LOAM,
            lastIrrigationJdn = todayJdn - 7,
            intervalDays = 7,
            durationMinutes = 90,
            notes = "بررسی نازل‌های ردیف سوم پیش از آبیاری",
            reminderEnabled = false
        ),
        IrrigationSchedule(
            id = "demo_irr_2",
            fieldName = "کرت صیفی‌جات (نمونه)",
            cropType = CropType.VEGETABLES,
            soilType = SoilType.SANDY,
            lastIrrigationJdn = todayJdn - 4,
            intervalDays = 3,
            durationMinutes = 45,
            notes = "آبیاری عصرگاهی ترجیح دارد",
            reminderEnabled = false
        ),
        IrrigationSchedule(
            id = "demo_irr_3",
            fieldName = "زمین گندم شرقی (نمونه)",
            cropType = CropType.GRAINS,
            soilType = SoilType.CLAY,
            lastIrrigationJdn = todayJdn - 6,
            intervalDays = 10,
            durationMinutes = 120,
            notes = "",
            reminderEnabled = false
        )
    )

    fun sampleHistory(todayJdn: Int): List<IrrigationHistoryEntry> = listOf(
        IrrigationHistoryEntry(
            id = "demo_hist_1",
            scheduleId = "demo_irr_1",
            fieldName = "باغ سیب شمالی (نمونه)",
            cropLabelFa = CropType.ORCHARD.labelFa,
            irrigatedJdn = todayJdn - 7,
            durationMinutes = 90,
            notes = "آبیاری کامل قطره‌ای"
        ),
        IrrigationHistoryEntry(
            id = "demo_hist_2",
            scheduleId = "demo_irr_2",
            fieldName = "کرت صیفی‌جات (نمونه)",
            cropLabelFa = CropType.VEGETABLES.labelFa,
            irrigatedJdn = todayJdn - 4,
            durationMinutes = 40,
            notes = "رطوبت سطحی خاک مناسب بود"
        )
    )
}
