package com.dannycom888.mywatermarkphoto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface

object WatermarkRenderer {
    const val BAR_COLOR = 0xFFFFB000.toInt()

    class PaintMeasurer : TextMeasurer {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        override fun width(text: String, fontSize: Float): Float {
            paint.textSize = fontSize
            return paint.measureText(text)
        }

        override fun ascent(fontSize: Float): Float {
            paint.textSize = fontSize
            return -paint.fontMetrics.ascent
        }

        override fun descent(fontSize: Float): Float {
            paint.textSize = fontSize
            return paint.fontMetrics.descent
        }
    }

    private val measurer = PaintMeasurer()

    fun drawWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        timeText: String,
        dateText: String,
        addressText: String,
        remarkText: String,
    ) {
        val layout = WatermarkLayout.layout(
            width, height, timeText, dateText, addressText, remarkText, measurer,
        )
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BAR_COLOR }
        canvas.drawRect(layout.barLeft, layout.barTop, layout.barLeft + layout.barWidth, layout.barBottom, barPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        for (line in layout.lines) {
            // Android stroke is centered on the glyph edge; double width so
            // the visible outer outline matches the approved sample.
            strokePaint.textSize = line.fontSize
            strokePaint.strokeWidth = line.fontSize * if (line.isTime) 0.09f else 0.11f
            canvas.drawText(line.text, line.x, line.baselineY, strokePaint)
            fillPaint.textSize = line.fontSize
            canvas.drawText(line.text, line.x, line.baselineY, fillPaint)
        }
    }

    /** Returns a new bitmap with the watermark burned in. Source is not modified. */
    fun burnInto(
        source: Bitmap,
        timeText: String,
        dateText: String,
        addressText: String,
        remarkText: String,
    ): Bitmap {
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        drawWatermark(
            canvas, out.width.toFloat(), out.height.toFloat(),
            timeText, dateText, addressText, remarkText,
        )
        return out
    }

    /** Scaled preview copy with watermark, for the review screen. */
    fun renderPreview(
        source: Bitmap,
        maxDim: Int,
        timeText: String,
        dateText: String,
        addressText: String,
        remarkText: String,
    ): Bitmap {
        val scale = maxDim.toFloat() / maxOf(source.width, source.height)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }
        val canvas = Canvas(scaled)
        drawWatermark(
            canvas, scaled.width.toFloat(), scaled.height.toFloat(),
            timeText, dateText, addressText, remarkText,
        )
        return scaled
    }
}
