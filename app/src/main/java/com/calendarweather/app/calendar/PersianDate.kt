package com.calendarweather.app.calendar

/**
 * موتور تقویم اپلیکیشن: تبدیل دقیق بین میلادی، شمسی (جلالی) و قمری
 *
 * همه محاسبات بر پایه «شماره روز ژولینی» (JDN) انجام می‌شود.
 * الگوریتم‌ها با تست‌های خودکار روی تاریخ‌های شناخته‌شده بررسی شده‌اند.
 */
data class Ymd(val y: Int, val m: Int, val d: Int)

object PersianDate {

    // ---------------- میلادی <-> JDN ----------------

    fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
        val a = (14 - gm) / 12
        val y = gy + 4800 - a
        val m = gm + 12 * a - 3
        return gd + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun jdnToGregorian(jdn: Int): Ymd {
        var a = jdn + 32044
        val b = (4 * a + 3) / 146097
        a -= (146097 * b) / 4
        val c = (4 * a + 3) / 1461
        a -= (1461 * c) / 4
        val m = (5 * a + 2) / 153
        val day = a - (153 * m + 2) / 5 + 1
        val month = m + 3 - 12 * (m / 10)
        val year = 100 * b + c - 4800 + m / 10
        return Ymd(year, month, day)
    }

    // ---------------- شمسی <-> میلادی ----------------

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Ymd {
        val gDm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var jy = if (gy <= 1600) 0 else 979
        val g = gy - if (gy <= 1600) 621 else 1600
        val gy2 = if (gm > 2) g + 1 else g
        var days = 365 * g + (gy2 + 3) / 4 - (gy2 + 99) / 100 +
            (gy2 + 399) / 400 - 80 + gd + gDm[gm - 1]
        jy += 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
        val jd = if (days < 186) 1 + days % 31 else 1 + (days - 186) % 30
        return Ymd(jy, jm, jd)
    }

    fun jalaliToGregorian(jy0: Int, jm: Int, jd: Int): Ymd {
        var jy = jy0
        var gy = if (jy > 979) 1600 else 621
        jy -= if (jy > 979) 979 else 0
        var days = 365 * jy + (jy / 33) * 8 + ((jy % 33) + 3) / 4 + 78 + jd +
            (if (jm < 7) (jm - 1) * 31 else (jm - 7) * 30 + 186)
        gy += 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            days -= 1
            gy += 100 * (days / 36524)
            days %= 36524
            if (days >= 365) days += 1
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val leapG = (gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)
        val lengths = intArrayOf(31, if (leapG) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 12
        for (i in lengths.indices) {
            if (gd <= lengths[i]) {
                gm = i + 1
                break
            }
            gd -= lengths[i]
        }
        return Ymd(gy, gm, gd)
    }

    fun jdnToJalali(jdn: Int): Ymd {
        val g = jdnToGregorian(jdn)
        return gregorianToJalali(g.y, g.m, g.d)
    }

    fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
        val g = jalaliToGregorian(jy, jm, jd)
        return gregorianToJdn(g.y, g.m, g.d)
    }

    // ---------------- قمری (تبولی + تطبیق رسمی تقویم ایران) ----------------
    // برای سال‌های ۱۴۴۷ و ۱۴۴۸ قمری (پوشش کامل ۱۴۰۴ و ۱۴۰۵ شمسی) آغاز ماه‌ها بر اساس
    // تقویم رسمی ایران (مؤسسه ژئوفیزیک دانشگاه تهران) کالیبره شده‌اند تا از خطای یک‌روزه
    // جلوگیری شود. برای سایر سال‌ها از محاسبه تبولی استاندارد استفاده می‌شود.

    private const val HIJRI_EPOCH_JDN = 1948440 // ۱ محرم سال ۱ قمری

    private data class HijriMonthStart(val hy: Int, val hm: Int, val startJdn: Int)

    private val officialIranHijriStarts: List<HijriMonthStart> = listOf(
        // 1447 AH (1404 SH - early 1405 SH)
        HijriMonthStart(1447, 1, 2460854),  // 1 Muharram 1447 = 6 Tir 1404
        HijriMonthStart(1447, 2, 2460883),  // 1 Safar 1447 = 4 Mordad 1404 (Muharram: 29d)
        HijriMonthStart(1447, 3, 2460913),  // 1 Rabi I 1447 = 3 Shahrivar 1404 (Safar: 30d)
        HijriMonthStart(1447, 4, 2460943),  // 1 Rabi II 1447 = 2 Mehr 1404 (Rabi I: 30d)
        HijriMonthStart(1447, 5, 2460973),  // 1 Jumada I 1447 = 2 Aban 1404 (Rabi II: 30d)
        HijriMonthStart(1447, 6, 2461002),  // 1 Jumada II 1447 = 1 Azar 1404 (Jumada I: 29d)
        HijriMonthStart(1447, 7, 2461032),  // 1 Rajab 1447 = 1 Dey 1404 (Jumada II: 30d)
        HijriMonthStart(1447, 8, 2461062),  // 1 Shaban 1447 = 1 Bahman 1404 (Rajab: 30d)
        HijriMonthStart(1447, 9, 2461091),  // 1 Ramadan 1447 = 30 Bahman 1404 (Shaban: 29d)
        HijriMonthStart(1447, 10, 2461121), // 1 Shawwal 1447 = 1 Farvardin 1405 (Ramadan: 30d)
        HijriMonthStart(1447, 11, 2461150), // 1 Dhu al-Qadah 1447 = 30 Farvardin 1405 (Shawwal: 29d)
        HijriMonthStart(1447, 12, 2461179), // 1 Dhu al-Hijjah 1447 = 28 Ordibehesht 1405 (DQ: 29d)
        // 1448 AH (1405 SH)
        HijriMonthStart(1448, 1, 2461208),  // 1 Muharram 1448 = 26 Khordad 1405 (DH: 29d)
        HijriMonthStart(1448, 2, 2461238),  // 1 Safar 1448 = 25 Tir 1405 (Muharram: 30d)
        HijriMonthStart(1448, 3, 2461267),  // 1 Rabi I 1448 = 23 Mordad 1405 (Safar: 29d)
        HijriMonthStart(1448, 4, 2461297),  // 1 Rabi II 1448 = 22 Shahrivar 1405 (Rabi I: 30d)
        HijriMonthStart(1448, 5, 2461327),  // 1 Jumada I 1448 = 21 Mehr 1405 (Rabi II: 30d)
        HijriMonthStart(1448, 6, 2461356),  // 1 Jumada II 1448 = 20 Aban 1405 (Jumada I: 29d)
        HijriMonthStart(1448, 7, 2461386),  // 1 Rajab 1448 = 20 Azar 1405 (Jumada II: 30d)
        HijriMonthStart(1448, 8, 2461416),  // 1 Shaban 1448 = 20 Dey 1405 (Rajab: 30d)
        HijriMonthStart(1448, 9, 2461445),  // 1 Ramadan 1448 = 19 Bahman 1405 (Shaban: 29d)
        HijriMonthStart(1448, 10, 2461475)  // 1 Shawwal 1448 = 19 Esfand 1405 (Ramadan: 30d)
    )

    private val officialIranHijriStartMap: Map<Int, Int> =
        officialIranHijriStarts.associate { (it.hy * 100 + it.hm) to it.startJdn }

    private fun tabularHijriToJdn(hy: Int, hm: Int, hd: Int): Int =
        HIJRI_EPOCH_JDN - 1 + 354 * (hy - 1) + (3 + 11 * hy) / 30 +
            29 * (hm - 1) + hm / 2 + hd

    private fun tabularHijriMonthLength(hy: Int, hm: Int): Int =
        if (hm % 2 == 1) 30
        else if (hm == 12 && isHijriLeap(hy)) 30
        else 29

    fun isHijriLeap(hy: Int): Boolean = ((11 * hy + 14) % 30) < 11

    fun hijriMonthLength(hy: Int, hm: Int): Int {
        val currentStart = officialIranHijriStartMap[hy * 100 + hm]
        if (currentStart != null) {
            val nextHy = if (hm == 12) hy + 1 else hy
            val nextHm = if (hm == 12) 1 else hm + 1
            val nextStart = officialIranHijriStartMap[nextHy * 100 + nextHm]
            if (nextStart != null) {
                return (nextStart - currentStart).coerceIn(29, 30)
            }
        }
        return tabularHijriMonthLength(hy, hm)
    }

    fun hijriToJdn(hy: Int, hm: Int, hd: Int): Int {
        val calibratedStart = officialIranHijriStartMap[hy * 100 + hm]
        return if (calibratedStart != null) {
            calibratedStart + hd - 1
        } else {
            tabularHijriToJdn(hy, hm, hd)
        }
    }

    fun jdnToHijri(jdn: Int): Ymd {
        val first = officialIranHijriStarts.first()
        val last = officialIranHijriStarts.last()
        val lastEndJdn = last.startJdn + tabularHijriMonthLength(last.hy, last.hm) - 1
        if (jdn in first.startJdn..lastEndJdn) {
            var matched = first
            for (entry in officialIranHijriStarts) {
                if (entry.startJdn <= jdn) {
                    matched = entry
                } else {
                    break
                }
            }
            val day = jdn - matched.startJdn + 1
            return Ymd(matched.hy, matched.hm, day)
        }

        val prior = jdn - HIJRI_EPOCH_JDN
        val hy = (30 * prior + 10646) / 10631
        var hd = jdn - tabularHijriToJdn(hy, 1, 1) + 1
        var hm = 1
        while (hm <= 12) {
            val len = tabularHijriMonthLength(hy, hm)
            if (hd <= len) break
            hd -= len
            hm += 1
        }
        return Ymd(hy, hm.coerceAtMost(12), hd)
    }

    // ---------------- کمکی‌ها ----------------

    /** روز هفته به‌سبک ایران: ۰=شنبه ... ۶=جمعه */
    fun persianWeekday(jdn: Int): Int = (jdn + 2) % 7

    /** طول ماه شمسی؛ برای اسفند از تعداد روزهای واقعی سال استفاده می‌کند */
    fun jalaliMonthLength(jy: Int, jm: Int): Int =
        when {
            jm <= 6 -> 31
            jm <= 11 -> 30
            else -> if (jalaliToJdn(jy + 1, 1, 1) - jalaliToJdn(jy, 1, 1) == 366) 30 else 29
        }

    /** شماره روز امروز بر اساس تاریخ و منطقه زمانی دستگاه (نه UTC) */
    fun todayJdn(timeZone: java.util.TimeZone = java.util.TimeZone.getDefault()): Int {
        val cal = java.util.Calendar.getInstance(timeZone)
        return gregorianToJdn(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    // ---------------- نام‌های فارسی ----------------

    val jalaliMonths = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    val gregorianMonths = listOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "جولای", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    val hijriMonths = listOf(
        "محرم", "صفر", "ربیع‌الاول", "ربیع‌الثانی", "جمادی‌الاول", "جمادی‌الثانی",
        "رجب", "شعبان", "رمضان", "شوال", "ذی‌القعده", "ذی‌الحجه"
    )

    val weekdays = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    // ---------------- اعداد فارسی ----------------

    fun String.toFaDigits(): String {
        val sb = StringBuilder()
        for (c in this) {
            sb.append(if (c in '0'..'9') ('۰' + (c - '0')) else c)
        }
        return sb.toString()
    }

    fun faNum(n: Int): String = n.toString().toFaDigits()

    /** قالب‌بندی عدد اعشاری با اطمینان از ارقام انگلیسی و سپس تبدیل به فارسی */
    fun faDecimal(value: Double, digits: Int = 0): String =
        String.format(java.util.Locale.US, "%.${digits}f", value).toFaDigits()

    /** دمای قابل نمایش مثل ۱۲° */
    fun faTemp(t: Double?): String =
        if (t == null) "--" else faDecimal(t) + "°"

    /** تبدیل رشته ساعت مثل 05:21 به ارقام فارسی */
    fun faTime(s: String): String = s.toFaDigits()

    /** متن تاریخ شمسی مثل ۲۸ آذر ۱۴۰۵ */
    fun faJalali(jalali: Ymd): String =
        "${faNum(jalali.d)} ${jalaliMonths[jalali.m - 1]} ${faNum(jalali.y)}"

    /** متن تاریخ میلادی مثل ۱۹ دسامبر ۲۰۲۶ */
    fun faGregorian(g: Ymd): String =
        "${faNum(g.d)} ${gregorianMonths[g.m - 1]} ${faNum(g.y)}"

    /** متن تاریخ قمری مثل ۹ جمادی‌الثانی ۱۴۴۸ */
    fun faHijri(h: Ymd): String =
        "${faNum(h.d)} ${hijriMonths[h.m - 1]} ${faNum(h.y)}"

    fun weekdayName(jdn: Int): String = weekdays[persianWeekday(jdn)]

    /** جهت باد بر اساس درجه (شمال، شمال‌شرقی، ...) */
    fun windDirection(deg: Int?): String {
        if (deg == null) return ""
        val dirs = listOf("شمال", "شمال‌شرقی", "شرقی", "جنوب‌شرقی", "جنوب", "جنوب‌غربی", "غرب", "شمال‌غربی")
        val norm = ((deg % 360) + 360) % 360
        val idx = (norm + 22) / 45
        return dirs[idx.coerceIn(0, 7)]
    }
}
