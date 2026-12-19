package com.calendarweather.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.calendarweather.app.R

/**
 * تم اپلیکیشن: تم تیره/روشن خودکار یا دستی + ۵ رنگ اصلی قابل انتخاب
 * + فونت فارسی وزیرمتن برای همه متن‌ها
 */

private val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private fun vazirmatnTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = Vazirmatn),
        displayMedium = base.displayMedium.copy(fontFamily = Vazirmatn),
        displaySmall = base.displaySmall.copy(fontFamily = Vazirmatn),
        headlineLarge = base.headlineLarge.copy(fontFamily = Vazirmatn),
        headlineMedium = base.headlineMedium.copy(fontFamily = Vazirmatn),
        headlineSmall = base.headlineSmall.copy(fontFamily = Vazirmatn),
        titleLarge = base.titleLarge.copy(fontFamily = Vazirmatn),
        titleMedium = base.titleMedium.copy(fontFamily = Vazirmatn),
        titleSmall = base.titleSmall.copy(fontFamily = Vazirmatn),
        bodyLarge = base.bodyLarge.copy(fontFamily = Vazirmatn),
        bodyMedium = base.bodyMedium.copy(fontFamily = Vazirmatn),
        bodySmall = base.bodySmall.copy(fontFamily = Vazirmatn),
        labelLarge = base.labelLarge.copy(fontFamily = Vazirmatn),
        labelMedium = base.labelMedium.copy(fontFamily = Vazirmatn),
        labelSmall = base.labelSmall.copy(fontFamily = Vazirmatn)
    )
}

private data class AccentColors(
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
)

private val accents = listOf(
    // Blue (default)
    AccentColors(
        lightPrimary = Color(0xFF1565C0),
        lightContainer = Color(0xFFD6E4FF),
        lightOnContainer = Color(0xFF0B3D91),
        darkPrimary = Color(0xFF9FCBFF),
        darkOnPrimary = Color(0xFF002F65),
        darkContainer = Color(0xFF1E4C9A),
        darkOnContainer = Color(0xFFD6E4FF)
    ),
    // Green
    AccentColors(
        lightPrimary = Color(0xFF2E7D32),
        lightContainer = Color(0xFFC8E6C9),
        lightOnContainer = Color(0xFF143D17),
        darkPrimary = Color(0xFFA5D6A7),
        darkOnPrimary = Color(0xFF0A3910),
        darkContainer = Color(0xFF1B5E20),
        darkOnContainer = Color(0xFFC8E6C9)
    ),
    // Purple
    AccentColors(
        lightPrimary = Color(0xFF6A1B9A),
        lightContainer = Color(0xFFE1BEE7),
        lightOnContainer = Color(0xFF3D1058),
        darkPrimary = Color(0xFFCE93D8),
        darkOnPrimary = Color(0xFF380054),
        darkContainer = Color(0xFF4A148C),
        darkOnContainer = Color(0xFFE1BEE7)
    ),
    // Orange
    AccentColors(
        lightPrimary = Color(0xFFE65100),
        lightContainer = Color(0xFFFFE0B2),
        lightOnContainer = Color(0xFF6E2C00),
        darkPrimary = Color(0xFFFFB74D),
        darkOnPrimary = Color(0xFF4D2600),
        darkContainer = Color(0xFF7A4A00),
        darkOnContainer = Color(0xFFFFE0B2)
    ),
    // Pink
    AccentColors(
        lightPrimary = Color(0xFFAD1457),
        lightContainer = Color(0xFFF8BBD0),
        lightOnContainer = Color(0xFF5C0A2E),
        darkPrimary = Color(0xFFF48FB1),
        darkOnPrimary = Color(0xFF540026),
        darkContainer = Color(0xFF7A1140),
        darkOnContainer = Color(0xFFF8BBD0)
    )
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF0B3D91),
    secondary = Color(0xFF00838F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB2EBF2),
    onSecondaryContainer = Color(0xFF004D57),
    tertiary = Color(0xFFFFB300),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1B1C1F),
    surfaceVariant = Color(0xFFE3EAF3),
    onSurfaceVariant = Color(0xFF444B54),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF1B1C1F),
    error = Color(0xFFB3261E),
    outline = Color(0xFF90A4AE)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FCBFF),
    onPrimary = Color(0xFF002F65),
    primaryContainer = Color(0xFF1E4C9A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF4DD0E1),
    onSecondary = Color(0xFF00363B),
    secondaryContainer = Color(0xFF006064),
    onSecondaryContainer = Color(0xFFB2EBF2),
    tertiary = Color(0xFFFFD54F),
    surface = Color(0xFF1B1C1F),
    onSurface = Color(0xFFE3E2E6),
    surfaceVariant = Color(0xFF2A2C31),
    onSurfaceVariant = Color(0xFFB9C0CB),
    background = Color(0xFF121316),
    onBackground = Color(0xFFE3E2E6),
    error = Color(0xFFF2B8B5),
    outline = Color(0xFF546E7A)
)

@Composable
fun CalendarWeatherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val accent = accents[accentIndex.coerceIn(0, accents.size - 1)]
    val scheme = if (darkTheme) {
        DarkColors.copy(
            primary = accent.darkPrimary,
            onPrimary = accent.darkOnPrimary,
            primaryContainer = accent.darkContainer,
            onPrimaryContainer = accent.darkOnContainer
        )
    } else {
        LightColors.copy(
            primary = accent.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accent.lightContainer,
            onPrimaryContainer = accent.lightOnContainer
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = vazirmatnTypography(),
        content = content
    )
}
