package com.calendarweather.app.rakat

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calendarweather.app.calendar.PersianDate
import kotlin.math.min

data class MihrabPalette(
    val screenBackdropTop: Color,
    val screenBackdropBottom: Color,
    val nicheTop: Color,
    val nicheBottom: Color,
    val outerGlow: Color,
    val goldBorder: Color,
    val goldBorderSoft: Color,
    val primaryInk: Color,
    val secondaryInk: Color,
    val rakatArrowColor: Color,
    val sajdahArrowColor: Color,
    val selectedButtonBg: Color,
    val selectedButtonText: Color,
    val unselectedButtonBg: Color,
    val unselectedButtonBorder: Color,
    val unselectedButtonText: Color,
    val completionBadgeBg: Color,
    val completionBadgeText: Color
)

fun mihrabPalette(isDark: Boolean): MihrabPalette = if (isDark) {
    MihrabPalette(
        screenBackdropTop = Color(0xFF15171A),
        screenBackdropBottom = Color(0xFF1D2025),
        nicheTop = Color(0xFF343940),
        nicheBottom = Color(0xFF23272D),
        outerGlow = Color(0xFFFFFFFF).copy(alpha = 0.20f),
        goldBorder = Color(0xFFD6B25E),
        goldBorderSoft = Color(0xFFB59244),
        primaryInk = Color(0xFFF3F0E8),
        secondaryInk = Color(0xFFC8CCD2),
        rakatArrowColor = Color(0xFFEAECEF),
        sajdahArrowColor = Color(0xFFD6B25E),
        selectedButtonBg = Color(0xFFE8E4DA),
        selectedButtonText = Color(0xFF1A1C1F),
        unselectedButtonBg = Color(0xFF262A30),
        unselectedButtonBorder = Color(0xFF6B7078),
        unselectedButtonText = Color(0xFFE6E8EC),
        completionBadgeBg = Color(0xFF2F3F36),
        completionBadgeText = Color(0xFFB9E6CB)
    )
} else {
    MihrabPalette(
        screenBackdropTop = Color(0xFFF4F5F7),
        screenBackdropBottom = Color(0xFFE8EAEE),
        nicheTop = Color(0xFFECEDF0),
        nicheBottom = Color(0xFFD9DCE1),
        outerGlow = Color(0xFFFFFFFF).copy(alpha = 0.92f),
        goldBorder = Color(0xFFC59D3F),
        goldBorderSoft = Color(0xFFD8BC75),
        primaryInk = Color(0xFF22252A),
        secondaryInk = Color(0xFF535861),
        rakatArrowColor = Color(0xFF22252A),
        sajdahArrowColor = Color(0xFFB38B2D),
        selectedButtonBg = Color(0xFF22252A),
        selectedButtonText = Color(0xFFFAFAFA),
        unselectedButtonBg = Color(0xFFFAFBFD),
        unselectedButtonBorder = Color(0xFF3A3F47),
        unselectedButtonText = Color(0xFF22252A),
        completionBadgeBg = Color(0xFFE6F0EA),
        completionBadgeText = Color(0xFF1D4D33)
    )
}

private enum class MihrabDisplayMode {
    INITIAL,
    COUNTING,
    COMPLETION_PHRASE
}

/**
 * Large architectural Mihrab niche for the Prayer Rakat Counter.
 * - Initial idle state: centered "بسم الله" typographic placeholder and instruction text.
 * - Active counting (including right after the final Sajdah tap before acknowledgment):
 *   current Rakat title near the top, upward arrows matching [RakatSession.upArrowCount],
 *   downward arrows matching [RakatSession.downArrowCount], and "سجده اول"/"سجده دوم".
 * - Completion phrase state (after one additional separate tap): centered "تقبل الله", 0 arrows.
 */
@Composable
fun RakatMihrabCanvas(
    session: RakatSession,
    countPulseId: Long,
    @Suppress("UNUSED_PARAMETER") statusMessageFa: String?,
    palette: MihrabPalette,
    onTapCount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseProgress = remember { Animatable(0f) }
    LaunchedEffect(countPulseId) {
        if (countPulseId > 0L) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    val displayMode = when {
        session.isIdle -> MihrabDisplayMode.INITIAL
        session.showCompletionPhrase -> MihrabDisplayMode.COMPLETION_PHRASE
        else -> MihrabDisplayMode.COUNTING
    }

    val interactionSource = remember { MutableInteractionSource() }
    val accessibilityText = when (displayMode) {
        MihrabDisplayMode.INITIAL ->
            "محراب رکعت‌شمار؛ ${RakatSession.INITIAL_PHRASE_FA}، ${session.prayerType.labelFa}. برای شروع شمارش صفحه را لمس نمایید"
        MihrabDisplayMode.COMPLETION_PHRASE ->
            "محراب رکعت‌شمار؛ ${RakatSession.COMPLETION_PHRASE_FA}، ${session.prayerType.labelFa}"
        MihrabDisplayMode.COUNTING ->
            if (session.isCompleted) {
                "محراب رکعت‌شمار؛ ${session.prayerType.labelFa}، ${session.rakatTitleFa}، ${session.sajdahLabelFa}. برای پایان نماز صفحه را لمس نمایید"
            } else {
                "محراب رکعت‌شمار؛ ${session.prayerType.labelFa}، ${session.rakatTitleFa}، ${session.sajdahLabelFa}. برای ثبت گام بعدی لمس کنید"
            }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Keep Mihrab gracefully proportioned on compact phones, tall phones, and tablets.
        val maxArchWidth = min(maxWidth.value - 8f, 460f).dp
        val maxArchHeight = (maxHeight.value - 4f).coerceAtLeast(240f).dp
        val archWidth = min(maxArchWidth.value, maxArchHeight.value * 0.78f).dp
        val archHeight = min(maxArchHeight.value, archWidth.value / 0.62f).dp

        Box(
            modifier = Modifier
                .size(width = archWidth, height = archHeight)
                .clip(RoundedCornerShape(topStart = 200.dp, topEnd = 200.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .semantics { contentDescription = accessibilityText }
                .clickable(
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.goldBorder.copy(alpha = 0.25f)),
                    onClick = onTapCount
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val insetX = w * 0.055f
                val insetTop = h * 0.042f
                val insetBottom = h * 0.032f

                val archPath = buildMihrabArchPath(
                    left = insetX,
                    right = w - insetX,
                    top = insetTop,
                    springY = h * 0.36f,
                    bottom = h - insetBottom
                )

                // Soft layered white ambient glow around the Mihrab silhouette
                val glowWidths = listOf(28.dp.toPx(), 18.dp.toPx(), 10.dp.toPx(), 5.dp.toPx())
                val glowAlphas = listOf(0.16f, 0.24f, 0.38f, 0.55f)
                for (i in glowWidths.indices) {
                    drawPath(
                        path = archPath,
                        color = palette.outerGlow.copy(alpha = palette.outerGlow.alpha * glowAlphas[i] / 0.55f),
                        style = Stroke(width = glowWidths[i], cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Light gray niche interior
                drawPath(
                    path = archPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(palette.nicheTop, palette.nicheBottom),
                        startY = insetTop,
                        endY = h - insetBottom
                    )
                )
                drawPath(
                    path = archPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (palette.nicheTop.red > 0.5f) 0.36f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.48f),
                        radius = w * 0.58f
                    )
                )

                // Subtle expanding tap pulse ring on accepted taps
                if (pulseProgress.value > 0f && pulseProgress.value < 1f) {
                    val p = pulseProgress.value
                    drawCircle(
                        color = palette.goldBorder.copy(alpha = (1f - p) * 0.42f),
                        radius = w * (0.16f + p * 0.24f),
                        center = Offset(w * 0.5f, h * 0.50f),
                        style = Stroke(width = (1f - p) * 4.dp.toPx() + 1.dp.toPx())
                    )
                }

                // Thin elegant golden outer border
                drawPath(
                    path = archPath,
                    color = palette.goldBorder,
                    style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                )

                // Finer recessed inner golden hairline
                val innerArch = buildMihrabArchPath(
                    left = insetX + 7.dp.toPx(),
                    right = w - insetX - 7.dp.toPx(),
                    top = insetTop + 8.dp.toPx(),
                    springY = h * 0.368f,
                    bottom = h - insetBottom - 7.dp.toPx()
                )
                drawPath(
                    path = innerArch,
                    color = palette.goldBorderSoft.copy(alpha = 0.72f),
                    style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Round)
                )

                // Minimal apex diamond finial on top of the arch
                val apex = Offset(w * 0.5f, insetTop)
                val d = 4.5.dp.toPx()
                val finial = Path().apply {
                    moveTo(apex.x, apex.y - d * 1.35f)
                    lineTo(apex.x + d, apex.y)
                    lineTo(apex.x, apex.y + d * 1.35f)
                    lineTo(apex.x - d, apex.y)
                    close()
                }
                drawPath(finial, color = palette.goldBorder)
            }

            AnimatedContent(
                targetState = displayMode,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(tween(240), initialScale = 0.95f))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "mihrabStateContent",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = archWidth * 0.14f, vertical = archHeight * 0.09f)
            ) { mode ->
                when (mode) {
                    MihrabDisplayMode.INITIAL -> InitialMihrabContent(
                        prayerNameFa = session.prayerType.labelFa,
                        totalRakats = session.totalRakats,
                        palette = palette
                    )
                    MihrabDisplayMode.COUNTING -> ActiveCountingMihrabContent(
                        session = session,
                        archWidth = archWidth,
                        palette = palette
                    )
                    MihrabDisplayMode.COMPLETION_PHRASE -> CompletionPhraseMihrabContent(
                        prayerNameFa = session.prayerType.labelFa,
                        totalRakats = session.totalRakats,
                        palette = palette
                    )
                }
            }
        }
    }
}

@Composable
private fun InitialMihrabContent(
    prayerNameFa: String,
    totalRakats: Int,
    palette: MihrabPalette
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = RakatSession.INITIAL_PHRASE_FA,
                fontSize = 54.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryInk.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )

            Canvas(modifier = Modifier.size(width = 76.dp, height = 6.dp)) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, palette.goldBorder, Color.Transparent)
                    ),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Text(
                text = "برای استفاده از رکعت شمار، صفحه را لمس نمایید.",
                fontSize = 14.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                color = palette.secondaryInk,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$prayerNameFa (${PersianDate.faNum(totalRakats)} رکعت)",
                fontSize = 12.sp,
                color = palette.secondaryInk.copy(alpha = 0.80f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CompletionPhraseMihrabContent(
    prayerNameFa: String,
    totalRakats: Int,
    palette: MihrabPalette
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = RakatSession.COMPLETION_PHRASE_FA,
                fontSize = 54.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryInk.copy(alpha = 0.94f),
                textAlign = TextAlign.Center
            )

            Canvas(modifier = Modifier.size(width = 76.dp, height = 6.dp)) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, palette.goldBorder, Color.Transparent)
                    ),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Text(
                text = "$prayerNameFa (${PersianDate.faNum(totalRakats)} رکعت)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.secondaryInk,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ActiveCountingMihrabContent(
    session: RakatSession,
    archWidth: Dp,
    palette: MihrabPalette
) {
    val upArrowSize = (archWidth * 0.145f).coerceIn(34.dp, 54.dp)
    val downArrowSize = (archWidth * 0.16f).coerceIn(38.dp, 58.dp)

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Upper portion: current Rakat title
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 34.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedContent(
                targetState = session.rakatTitleFa,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(tween(200), initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(150)))
                },
                label = "rakatTitle"
            ) { title ->
                Text(
                    text = title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryInk,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "${session.prayerType.labelFa} • ${PersianDate.faNum(session.currentRakat)} از ${PersianDate.faNum(session.totalRakats)}",
                fontSize = 12.sp,
                color = palette.secondaryInk
            )
        }

        // Center portion: Upward arrows matching current Rakat number
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            for (index in 1..session.upArrowCount) {
                DirectionalArrow(
                    isUpward = true,
                    color = palette.rakatArrowColor,
                    arrowSize = upArrowSize,
                    key = "up_${session.prayerType.name}_${session.currentRakat}_$index"
                )
            }
        }

        // Lower portion: Downward arrows matching current Sajdah number + Persian label
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            Canvas(modifier = Modifier.size(width = 64.dp, height = 2.dp)) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, palette.goldBorderSoft, Color.Transparent)
                    ),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (index in 1..session.downArrowCount) {
                    DirectionalArrow(
                        isUpward = false,
                        color = palette.sajdahArrowColor,
                        arrowSize = downArrowSize,
                        key = "down_${session.prayerType.name}_${session.currentRakat}_$index"
                    )
                }
            }

            AnimatedContent(
                targetState = session.sajdahLabelFa,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.94f))
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "sajdahLabel"
            ) { label ->
                Text(
                    text = label,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.sajdahArrowColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DirectionalArrow(
    isUpward: Boolean,
    color: Color,
    arrowSize: Dp,
    key: String
) {
    val scale = remember(key) { Animatable(0.45f) }
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 220),
        label = "arrowAlpha"
    )
    LaunchedEffect(key) {
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    Canvas(
        modifier = Modifier
            .size(arrowSize)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha
            }
    ) {
        val w = size.width
        val h = size.height
        val stroke = (w * 0.14f).coerceAtLeast(3.dp.toPx())
        val cx = w / 2f

        val shaftStartY = if (isUpward) h * 0.86f else h * 0.14f
        val shaftEndY = if (isUpward) h * 0.16f else h * 0.84f
        val wingY = if (isUpward) h * 0.44f else h * 0.56f
        val wingSpan = w * 0.34f

        val path = Path().apply {
            moveTo(cx, shaftStartY)
            lineTo(cx, shaftEndY)
            moveTo(cx - wingSpan, wingY)
            lineTo(cx, shaftEndY)
            lineTo(cx + wingSpan, wingY)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun buildMihrabArchPath(
    left: Float,
    right: Float,
    top: Float,
    springY: Float,
    bottom: Float
): Path {
    val midX = (left + right) / 2f
    val width = right - left
    val archHeight = springY - top
    val cornerRadius = width * 0.045f
    return Path().apply {
        moveTo(left + cornerRadius, bottom)
        quadraticTo(left, bottom, left, bottom - cornerRadius)
        lineTo(left, springY)
        cubicTo(
            left, top + archHeight * 0.42f,
            midX - width * 0.25f, top + archHeight * 0.13f,
            midX, top
        )
        cubicTo(
            midX + width * 0.25f, top + archHeight * 0.13f,
            right, top + archHeight * 0.42f,
            right, springY
        )
        lineTo(right, bottom - cornerRadius)
        quadraticTo(right, bottom, right - cornerRadius, bottom)
        close()
    }
}
