package com.calendarweather.app.cards

/**
 * Pure JVM layout specification and helper math for rendering Persian RTL
 * occasion cards at 1080x740 without clipping or overlapping blocks.
 */
data class CardLayoutSpec(
    val widthPx: Int = 1080,
    val heightPx: Int = 740,
    val horizontalPaddingPx: Int = 84,
    val verticalPaddingPx: Int = 64,
    val gapDateToTitlePx: Int = 28,
    val gapTitleToBodyPx: Int = 28,
    val gapBodyToSenderPx: Int = 32
) {
    val contentWidthPx: Int
        get() = (widthPx - horizontalPaddingPx * 2).coerceAtLeast(100)

    val contentHeightPx: Int
        get() = (heightPx - verticalPaddingPx * 2).coerceAtLeast(100)
}

data class CardBlockPositions(
    val dateTopPx: Float,
    val titleTopPx: Float,
    val bodyTopPx: Float,
    val senderTopPx: Float?,
    val fitsInsideBounds: Boolean
)

object OccasionCardLayout {

    const val RLM = "\u200F"

    /**
     * Wraps text with a leading Right-to-Left Mark so mixed Persian/Arabic/Latin
     * strings preserve RTL reading order inside StaticLayout.
     */
    fun normalizeRtlParagraph(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith(RLM)) trimmed else "$RLM$trimmed"
    }

    /**
     * Centers the stacked block heights vertically inside the card while clamping
     * to safe top padding so tall Persian paragraphs with diacritics never clip off top.
     */
    fun computeBlockPositions(
        spec: CardLayoutSpec,
        dateHeightPx: Int,
        titleHeightPx: Int,
        bodyHeightPx: Int,
        senderHeightPx: Int
    ): CardBlockPositions {
        val hasSender = senderHeightPx > 0
        val totalHeight = dateHeightPx +
            spec.gapDateToTitlePx +
            titleHeightPx +
            spec.gapTitleToBodyPx +
            bodyHeightPx +
            if (hasSender) spec.gapBodyToSenderPx + senderHeightPx else 0

        val startTop = (spec.heightPx - totalHeight) / 2f
        val safeStart = startTop.coerceAtLeast(spec.verticalPaddingPx.toFloat())

        val titleTop = safeStart + dateHeightPx + spec.gapDateToTitlePx
        val bodyTop = titleTop + titleHeightPx + spec.gapTitleToBodyPx
        val senderTop = if (hasSender) bodyTop + bodyHeightPx + spec.gapBodyToSenderPx else null
        val fits = totalHeight <= spec.contentHeightPx

        return CardBlockPositions(
            dateTopPx = safeStart,
            titleTopPx = titleTop,
            bodyTopPx = bodyTop,
            senderTopPx = senderTop,
            fitsInsideBounds = fits
        )
    }

    /**
     * Reduces body/title font scale slightly when text is long so Persian copy
     * fits inside the fixed 1080x740 canvas without truncation.
     */
    fun adaptiveBodyTextSizePx(messageLength: Int): Float = when {
        messageLength > 140 -> 32f
        messageLength > 95 -> 36f
        else -> 42f
    }

    fun adaptiveTitleTextSizePx(titleLength: Int): Float = when {
        titleLength > 42 -> 48f
        titleLength > 26 -> 56f
        else -> 64f
    }
}
