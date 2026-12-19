package com.calendarweather.app.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * پس‌زمینه داینامیک صفحه آب‌وهوا: رنگ گرادیان متناسب با وضعیت هوا و شب/روز
 */
object WeatherBackground {

    val default = listOf(Color(0xFF6BA3D6), Color(0xFFE8EEF4))

    fun colors(code: Int?, isDay: Boolean): List<Color> = when {
        code == null -> default
        code in 95..99 ->
            listOf(Color(0xFF37474F), Color(0xFF6D8296)) // رعد و برق
        (code in 71..77) || (code in 85..86) ->
            if (isDay) listOf(Color(0xFF7FA8C9), Color(0xFFE3F2FD))
            else listOf(Color(0xFF26323F), Color(0xFF3E4E60)) // برف
        (code in 51..67) || (code in 80..82) ->
            if (isDay) listOf(Color(0xFF546E7A), Color(0xFFB9C8D0))
            else listOf(Color(0xFF1E2A32), Color(0xFF35434E)) // باران
        code == 45 || code == 48 ->
            listOf(Color(0xFF78909C), Color(0xFFCFD8DC)) // مه
        code == 0 && isDay ->
            listOf(Color(0xFF42A5F5), Color(0xFFFFF0C2)) // آفتابی
        code == 0 ->
            listOf(Color(0xFF0F1B33), Color(0xFF253658)) // شب صاف
        code in 1..3 && isDay ->
            listOf(Color(0xFF6BA3D6), Color(0xFFE8EEF4)) // ابری روز
        code in 1..3 ->
            listOf(Color(0xFF1B2740), Color(0xFF31415E)) // ابری شب
        else -> default
    }

    /** آیا پس‌زمینه تیره است؟ (برای انتخاب رنگ متن بیرون کارت‌ها) */
    fun isDark(code: Int?, isDay: Boolean): Boolean {
        val top = colors(code, isDay).first()
        val lum = 0.299f * top.red + 0.587f * top.green + 0.114f * top.blue
        return lum < 0.5f
    }

    /** رنگ متن بخش‌های بیرون کارت روی گرادیان */
    fun contentColor(code: Int?, isDay: Boolean): Color =
        if (isDark(code, isDay)) Color(0xFFECEFF1) else Color(0xFF1C2630)

    fun brush(code: Int?, isDay: Boolean): Brush = Brush.verticalGradient(colors(code, isDay))
}
