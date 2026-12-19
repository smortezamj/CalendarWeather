package com.calendarweather.app.weather

import com.calendarweather.app.calendar.PersianDate

/**
 * تحلیل پیش‌بینی روزهای آینده و ساخت هشدارهای وضعیت هوا:
 * بارش سنگین، باد شدید، گرما و سرمای شدید، برف و رعد و برق
 */
object WeatherAlerts {

    /** شدت: ۱ = توجه، ۲ = هشدار مهم */
    data class Alert(
        val title: String,
        val text: String,
        val severity: Int
    )

    fun forForecast(daily: DailyBlock?): List<Alert> {
        if (daily == null || daily.time.size < 2) return emptyList()
        val alerts = mutableListOf<Alert>()

        val code = daily.weather_code.getOrNull(1)
        val precip = daily.precipitation_sum?.getOrNull(1)
        val wind = daily.wind_speed_10m_max?.getOrNull(1)
        val tMax = daily.temperature_2m_max.getOrNull(1)
        val tMin = daily.temperature_2m_min.getOrNull(1)
        val rainProb = daily.precipitation_probability_max?.getOrNull(1)

        val tomorrow = daily.time.getOrNull(1) ?: return emptyList()
        val jdn = runCatching {
            val p = tomorrow.split("-")
            PersianDate.gregorianToJdn(p[0].toInt(), p[1].toInt(), p[2].toInt())
        }.getOrNull()
        val dayName = if (jdn == PersianDate.todayJdn() + 1) "فردا" else PersianDate.weekdayName(jdn ?: 0)

        if (code != null && code in 95..99) {
            alerts += Alert("طوفان و رعد و برق", "برای $dayName احتمال رعد و برق و طوفان پیش‌بینی شده است.", 2)
        }
        if (code != null && (code in 71..77 || code in 85..86)) {
            alerts += Alert("برف و سرمای شدید", "برای $dayName بارش برف پیش‌بینی شده؛ مراقب لغزندگی جاده‌ها باشید.", 2)
        }
        if (precip != null && precip >= 10) {
            alerts += Alert("بارش سنگین", "برای $dayName حدود ${PersianDate.faDecimal(precip, 1)} میلی‌متر بارش پیش‌بینی شده است.", 2)
        } else if (precip != null && precip >= 2) {
            alerts += Alert("احتمال بارش", "برای $dayName بارش باران پیش‌بینی شده؛ چتر را فراموش نکنید.", 1)
        } else if (rainProb != null && rainProb >= 60) {
            alerts += Alert("احتمال بارش", "احتمال بارش برای $dayName ${PersianDate.faNum(rainProb)}٪ است.", 1)
        }
        if (wind != null && wind >= 50) {
            alerts += Alert("باد شدید", "سرعت باد در $dayName تا ${PersianDate.faNum(wind.toInt())} کیلومتر بر ساعت پیش‌بینی شده است.", 2)
        }
        if (tMax != null && tMax >= 40) {
            alerts += Alert("گرمای شدید", "بیشینه دما در $dayName ${PersianDate.faTemp(tMax)} است؛ از نور آفتاب در ساعات گرم دوری کنید.", 2)
        }
        if (tMin != null && tMin <= -5) {
            alerts += Alert("سرمای شدید", "کمینه دما در $dayName ${PersianDate.faTemp(tMin)} است؛ گرم نگه‌داشتن بدن مهم است.", 2)
        }
        return alerts.take(3)
    }
}
