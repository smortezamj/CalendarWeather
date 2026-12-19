package com.calendarweather.app.weather

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FilterDrama
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * نگاشت کدهای استاندارد هواشناسی (WMO) که Open-Meteo برمی‌گرداند
 * به متن فارسی، آیکون و رنگ مناسب.
 */
data class WeatherInfo(val text: String, val icon: ImageVector, val color: Color)

object WeatherCodes {

    fun info(code: Int?, isDay: Boolean): WeatherInfo {
        val sunColor = Color(0xFFFFB300)
        val moonColor = Color(0xFFB0BEC5)
        val cloudColor = Color(0xFF78909C)
        val rainColor = Color(0xFF1E88E5)
        val snowColor = Color(0xFF4FC3F7)
        val stormColor = Color(0xFF8E24AA)

        return when (code) {
            0 -> if (isDay) WeatherInfo("آفتابی", Icons.Filled.LightMode, sunColor)
            else WeatherInfo("صاف", Icons.Filled.DarkMode, moonColor)
            1 -> if (isDay) WeatherInfo("عمدتاً آفتابی", Icons.Filled.LightMode, sunColor)
            else WeatherInfo("عمدتاً صاف", Icons.Filled.DarkMode, moonColor)
            2 -> WeatherInfo("نیمه‌ابری", Icons.Filled.WbCloudy, cloudColor)
            3 -> WeatherInfo("ابری", Icons.Filled.FilterDrama, cloudColor)
            45, 48 -> WeatherInfo("مه‌آلود", Icons.Filled.BlurOn, cloudColor)
            51 -> WeatherInfo("نم‌نم باران ضعیف", Icons.Filled.Grain, rainColor)
            53 -> WeatherInfo("نم‌نم باران", Icons.Filled.Grain, rainColor)
            55 -> WeatherInfo("نم‌نم باران شدید", Icons.Filled.Grain, rainColor)
            56, 57 -> WeatherInfo("نم‌نم باران یخ‌زده", Icons.Filled.Grain, snowColor)
            61 -> WeatherInfo("باران ضعیف", Icons.Filled.Umbrella, rainColor)
            63 -> WeatherInfo("باران متوسط", Icons.Filled.Umbrella, rainColor)
            65 -> WeatherInfo("باران شدید", Icons.Filled.Umbrella, rainColor)
            66, 67 -> WeatherInfo("باران منجمد", Icons.Filled.AcUnit, snowColor)
            71 -> WeatherInfo("بارف ضعیف", Icons.Filled.AcUnit, snowColor)
            73 -> WeatherInfo("بارف متوسط", Icons.Filled.AcUnit, snowColor)
            75 -> WeatherInfo("بارف شدید", Icons.Filled.AcUnit, snowColor)
            77 -> WeatherInfo("دانه‌های برف", Icons.Filled.AcUnit, snowColor)
            80 -> WeatherInfo("رگبار باران ضعیف", Icons.Filled.Umbrella, rainColor)
            81 -> WeatherInfo("رگبار باران", Icons.Filled.Umbrella, rainColor)
            82 -> WeatherInfo("رگبار باران شدید", Icons.Filled.Umbrella, rainColor)
            85, 86 -> WeatherInfo("رگبار برف", Icons.Filled.AcUnit, snowColor)
            95 -> WeatherInfo("رعد و برق", Icons.Filled.Thunderstorm, stormColor)
            96, 99 -> WeatherInfo("رعد و برق با تگرگ", Icons.Filled.Thunderstorm, stormColor)
            else -> WeatherInfo("نامشخص", Icons.Filled.Air, cloudColor)
        }
    }
}
