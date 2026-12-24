package com.calendarweather.app.rakat

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.calendar.PersianDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class MihrabPalette(
    val backdropTop: Color,
    val backdropBottom: Color,
    val outerFrame: Color,
    val innerArchTop: Color,
    val innerArchBottom: Color,
    val goldPrimary: Color,
    val goldSoft: Color,
    val creamText: Color,
    val mutedAccent: Color,
    val surfaceCard: Color,
    val surfaceCardBorder: Color,
    val onCardText: Color,
    val onCardMuted: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val completedGlow: Color
)

fun mihrabPalette(isDark: Boolean): MihrabPalette = if (isDark) {
    MihrabPalette(
        backdropTop = Color(0xFF071D17),
        backdropBottom = Color(0xFF0B2B22),
        outerFrame = Color(0xFF0D3A2D),
        innerArchTop = Color(0xFF0F4C3A),
        innerArchBottom = Color(0xFF06211A),
        goldPrimary = Color(0xFFE2BE68),
        goldSoft = Color(0xFF9E7F39),
        creamText = Color(0xFFFAF3E0),
        mutedAccent = Color(0xFFB7CEBE),
        surfaceCard = Color(0xFF103329),
        surfaceCardBorder = Color(0xFF2B604E),
        onCardText = Color(0xFFF6EFE0),
        onCardMuted = Color(0xFFAEC5B7),
        primaryButton = Color(0xFFDAB65C),
        onPrimaryButton = Color(0xFF08221A),
        completedGlow = Color(0xFF69D19B)
    )
} else {
    MihrabPalette(
        backdropTop = Color(0xFFF8F2E4),
        backdropBottom = Color(0xFFEEE4CC),
        outerFrame = Color(0xFF124D3B),
        innerArchTop = Color(0xFF155C46),
        innerArchBottom = Color(0xFF0A3326),
        goldPrimary = Color(0xFFC99F45),
        goldSoft = Color(0xFFE5CC8B),
        creamText = Color(0xFFFDF8EB),
        mutedAccent = Color(0xFFD4E2D9),
        surfaceCard = Color(0xFFFFFBF1),
        surfaceCardBorder = Color(0xFFD9C79B),
        onCardText = Color(0xFF14352A),
        onCardMuted = Color(0xFF4F6B5F),
        primaryButton = Color(0xFF0F4D3A),
        onPrimaryButton = Color(0xFFFDF6E4),
        completedGlow = Color(0xFF4CD191)
    )
}

/**
 * Interactive architectural Islamic Mihrab frame displaying the selected prayer name,
 * current Rakat numeral, Sajdah step indicators, gilded progress ring, hanging sanctuary
 * lantern, and subtle geometric star ornaments.
 */
@Composable
fun RakatMihrabCanvas(
    prayerNameFa: String,
    currentRakat: Int,
    currentSajdah: Int,
    sajdahLabelFa: String,
    totalRakats: Int,
    completedSteps: Int,
    totalSteps: Int,
    status: RakatSessionStatus,
    countPulseId: Long,
    palette: MihrabPalette,
    interactionEnabled: Boolean,
    hintText: String,
    onTapCount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressTarget = if (totalSteps > 0) {
        (completedSteps.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "rakatProgress"
    )

    val pulseProgress = remember { Animatable(0f) }
    val numberScale = remember { Animatable(1f) }
    LaunchedEffect(countPulseId) {
        if (countPulseId > 0L) {
            pulseProgress.snapTo(0f)
            numberScale.snapTo(1.16f)
            pulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
            numberScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "lanternGlow")
    val lanternBreath by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lanternBreath"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isCompleted = status == RakatSessionStatus.COMPLETED
    val ringColor = if (isCompleted) palette.completedGlow else palette.goldPrimary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(0.78f)
            .clip(RoundedCornerShape(28.dp))
            .semantics {
                contentDescription = "محراب رکعت‌شمار؛ $prayerNameFa، رکعت ${PersianDate.faNum(currentRakat)} از ${PersianDate.faNum(totalRakats)}، $sajdahLabelFa"
            }
            .clickable(
                enabled = interactionEnabled,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = ripple(color = palette.goldPrimary.copy(alpha = 0.35f)),
                onClick = onTapCount
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Outer emerald architectural frame
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.outerFrame,
                        palette.innerArchBottom
                    )
                ),
                cornerRadius = CornerRadius(28.dp.toPx(), 28.dp.toPx())
            )

            // Subtle outer gold hairline border
            drawRoundRect(
                color = palette.goldPrimary.copy(alpha = 0.55f),
                topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
                size = Size(w - 14.dp.toPx(), h - 14.dp.toPx()),
                cornerRadius = CornerRadius(23.dp.toPx(), 23.dp.toPx()),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Subtle 8-point geometric star medallions in the upper spandrels
            drawEightPointStar(
                center = Offset(w * 0.16f, h * 0.14f),
                radius = w * 0.055f,
                color = palette.goldPrimary.copy(alpha = 0.28f)
            )
            drawEightPointStar(
                center = Offset(w * 0.84f, h * 0.14f),
                radius = w * 0.055f,
                color = palette.goldPrimary.copy(alpha = 0.28f)
            )

            // Side colonnettes framing the sanctuary niche
            val colWidth = w * 0.042f
            val colTop = h * 0.34f
            val colBottom = h * 0.90f
            listOf(w * 0.095f, w * (1f - 0.095f) - colWidth).forEach { left ->
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            palette.goldSoft.copy(alpha = 0.25f),
                            palette.goldPrimary.copy(alpha = 0.58f),
                            palette.goldSoft.copy(alpha = 0.22f)
                        ),
                        startX = left,
                        endX = left + colWidth
                    ),
                    topLeft = Offset(left, colTop),
                    size = Size(colWidth, colBottom - colTop),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }

            // Outer pointed Persian ogee Mihrab arch
            val outerArch = buildMihrabPath(
                left = w * 0.12f,
                right = w * 0.88f,
                top = h * 0.08f,
                springY = h * 0.35f,
                bottom = h * 0.91f
            )
            drawPath(
                path = outerArch,
                color = palette.goldPrimary.copy(alpha = 0.82f),
                style = Stroke(width = 3.dp.toPx())
            )

            // Inner recessed sanctuary niche
            val innerArch = buildMihrabPath(
                left = w * 0.155f,
                right = w * 0.845f,
                top = h * 0.115f,
                springY = h * 0.365f,
                bottom = h * 0.885f
            )
            drawPath(
                path = innerArch,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.innerArchTop,
                        palette.innerArchBottom
                    ),
                    startY = h * 0.115f,
                    endY = h * 0.89f
                )
            )
            drawPath(
                path = innerArch,
                color = palette.goldSoft.copy(alpha = 0.45f),
                style = Stroke(width = 1.4.dp.toPx())
            )

            // Hanging sanctuary lantern near the arch apex
            val lanternX = w * 0.5f
            val lanternY = h * 0.265f
            drawLine(
                color = palette.goldPrimary.copy(alpha = 0.7f),
                start = Offset(lanternX, h * 0.12f),
                end = Offset(lanternX, lanternY - 12.dp.toPx()),
                strokeWidth = 1.4.dp.toPx()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.goldPrimary.copy(alpha = 0.34f * lanternBreath),
                        Color.Transparent
                    ),
                    center = Offset(lanternX, lanternY),
                    radius = w * 0.16f
                ),
                center = Offset(lanternX, lanternY),
                radius = w * 0.16f
            )
            val lanternBody = Path().apply {
                moveTo(lanternX, lanternY - 12.dp.toPx())
                lineTo(lanternX + 7.dp.toPx(), lanternY - 3.dp.toPx())
                lineTo(lanternX + 5.dp.toPx(), lanternY + 7.dp.toPx())
                lineTo(lanternX, lanternY + 12.dp.toPx())
                lineTo(lanternX - 5.dp.toPx(), lanternY + 7.dp.toPx())
                lineTo(lanternX - 7.dp.toPx(), lanternY - 3.dp.toPx())
                close()
            }
            drawPath(lanternBody, color = palette.goldPrimary.copy(alpha = 0.9f))
            drawCircle(
                color = palette.creamText.copy(alpha = 0.85f * lanternBreath),
                radius = 3.dp.toPx(),
                center = Offset(lanternX, lanternY + 1.dp.toPx())
            )

            // Subtle expansion ripple on every valid count
            val dialCenter = Offset(w * 0.5f, h * 0.54f)
            val dialRadius = w * 0.275f
            if (pulseProgress.value > 0f && pulseProgress.value < 1f) {
                val p = pulseProgress.value
                drawCircle(
                    color = ringColor.copy(alpha = (1f - p) * 0.45f),
                    radius = dialRadius + p * w * 0.10f,
                    center = dialCenter,
                    style = Stroke(width = (1f - p) * 6.dp.toPx() + 1.dp.toPx())
                )
            }

            // Central golden halo + radial progress ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = if (isCompleted) 0.26f else 0.16f),
                        Color.Transparent
                    ),
                    center = dialCenter,
                    radius = dialRadius * 1.35f
                ),
                center = dialCenter,
                radius = dialRadius * 1.35f
            )
            drawCircle(
                color = palette.goldSoft.copy(alpha = 0.22f),
                radius = dialRadius,
                center = dialCenter,
                style = Stroke(width = 7.dp.toPx())
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(dialCenter.x - dialRadius, dialCenter.y - dialRadius),
                    size = Size(dialRadius * 2f, dialRadius * 2f),
                    style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Decorative pedestal line under the arch
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.goldPrimary.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    startX = w * 0.18f,
                    endX = w * 0.82f
                ),
                start = Offset(w * 0.18f, h * 0.885f),
                end = Offset(w * 0.82f, h * 0.885f),
                strokeWidth = 2.dp.toPx()
            )
        }

        // Center prayer label, Rakat numeral, Sajdah indicators, and contextual caption
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 54.dp, bottom = 34.dp, start = 44.dp, end = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(34.dp))
            Text(
                text = prayerNameFa,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = palette.goldPrimary
            )
            Text(
                text = PersianDate.faNum(currentRakat),
                fontSize = 72.sp,
                lineHeight = 76.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCompleted) palette.completedGlow else palette.creamText,
                modifier = Modifier.graphicsLayer {
                    scaleX = numberScale.value
                    scaleY = numberScale.value
                }
            )
            Text(
                text = "رکعت ${PersianDate.faNum(currentRakat)} از ${PersianDate.faNum(totalRakats)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = palette.goldPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SajdahPill(
                    label = "سجده ۱",
                    active = isCompleted || currentSajdah >= 1,
                    isCompleted = isCompleted,
                    palette = palette
                )
                SajdahPill(
                    label = "سجده ۲",
                    active = isCompleted || currentSajdah >= 2,
                    isCompleted = isCompleted,
                    palette = palette
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$sajdahLabelFa  •  گام ${PersianDate.faNum(completedSteps)} از ${PersianDate.faNum(totalSteps)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (isCompleted) palette.completedGlow else palette.creamText.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = hintText,
                fontSize = 11.sp,
                color = palette.mutedAccent,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun SajdahPill(
    label: String,
    active: Boolean,
    isCompleted: Boolean,
    palette: MihrabPalette
) {
    val accent = if (isCompleted) palette.completedGlow else palette.goldPrimary
    Surface(
        shape = RoundedCornerShape(50),
        color = if (active) accent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) accent else palette.goldSoft.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(7.dp)) {
                drawCircle(color = if (active) accent else palette.mutedAccent.copy(alpha = 0.45f))
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = if (active) palette.creamText else palette.mutedAccent
            )
        }
    }
}

private fun buildMihrabPath(
    left: Float,
    right: Float,
    top: Float,
    springY: Float,
    bottom: Float
): Path {
    val midX = (left + right) / 2f
    val width = right - left
    return Path().apply {
        moveTo(left, bottom)
        lineTo(left, springY)
        cubicTo(
            left, top + (springY - top) * 0.42f,
            midX - width * 0.24f, top + (springY - top) * 0.14f,
            midX, top
        )
        cubicTo(
            midX + width * 0.24f, top + (springY - top) * 0.14f,
            right, top + (springY - top) * 0.42f,
            right, springY
        )
        lineTo(right, bottom)
        close()
    }
}

private fun DrawScope.drawEightPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val innerRadius = radius * 0.46f
    val path = Path()
    for (i in 0 until 16) {
        val angle = (i * PI / 8.0) - (PI / 2.0)
        val r = if (i % 2 == 0) radius else innerRadius
        val x = center.x + cos(angle).toFloat() * r
        val y = center.y + sin(angle).toFloat() * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = 1.4.dp.toPx()))
    drawCircle(color = color, radius = radius * 0.16f, center = center)
}
