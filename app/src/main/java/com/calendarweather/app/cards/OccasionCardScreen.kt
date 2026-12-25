package com.calendarweather.app.cards

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.calendarweather.app.R
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.DemoModeBanner
import com.calendarweather.app.premium.DemoModeData
import com.calendarweather.app.premium.DemoNoticeChip
import com.calendarweather.app.premium.DemoStatusNotice
import com.calendarweather.app.premium.ModuleAccessMode
import com.calendarweather.app.premium.PremiumDemoAccessPolicy
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumManager
import java.io.File
import java.io.FileOutputStream

private data class CardTemplate(
    val nameFa: String,
    val startColor: Color,
    val endColor: Color,
    val textColor: Color
)

private val cardTemplates = listOf(
    CardTemplate("فیروزه‌ای اسلامی", Color(0xFF00695C), Color(0xFF004D40), Color.White),
    CardTemplate("لاجوردی رسمی", Color(0xFF1565C0), Color(0xFF0D47A1), Color.White),
    CardTemplate("یاقوتی مناسبتی", Color(0xFF880E4F), Color(0xFF4A148C), Color.White)
)

/**
 * Shareable Persian Occasion Cards module (Premium module F).
 * Uses bundled Vazirmatn fonts + StaticLayout with explicit RTL direction
 * + FileProvider + ACTION_SEND (zero storage permissions).
 * In Demo Mode, sample occasion selection, customization, and live preview work fully;
 * exporting/sharing explains honestly that it requires an active subscription.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OccasionCardScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val entitlement by premiumManager.state.collectAsState()
    val accessMode = PremiumDemoAccessPolicy.resolveAccess(
        PremiumFeature.OCCASION_CARDS,
        entitlement,
        premiumManager
    )
    val isDemo = accessMode == ModuleAccessMode.DEMO_PREVIEW
    val todayJalali = remember { PersianDate.jdnToJalali(PersianDate.todayJdn()) }
    val presets = remember { DemoModeData.sampleOccasionPresets() }

    var selectedPresetId by remember { mutableStateOf(presets.first().id) }
    var templateIndex by remember { mutableIntStateOf(presets.first().templateIndex) }
    var title by remember { mutableStateOf(presets.first().titleFa) }
    var message by remember { mutableStateOf(presets.first().messageFa) }
    var sender by remember { mutableStateOf(presets.first().senderFa) }
    var demoShareNotice by remember { mutableStateOf<String?>(null) }
    val template = cardTemplates[templateIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("cards_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "بازگشت")
            }
            Text(
                text = "کارت‌های مناسبت فارسی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        if (isDemo) {
            DemoModeBanner(
                feature = PremiumFeature.OCCASION_CARDS,
                onExitDemo = onBack,
                onOpenPremium = onOpenPremium
            )
        }

        // Visual preview card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.45f)
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(template.startColor, template.endColor)))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isDemo) {
                    DemoNoticeChip("پیش‌نمایش کارت نمونه")
                }
                Text(
                    text = PersianDate.faJalali(todayJalali),
                    style = MaterialTheme.typography.labelMedium,
                    color = template.textColor.copy(alpha = 0.85f)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = template.textColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = template.textColor.copy(alpha = 0.94f),
                    textAlign = TextAlign.Center
                )
                if (sender.isNotBlank()) {
                    Text(
                        text = "از طرف: $sender",
                        style = MaterialTheme.typography.labelMedium,
                        color = template.textColor.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Sample occasion presets
        Text("انتخاب مناسبت نمونه", style = MaterialTheme.typography.labelMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = selectedPresetId == preset.id,
                    onClick = {
                        selectedPresetId = preset.id
                        title = preset.titleFa
                        message = preset.messageFa
                        sender = preset.senderFa
                        templateIndex = preset.templateIndex
                        demoShareNotice = null
                    },
                    label = { Text(preset.labelFa) },
                    modifier = Modifier.testTag("card_preset_${preset.id}")
                )
            }
        }

        // Color template switcher
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cardTemplates.forEachIndexed { idx, tpl ->
                Surface(
                    color = if (idx == templateIndex) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { templateIndex = idx }
                ) {
                    Text(
                        text = tpl.nameFa,
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(60) },
            label = { Text("عنوان کارت") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = message,
            onValueChange = { message = it.take(180) },
            label = { Text("متن پیام") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = sender,
            onValueChange = { sender = it.take(40) },
            label = { Text("نام ارسال‌کننده") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                if (PremiumDemoAccessPolicy.shouldAllowShareExport(accessMode)) {
                    shareCardBitmap(
                        context = context,
                        template = template,
                        dateText = PersianDate.faJalali(todayJalali),
                        title = title,
                        message = message,
                        sender = sender
                    )
                } else {
                    demoShareNotice =
                        "در حالت پیش‌نمایش، خروجی و اشتراک‌گذاری فایل تصویر انجام نمی‌شود. این قابلیت پس از فعال‌سازی نسخه ویژه در دسترس خواهد بود."
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("share_occasion_card_button")
        ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (isDemo) "اشتراک‌گذاری تصویر (نیازمند نسخه ویژه)"
                else "اشتراک‌گذاری تصویر کارت (فونت وزیرمتن)"
            )
        }

        if (demoShareNotice != null) {
            DemoStatusNotice(text = demoShareNotice.orEmpty(), icon = Icons.Filled.Info)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun buildRtlStaticLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int
): StaticLayout {
    val normalized = OccasionCardLayout.normalizeRtlParagraph(text)
    return StaticLayout.Builder
        .obtain(normalized, 0, normalized.length, paint, widthPx)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setTextDirection(TextDirectionHeuristics.RTL)
        .setIncludePad(true)
        .setLineSpacing(4f, 1.18f)
        .build()
}

private fun shareCardBitmap(
    context: Context,
    template: CardTemplate,
    dateText: String,
    title: String,
    message: String,
    sender: String
) {
    runCatching {
        val spec = CardLayoutSpec()
        val regularFont = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
        val mediumFont = ResourcesCompat.getFont(context, R.font.vazirmatn_medium) ?: regularFont
        val boldFont = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: regularFont

        val bitmap = Bitmap.createBitmap(spec.widthPx, spec.heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, spec.widthPx.toFloat(), spec.heightPx.toFloat(),
                template.startColor.toArgb(), template.endColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(0f, 0f, spec.widthPx.toFloat(), spec.heightPx.toFloat(), 48f, 48f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.copy(alpha = 0.22f).toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(
            28f, 28f, spec.widthPx - 28f, spec.heightPx - 28f,
            34f, 34f, borderPaint
        )

        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.copy(alpha = 0.88f).toArgb()
            textSize = 32f
            typeface = mediumFont
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.toArgb()
            textSize = OccasionCardLayout.adaptiveTitleTextSizePx(title.length)
            typeface = boldFont
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.copy(alpha = 0.96f).toArgb()
            textSize = OccasionCardLayout.adaptiveBodyTextSizePx(message.length)
            typeface = regularFont
        }
        val senderPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.copy(alpha = 0.86f).toArgb()
            textSize = 30f
            typeface = mediumFont
        }

        val dateLayout = buildRtlStaticLayout(dateText, datePaint, spec.contentWidthPx)
        val titleLayout = buildRtlStaticLayout(title, titlePaint, spec.contentWidthPx)
        val bodyLayout = buildRtlStaticLayout(message, bodyPaint, spec.contentWidthPx)
        val senderLayout = if (sender.isNotBlank()) {
            buildRtlStaticLayout("از طرف: $sender", senderPaint, spec.contentWidthPx)
        } else null

        val positions = OccasionCardLayout.computeBlockPositions(
            spec = spec,
            dateHeightPx = dateLayout.height,
            titleHeightPx = titleLayout.height,
            bodyHeightPx = bodyLayout.height,
            senderHeightPx = senderLayout?.height ?: 0
        )

        val left = spec.horizontalPaddingPx.toFloat()
        canvas.save()
        canvas.translate(left, positions.dateTopPx)
        dateLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(left, positions.titleTopPx)
        titleLayout.draw(canvas)
        canvas.restore()

        canvas.save()
        canvas.translate(left, positions.bodyTopPx)
        bodyLayout.draw(canvas)
        canvas.restore()

        if (senderLayout != null && positions.senderTopPx != null) {
            canvas.save()
            canvas.translate(left, positions.senderTopPx)
            senderLayout.draw(canvas)
            canvas.restore()
        }

        val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
        val file = File(dir, "occasion_card.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری کارت مناسبت"))
    }.onFailure {
        Toast.makeText(context, "ساخت تصویر کارت ناموفق بود", Toast.LENGTH_SHORT).show()
    }
}
