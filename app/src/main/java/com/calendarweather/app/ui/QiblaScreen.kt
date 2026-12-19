package com.calendarweather.app.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CompassCalibration
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.MainViewModel
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.weather.PrayerApiClient
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * صفحه قبله‌نما: قطب‌نمای زنده با سنسور جهت‌یاب گوشی
 * - سوزن قرمز همیشه به سمت قبله می‌چرخد
 * - هنگام هم‌راستایی گوشی با قبله، لرزش کوتاه هشدار می‌دهد
 * - روی گوشی‌های بدون سنسور قطب‌نما، فقط زاویه عددی قبله از شمال نشان داده می‌شود
 */
@Composable
fun QiblaScreen(viewModel: MainViewModel) {
    val city by viewModel.city.collectAsState()
    val qiblaDeg = remember(city.latitude, city.longitude) {
        PrayerApiClient.qiblaDirection(city.latitude, city.longitude)
    }
    val distanceKm = remember(city.latitude, city.longitude) {
        distanceToKaabaKm(city.latitude, city.longitude)
    }
    val heading = rememberCompassHeading()
    val haptic = LocalHapticFeedback.current

    val diff = heading?.let { angleDiff(qiblaDeg.toFloat(), it) }
    val aligned = diff != null && abs(diff) <= 4f

    LaunchedEffect(aligned) {
        if (aligned) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        // ---------- سربرگ ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Explore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "قبله‌نما",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = "بر اساس شهر انتخابی: ${city.name}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // ---------- کارت قطب‌نما ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (aligned) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CompassDial(
                    heading = heading,
                    qiblaAngle = qiblaDeg.toFloat(),
                    aligned = aligned
                )
                Spacer(modifier = Modifier.height(12.dp))
                when {
                    heading == null -> Text(
                        text = "سنسور قطب‌نما در این دستگاه یافت نشد؛ زاویه دقیق قبله از شمال در کارت پایین نشان داده شده است",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    aligned -> Text(
                        text = "رو به قبله هستید",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    else -> Text(
                        text = "گوشی را افقی نگه دارید و آرام بچرخانید تا سوزن قرمز به نشانگر بالا برسد",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // ---------- کارت اطلاعات عددی ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoRow(
                    label = "زاویه قبله از شمال",
                    value = "${PersianDate.faNum(qiblaDeg)} درجه"
                )
                InfoRow(
                    label = "فاصله تا مکه مکرمه",
                    value = "${PersianDate.faNum(distanceKm)} کیلومتر"
                )
                heading?.let {
                    InfoRow(
                        label = "جهت فعلی گوشی",
                        value = "${PersianDate.faNum(it.roundToInt())} درجه"
                    )
                }
            }
        }

        // ---------- راهنمای استفاده ----------
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Filled.CompassCalibration,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "برای دقت بیشتر، گوشی را دور از اشیای فلزی و میدان‌های مغزی قوی نگه دارید؛ اگر سوزن ناگهانی انحراف داشت، گوشی را در هوا به شکل عدد ۸ حرکت دهید تا قطب‌نما کالیبره شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = "محاسبه قبله با روش دایره عظیمه از مرکز کعبه (عرض ۲۱٫۴۲ و طول ۳۹٫۸۳ درجه)",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

/** سطر اطلاعات: برچسب در سمت راست و مقدار پررنگ در سمت چپ */
@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** اختلاف دو زاویه در بازه −۱۸۰ تا +۱۸۰ */
private fun angleDiff(a: Float, b: Float): Float {
    val d = (a - b) % 360f
    return when {
        d > 180f -> d - 360f
        d < -180f -> d + 360f
        else -> d
    }
}

/** فاصله تا کعبه بر حسب کیلومتر (فاصله دایره عظیمه) */
private fun distanceToKaabaKm(lat: Double, lng: Double): Int {
    val kaabaLat = 21.4225
    val kaabaLng = 39.8262
    val r = 6371.0
    val dLat = Math.toRadians(kaabaLat - lat)
    val dLng = Math.toRadians(kaabaLng - lng)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat)) * cos(Math.toRadians(kaabaLat)) *
        sin(dLng / 2) * sin(dLng / 2)
    return (r * 2 * atan2(sqrt(a), sqrt(1 - a))).roundToInt()
}

/**
 * خواندن پیوسته جهت قطب‌نمای گوشی بر حسب درجه از شمال جغرافیایی
 * با سنسور Rotation Vector و در نبود آن، با ترکیب شتاب‌سنج و میدان مغناطیسی
 * اگر هیچ سنسوری نبود، null برمی‌گردد
 */
@Composable
private fun rememberCompassHeading(): Float? {
    val context = LocalContext.current
    var heading by remember { mutableStateOf<Float?>(null) }

    DisposableEffect(context) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sm == null) {
            onDispose { }
        } else {
            val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            val gravity = FloatArray(3)
            val geomag = FloatArray(3)
            val r = FloatArray(9)
            val remapped = FloatArray(9)
            val orientation = FloatArray(3)
            var haveAcc = false
            var haveMag = false
            var lastRaw = 0f
            var lastEmitted = 0f

            fun emit(azimuthDeg: Double) {
                // گرد کردن به یک درجه برای کاهش بروزرسانی‌های بی‌دلیل
                val raw = Math.round(azimuthDeg).toFloat()
                if (abs(angleDiff(raw, lastEmitted)) < 1f) return
                lastEmitted = raw
                // هموارسازی حول دایره تا سوزن نرم بچرخد
                val delta = angleDiff(raw, lastRaw)
                lastRaw = (lastRaw + delta * 0.3f + 360f) % 360f
                heading = lastRaw
            }

            fun computeFrom(matrix: FloatArray) {
                val rotation = try {
                    @Suppress("DEPRECATION")
                    (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)
                        ?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                } catch (e: Exception) {
                    Surface.ROTATION_0
                }
                val axisX: Int
                val axisY: Int
                when (rotation) {
                    Surface.ROTATION_90 -> { axisX = SensorManager.AXIS_Y; axisY = SensorManager.AXIS_MINUS_X }
                    Surface.ROTATION_180 -> { axisX = SensorManager.AXIS_MINUS_X; axisY = SensorManager.AXIS_MINUS_Z }
                    Surface.ROTATION_270 -> { axisX = SensorManager.AXIS_MINUS_Y; axisY = SensorManager.AXIS_X }
                    else -> { axisX = SensorManager.AXIS_X; axisY = SensorManager.AXIS_Z }
                }
                if (SensorManager.remapCoordinateSystem(matrix, axisX, axisY, remapped)) {
                    SensorManager.getOrientation(remapped, orientation)
                    emit(Math.toDegrees(orientation[0].toDouble()))
                }
            }

            fun combineFallback() {
                if (haveAcc && haveMag &&
                    SensorManager.getRotationMatrix(r, null, gravity, geomag)
                ) {
                    computeFrom(r)
                }
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(r, event.values)
                            computeFrom(r)
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            haveAcc = true
                            combineFallback()
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomag, 0, 3)
                            haveMag = true
                            combineFallback()
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }

            val sensors: List<Sensor> =
                if (rotationVector != null) listOf(rotationVector)
                else listOfNotNull(accel, mag)
            sensors.forEach { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }

            onDispose { sensors.forEach { sm.unregisterListener(listener) } }
        }
    }

    return heading
}

/**
 * قطب‌نمای گرافیکی: صفحهٔ درجه‌بندی همراه با چرخش گوشی می‌چرخد،
 * سوزن قرمز و آیکن کعبه روی صفحه در زاویه قبله قرار دارند؛
 * وقتی نوک سوزن به نشانگر ثابت بالا برسد، یعنی رو به قبله هستید
 */
@Composable
private fun CompassDial(heading: Float?, qiblaAngle: Float, aligned: Boolean) {
    val textMeasurer = rememberTextMeasurer()
    val dialColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.surfaceVariant
    val tickColor = MaterialTheme.colorScheme.onSurface
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val needleColor = Color(0xFFD32F2F)
    val kaabaColor = Color(0xFF141414)
    val kaabaBand = Color(0xFFC8A24B)
    val okColor = Color(0xFF2E7D32)
    val h = heading ?: 0f

    Canvas(modifier = Modifier.size(280.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)
        val radius = size.minDimension / 2f

        // حلقه اصلی؛ هنگام هم‌راستایی سبز می‌شود
        drawCircle(
            color = fillColor.copy(alpha = 0.45f),
            radius = radius - 4.dp.toPx(),
            center = center
        )
        drawCircle(
            color = if (aligned) okColor else dialColor,
            radius = radius - 4.dp.toPx(),
            center = center,
            style = Stroke(width = if (aligned) 6.dp.toPx() else 3.dp.toPx())
        )

        // صفحهٔ چرخان: درجه‌بندی، برچسب جهت‌ها، سوزن قبله و آیکن کعبه
        rotate(degrees = -h, pivot = center) {

            // درجه‌بندی هر ۱۵ درجه
            for (d in 0..355 step 15) {
                val major = d % 90 == 0
                val mid = d % 45 == 0
                val tickLen = when {
                    major -> 18.dp.toPx()
                    mid -> 12.dp.toPx()
                    else -> 7.dp.toPx()
                }
                val rad = Math.toRadians(d.toDouble())
                val outer = radius - 8.dp.toPx()
                val sx = cx + sin(rad).toFloat() * outer
                val sy = cy - cos(rad).toFloat() * outer
                val ex = cx + sin(rad).toFloat() * (outer - tickLen)
                val ey = cy - cos(rad).toFloat() * (outer - tickLen)
                drawLine(
                    color = tickColor.copy(alpha = if (major) 0.9f else 0.45f),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // برچسب جهت‌های اصلی
            val labelStyle = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            listOf("شمال" to 0, "شرق" to 90, "جنوب" to 180, "غرب" to 270).forEach { (label, deg) ->
                val layout = textMeasurer.measure(AnnotatedString(label), labelStyle)
                val rad = Math.toRadians(deg.toDouble())
                val pos = Offset(
                    cx + sin(rad).toFloat() * (radius - 42.dp.toPx()),
                    cy - cos(rad).toFloat() * (radius - 42.dp.toPx())
                )
                drawText(
                    textLayoutResult = layout,
                    color = if (deg == 0) dialColor else labelColor,
                    topLeft = pos - Offset(
                        layout.size.width / 2f,
                        layout.size.height / 2f
                    )
                )
            }

            // سوزن قبله
            val qRad = Math.toRadians(qiblaAngle.toDouble())
            val needleLen = radius * 0.55f
            val tipX = cx + sin(qRad).toFloat() * needleLen
            val tipY = cy - cos(qRad).toFloat() * needleLen
            drawLine(
                color = needleColor,
                start = center,
                end = Offset(tipX, tipY),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            // نوک فلش سوزن
            val backX = tipX - sin(qRad).toFloat() * 14.dp.toPx()
            val backY = tipY - cos(qRad).toFloat() * 14.dp.toPx()
            val perp1 = qRad + Math.PI / 2
            val perp2 = qRad - Math.PI / 2
            drawPath(
                path = Path().apply {
                    moveTo(tipX, tipY)
                    lineTo(backX + sin(perp1).toFloat() * 7.dp.toPx(), backY - cos(perp1).toFloat() * 7.dp.toPx())
                    lineTo(backX + sin(perp2).toFloat() * 7.dp.toPx(), backY - cos(perp2).toFloat() * 7.dp.toPx())
                    close()
                },
                color = needleColor
            )

            // آیکن کعبه در امتداد سوزن
            val iconPos = radius * 0.76f
            val kx = cx + sin(qRad).toFloat() * iconPos
            val ky = cy - cos(qRad).toFloat() * iconPos
            val side = 22.dp.toPx()
            drawRoundRect(
                color = kaabaColor,
                topLeft = Offset(kx - side / 2, ky - side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            drawRect(
                color = kaabaBand,
                topLeft = Offset(kx - side / 2, ky - side / 2 + side * 0.30f),
                size = Size(side, side * 0.16f)
            )

            // مرکز قطب‌نما
            drawCircle(color = needleColor, radius = 6.dp.toPx(), center = center)
            drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = center)
        }

        // نشانگر ثابت بالا: جهت فعلی دوربین گوشی
        val triY = cy - (radius - 4.dp.toPx())
        drawPath(
            path = Path().apply {
                moveTo(cx, triY + 11.dp.toPx())
                lineTo(cx - 6.dp.toPx(), triY)
                lineTo(cx + 6.dp.toPx(), triY)
                close()
            },
            color = if (aligned) okColor else dialColor
        )
    }
}
