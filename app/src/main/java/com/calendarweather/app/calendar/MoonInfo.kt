package com.calendarweather.app.calendar

/**
 * محاسبه فاز ماه و «منزل ماه» (منازل قمر در تقویم‌های سنتی ایران)
 * محاسبات تقریبی با دقت مناسب برای نمایش عمومی است.
 */
object MoonInfo {

    private const val SYNODIC = 29.530588853 // طول ماه قمری به روز
    private const val NEW_MOON_REF_JDN = 2451550.1 // یک ماه نو مرجع (۶ ژانویه ۲۰۰۰)

    data class MoonPhase(val name: String, val ageDays: Double)

    /** فاز ماه برای یک روز مشخص */
    fun moonPhase(jdn: Int): MoonPhase {
        var age = (jdn - NEW_MOON_REF_JDN) % SYNODIC
        if (age < 0) age += SYNODIC
        val name = when {
            age < 1.0 || age > 28.5 -> "ماه نو (محاق)"
            age < 6.5 -> "هلال نو"
            age < 8.5 -> "تربیع نخستین"
            age < 13.5 -> "مه‌تاب افزایشی"
            age < 16.5 -> "ماه کامل (بدر)"
            age < 21.5 -> "مه‌تاب کاهشی"
            age < 23.5 -> "تربیع آخر"
            else -> "هلال کهن"
        }
        return MoonPhase(name, age)
    }

    /** ۲۸ منزل ماه در تقویم سنتی */
    private val mansions = listOf(
        "شرطان", "بُطین", "ثریا", "دَبَران", "هَقعه", "هَنعه", "ذِراع",
        "نَثره", "طَرفه", "جَبهه", "زُبرا", "صَرفه", "عَوّا", "سِماک",
        "غَفر", "زُبانا", "اِکلیل", "قَلب", "شَوله", "نَعائم", "بَلده",
        "سعد ذابح", "سعد بُلع", "سعد السعود", "سعد اخبیه", "فَرغ المقدم", "فَرغ المؤخر", "بَطن الحوت"
    )

    /** نام منزل ماه برای یک روز مشخص */
    fun lunarMansionName(jdn: Int): String {
        var lon = 218.316 + 13.176396 * (jdn - 2451545)
        lon = ((lon % 360) + 360) % 360
        val idx = (lon / (360.0 / 28)).toInt()
        return mansions[idx.coerceIn(0, 27)]
    }
}
