package com.calendarweather.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.cos
import kotlin.math.sin

/**
 * آیکن متحرک هوا: خورشید چرخان، ماه، ابر متحرک، قطرات باران،
 * برف و رعد و برق — همه با Canvas و بدون هیچ کتابخانه بیرونی
 */
enum class SkyKind { SUN, MOON, CLOUD_SUN, CLOUD_MOON, CLOUD, FOG, DRIZZLE, RAIN, SNOW, THUNDER }

private val sunColor = Color(0xFFFBC02D)
private val cloudColor = Color(0xFF78909C)
private val dropColor = Color(0xFF29B6F6)
private val flakeColor = Color(0xFF7DD3F7)
private val boltColor = Color(0xFFFDD835)
private val moonColor = Color(0xFFD9E4F0)
private val starColor = Color(0xFFFFF176)
private val fogColor = Color(0xFF9FB2BC)

private fun skyKind(code: Int?, isDay: Boolean): SkyKind = when (code) {
    0 -> if (isDay) SkyKind.SUN else SkyKind.MOON
    1, 2 -> if (isDay) SkyKind.CLOUD_SUN else SkyKind.CLOUD_MOON
    3 -> SkyKind.CLOUD
    45, 48 -> SkyKind.FOG
    51, 53, 55, 56, 57 -> SkyKind.DRIZZLE
    61, 63, 65, 66, 67, 80, 81, 82 -> SkyKind.RAIN
    71, 73, 75, 77, 85, 86 -> SkyKind.SNOW
    95, 96, 99 -> SkyKind.THUNDER
    else -> if (isDay) SkyKind.SUN else SkyKind.MOON
}

@Composable
fun AnimatedWeatherIcon(code: Int?, isDay: Boolean, modifier: Modifier = Modifier) {
    val kind = skyKind(code, isDay)
    val transition = rememberInfiniteTransition(label = "weatherIcon")
    val drift by transition.animateFloat(
        initialValue = -1f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift"
    )
    val spin by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.94f, targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val fall by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing)),
        label = "fall"
    )
    val flash by transition.animateFloat(
        initialValue = 0.15f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "flash"
    )
    val twinkle by transition.animateFloat(
        initialValue = 0.15f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "twinkle"
    )

    // لایه جدا برای اینکه هلال ماه با BlendMode فقط داخل خود آیکن رسم شود
    Canvas(
        modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        val w = size.width * 0.30f
        val cx = size.width / 2f
        val cy = size.height * 0.42f
        when (kind) {
            SkyKind.SUN -> drawSun(cx, cy, size.width * 0.17f, spin, pulse)
            SkyKind.MOON -> drawMoon(cx, cy, size.width * 0.21f, twinkle)
            SkyKind.CLOUD_SUN -> {
                drawSun(cx + w * 0.85f, cy - w * 0.85f, w * 0.5f, spin, pulse)
                drawCloud(cx + drift * w * 0.14f, cy, w, cloudColor)
            }
            SkyKind.CLOUD_MOON -> {
                drawMoon(cx + w * 0.85f, cy - w * 0.85f, w * 0.5f, twinkle)
                drawCloud(cx + drift * w * 0.14f, cy, w, cloudColor)
            }
            SkyKind.CLOUD -> drawCloud(cx + drift * w * 0.14f, cy, w, cloudColor)
            SkyKind.FOG -> {
                drawCloud(cx, cy - w * 0.25f, w * 0.9f, cloudColor)
                for (i in 0..2) {
                    val y = cy + w * 0.45f + i * w * 0.42f
                    val shift = drift * w * 0.18f * (if (i % 2 == 0) 1f else -1f)
                    drawLine(
                        fogColor.copy(alpha = 0.85f - i * 0.2f),
                        Offset(cx - w * 0.9f + i * w * 0.22f + shift, y),
                        Offset(cx + w * 0.9f - i * w * 0.22f + shift, y),
                        strokeWidth = w * 0.13f,
                        cap = StrokeCap.Round
                    )
                }
            }
            SkyKind.DRIZZLE -> {
                drawCloud(cx, cy, w, cloudColor)
                drawDrops(cx, cy, w, 4, fall, dropColor, slant = 0.02f, len = w * 0.20f)
            }
            SkyKind.RAIN -> {
                drawCloud(cx, cy, w, cloudColor)
                drawDrops(cx, cy, w, 3, fall, dropColor, slant = 0.10f, len = w * 0.34f)
            }
            SkyKind.SNOW -> {
                drawCloud(cx, cy, w, cloudColor)
                for (i in 0..3) {
                    val phase = (fall + i * 0.27f) % 1f
                    val x = cx - w * 0.55f + i * w * 0.37f + sin(phase * 6.28f) * w * 0.10f
                    val y = cy + w * 0.60f + phase * w * 1.05f
                    drawCircle(flakeColor.copy(alpha = 1f - phase * 0.8f), radius = w * 0.09f, center = Offset(x, y))
                }
            }
            SkyKind.THUNDER -> {
                drawCloud(cx, cy, w, cloudColor)
                val bolt = Path().apply {
                    moveTo(cx + w * 0.18f, cy + w * 0.42f)
                    lineTo(cx - w * 0.28f, cy + w * 1.10f)
                    lineTo(cx + w * 0.04f, cy + w * 1.02f)
                    lineTo(cx - w * 0.18f, cy + w * 1.55f)
                }
                drawPath(bolt, color = boltColor.copy(alpha = flash), style = Stroke(width = w * 0.17f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawSun(cx: Float, cy: Float, r: Float, rotation: Float, scale: Float) {
    rotate(degrees = rotation, pivot = Offset(cx, cy)) {
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45).toDouble())
            val x1 = cx + r * 1.45f * cos(angle).toFloat()
            val y1 = cy + r * 1.45f * sin(angle).toFloat()
            val x2 = cx + r * 1.9f * cos(angle).toFloat()
            val y2 = cy + r * 1.9f * sin(angle).toFloat()
            drawLine(sunColor, Offset(x1, y1), Offset(x2, y2), strokeWidth = r * 0.30f, cap = StrokeCap.Round)
        }
    }
    drawCircle(sunColor, radius = r * scale, center = Offset(cx, cy))
}

private fun DrawScope.drawMoon(cx: Float, cy: Float, r: Float, starAlpha: Float) {
    drawCircle(moonColor, radius = r, center = Offset(cx, cy))
    // هلال: بریدن یک دایره با BlendMode.DstOut
    drawCircle(
        Color.Black,
        radius = r * 0.85f,
        center = Offset(cx + r * 0.55f, cy - r * 0.20f),
        blendMode = BlendMode.DstOut
    )
    drawCircle(starColor.copy(alpha = starAlpha), radius = r * 0.10f, center = Offset(cx - r * 1.5f, cy - r * 0.9f))
    drawCircle(starColor.copy(alpha = 1f - starAlpha), radius = r * 0.08f, center = Offset(cx - r * 1.0f, cy + r * 0.8f))
}

private fun DrawScope.drawCloud(cx: Float, cy: Float, w: Float, color: Color) {
    drawCircle(color, radius = w * 0.42f, center = Offset(cx - w * 0.55f, cy + w * 0.10f))
    drawCircle(color, radius = w * 0.55f, center = Offset(cx, cy - w * 0.10f))
    drawCircle(color, radius = w * 0.42f, center = Offset(cx + w * 0.55f, cy + w * 0.10f))
    drawRoundRect(
        color,
        topLeft = Offset(cx - w, cy + w * 0.02f),
        size = Size(w * 2f, w * 0.62f),
        cornerRadius = CornerRadius(w * 0.31f, w * 0.31f)
    )
}

private fun DrawScope.drawDrops(
    cx: Float, cy: Float, w: Float,
    count: Int, fall: Float, color: Color, slant: Float, len: Float
) {
    for (i in 0 until count) {
        val phase = (fall + i * (1f / count)) % 1f
        val x = cx - w * 0.55f + i * (w * 1.1f / (count - 1).coerceAtLeast(1))
        val y = cy + w * 0.62f + phase * w * 1.05f
        val alpha = 1f - phase * 0.85f
        drawLine(
            color.copy(alpha = alpha),
            Offset(x, y),
            Offset(x - len * slant * 4f, y + len),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }
}
