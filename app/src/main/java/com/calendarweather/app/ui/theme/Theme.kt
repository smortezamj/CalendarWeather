package com.calendarweather.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * تم اپلیکیشن: به‌صورت خودکار از تم تیره یا روشن سیستم گوشی پیروی می‌کند.
 */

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
    onPrimary = Color(0xFF0B3D91),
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
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
