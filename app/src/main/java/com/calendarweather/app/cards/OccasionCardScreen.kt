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
import android.text.TextPaint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.calendarweather.app.calendar.PersianDate
import com.calendarweather.app.premium.PremiumFeature
import com.calendarweather.app.premium.PremiumLockOverlay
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
 * Uses in-memory Bitmap + Canvas + FileProvider + ACTION_SEND with zero storage permissions.
 */
@Composable
fun OccasionCardScreen(
    premiumManager: PremiumManager,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val unlocked = premiumManager.isFeatureUnlocked(PremiumFeature.OCCASION_CARDS)
    val todayJalali = remember { PersianDate.jdnToJalali(PersianDate.todayJdn()) }

    var templateIndex by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("مناسبت مبارک") }
    var message by remember { mutableStateOf("با آرزوی سلامتی، آرامش و روزهایی پر از خیر و برکت") }
    var sender by remember { mutableStateOf("تقویم و آب‌وهوا") }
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

        if (!unlocked) {
            PremiumLockOverlay(
                feature = PremiumFeature.OCCASION_CARDS,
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

        if (unlocked) {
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
                    shareCardBitmap(
                        context = context,
                        template = template,
                        dateText = PersianDate.faJalali(todayJalali),
                        title = title,
                        message = message,
                        sender = sender
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("share_occasion_card_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("اشتراک‌گذاری تصویر کارت")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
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
        val width = 1080
        val height = 740
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                template.startColor.toArgb(), template.endColor.toArgb(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 48f, 48f, bgPaint)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.toArgb()
            textSize = 64f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.toArgb()
            textSize = 42f
        }
        val datePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = template.textColor.copy(alpha = 0.85f).toArgb()
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }

        canvas.drawText(dateText, width / 2f, 150f, datePaint)

        val titleLayout = StaticLayout.Builder
            .obtain(title, 0, title.length, titlePaint, width - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(80f, 220f)
        titleLayout.draw(canvas)
        canvas.restore()

        val msgLayout = StaticLayout.Builder
            .obtain(message, 0, message.length, bodyPaint, width - 180)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .build()
        canvas.save()
        canvas.translate(90f, 380f)
        msgLayout.draw(canvas)
        canvas.restore()

        if (sender.isNotBlank()) {
            canvas.drawText("از طرف: $sender", width / 2f, height - 90f, datePaint)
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
