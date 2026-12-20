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
    const val TIME_SIZE_FRAC = 0.066f
    const val BODY_SIZE_FRAC = 0.0305f
    const val BAR_WIDTH_FRAC = 0.0042f
    const val BAR_GAP_FRAC = 0.014f
    const val ADDRESS_MAX_WIDTH_FRAC = 0.58f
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

        val bodyLines = mutableListOf<String>()
        bodyLines += dateText
        bodyLines += wrapText(addressText, ADDRESS_MAX_WIDTH_FRAC * imageW, bodySize, measurer)
        if (remarkText.isNotBlank()) bodyLines += remarkText.trim()

        val timeH = measurer.ascent(timeSize) + measurer.descent(timeSize)
        val bodyH = measurer.ascent(bodySize) + measurer.descent(bodySize)
        val timeGap = TIME_GAP_FRAC * bodySize
        val bodyGap = BODY_GAP_FRAC * bodySize
        val bodyStep = bodyH + bodyGap

        val blockH = timeH + timeGap + bodyLines.size * bodyH + (bodyLines.size - 1) * bodyGap
        val blockTop = imageH - margin - blockH
        val bodyTop = blockTop + timeH + timeGap
        val barBottom = bodyTop + bodyLines.size * bodyH + (bodyLines.size - 1) * bodyGap

        val lines = mutableListOf<PlacedLine>()
        lines += PlacedLine(
            text = timeText,
            x = margin,
            baselineY = blockTop + measurer.ascent(timeSize),
            fontSize = timeSize,
            isTime = true,
        )
        bodyLines.forEachIndexed { i, text ->
            lines += PlacedLine(
                text = text,
                x = bodyX,
                baselineY = bodyTop + measurer.ascent(bodySize) + i * bodyStep,
                fontSize = bodySize,
                isTime = false,
            )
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
