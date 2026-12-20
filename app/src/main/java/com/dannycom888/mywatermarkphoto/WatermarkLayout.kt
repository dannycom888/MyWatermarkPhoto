package com.dannycom888.mywatermarkphoto

/**
 * Pure watermark layout calculator. All metrics are fractions of the image
 * width, matching the user-approved sample rendering:
 * bottom-left block = big time, yellow side bar, date+weekday, wrapped
 * address, remark last line. Text is bold white with a black outline
 * (outline applied by the renderer; layout only positions lines).
 */
interface TextMeasurer {
    fun width(text: String, fontSize: Float): Float
    /** Positive distance from baseline up to the top of the text. */
    fun ascent(fontSize: Float): Float
    /** Positive distance from baseline down to the bottom of the text. */
    fun descent(fontSize: Float): Float
}

data class PlacedLine(
    val text: String,
    val x: Float,
    val baselineY: Float,
    val fontSize: Float,
    val isTime: Boolean,
)

data class WatermarkLayoutResult(
    val lines: List<PlacedLine>,
    val barLeft: Float,
    val barTop: Float,
    val barWidth: Float,
    val barBottom: Float,
    val blockTop: Float,
)

object WatermarkLayout {
    const val MARGIN_FRAC = 0.028f
    // Font sizes enlarged ~40% at the user's request (2026-12-20, picked from
    // rendered previews); address wrap widened so the warehouse address
    // breaks into two balanced lines instead of orphaning the ZIP.
    const val TIME_SIZE_FRAC = 0.092f
    const val BODY_SIZE_FRAC = 0.043f
    // Remark (last line) set ~50% larger than body at the user's request
    // (2026-12-20, picked from rendered previews).
    const val REMARK_SIZE_FRAC = 0.064f
    const val BAR_WIDTH_FRAC = 0.0058f
    const val BAR_GAP_FRAC = 0.014f
    const val ADDRESS_MAX_WIDTH_FRAC = 0.68f
    const val TIME_GAP_FRAC = 0.55f   // × body font size
    const val BODY_GAP_FRAC = 0.30f   // × body font size

    /**
     * Word-wrap [text] to [maxWidth]. Latin text wraps on spaces; a token
     * wider than the limit (e.g. CJK without spaces) is broken by character.
     */
    fun wrapText(text: String, maxWidth: Float, fontSize: Float, measurer: TextMeasurer): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = ""
        fun fits(s: String) = measurer.width(s, fontSize) <= maxWidth
        fun pushCurrent() {
            if (current.isNotEmpty()) {
                lines += current
                current = ""
            }
        }
        for (token in trimmed.split(Regex("\\s+"))) {
            val candidate = if (current.isEmpty()) token else "$current $token"
            if (fits(candidate)) {
                current = candidate
                continue
            }
            pushCurrent()
            if (fits(token)) {
                current = token
            } else {
                // Break the long token by character.
                var chunk = ""
                for (ch in token) {
                    if (fits(chunk + ch)) {
                        chunk += ch
                    } else {
                        if (chunk.isNotEmpty()) lines += chunk
                        chunk = ch.toString()
                    }
                }
                current = chunk
            }
        }
        pushCurrent()
        return lines
    }

    fun layout(
        imageW: Float,
        imageH: Float,
        timeText: String,
        dateText: String,
        addressText: String,
        remarkText: String,
        measurer: TextMeasurer,
    ): WatermarkLayoutResult {
        val margin = MARGIN_FRAC * imageW
        val timeSize = TIME_SIZE_FRAC * imageW
        val bodySize = BODY_SIZE_FRAC * imageW
        val barWidth = BAR_WIDTH_FRAC * imageW
        val bodyX = margin + barWidth + BAR_GAP_FRAC * imageW

        // Body lines carry their own font size: date/address at bodySize,
        // the remark (last line) larger.
        val sizedLines = mutableListOf<Pair<String, Float>>()
        sizedLines += dateText to bodySize
        wrapText(addressText, ADDRESS_MAX_WIDTH_FRAC * imageW, bodySize, measurer)
            .forEach { sizedLines += it to bodySize }
        // The remark wraps like the address (to the right margin) so a long
        // remark can never run off the right edge and be silently clipped
        // in the burned-in photo. Short remarks (GOFO/UPS/USPS) stay one line.
        val remarkSize = REMARK_SIZE_FRAC * imageW
        wrapText(remarkText, imageW - bodyX - margin, remarkSize, measurer)
            .forEach { sizedLines += it to remarkSize }

        val timeH = measurer.ascent(timeSize) + measurer.descent(timeSize)
        val timeGap = TIME_GAP_FRAC * bodySize
        val bodyGap = BODY_GAP_FRAC * bodySize
        val lineHeights = sizedLines.map { measurer.ascent(it.second) + measurer.descent(it.second) }
        val bodyBlockH = lineHeights.sum() + (sizedLines.size - 1) * bodyGap

        val blockH = timeH + timeGap + bodyBlockH
        val blockTop = imageH - margin - blockH
        val bodyTop = blockTop + timeH + timeGap
        val barBottom = bodyTop + bodyBlockH

        val lines = mutableListOf<PlacedLine>()
        lines += PlacedLine(
            text = timeText,
            x = margin,
            baselineY = blockTop + measurer.ascent(timeSize),
            fontSize = timeSize,
            isTime = true,
        )
        var cursorTop = bodyTop
        sizedLines.forEachIndexed { i, (text, size) ->
            lines += PlacedLine(
                text = text,
                x = bodyX,
                baselineY = cursorTop + measurer.ascent(size),
                fontSize = size,
                isTime = false,
            )
            cursorTop += lineHeights[i] + bodyGap
        }

        return WatermarkLayoutResult(
            lines = lines,
            barLeft = margin,
            barTop = bodyTop,
            barWidth = barWidth,
            barBottom = barBottom,
            blockTop = blockTop,
        )
    }
}
