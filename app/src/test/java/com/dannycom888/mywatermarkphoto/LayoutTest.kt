package com.dannycom888.mywatermarkphoto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    /** Fake measurer: every char is 0.5×fontSize wide; ascent 0.8, descent 0.2. */
    private val fake = object : TextMeasurer {
        override fun width(text: String, fontSize: Float) = text.length * fontSize * 0.5f
        override fun ascent(fontSize: Float) = fontSize * 0.8f
        override fun descent(fontSize: Float) = fontSize * 0.2f
    }

    @Test
    fun wrapShortTextStaysOneLine() {
        val lines = WatermarkLayout.wrapText("155 E. 9th Ave", 10_000f, 100f, fake)
        assertEquals(listOf("155 E. 9th Ave"), lines)
    }

    @Test
    fun wrapBreaksOnWords() {
        // maxWidth 1000, fontSize 100 → 20 chars per line
        val lines = WatermarkLayout.wrapText("155 E. 9th Ave, Suite J Runnemede, NJ 08078", 1000f, 100f, fake)
        assertTrue(lines.size >= 2)
        assertTrue(lines.all { fake.width(it, 100f) <= 1000f })
        assertEquals("155 E. 9th Ave, Suite J Runnemede, NJ 08078", lines.joinToString(" "))
    }

    @Test
    fun wrapBreaksLongCjkTokenByChar() {
        val text = "这是一个没有空格的很长的中文地址文本用来测试换行"
        val lines = WatermarkLayout.wrapText(text, 500f, 100f, fake)
        assertTrue(lines.size >= 3)
        assertEquals(text, lines.joinToString(""))
    }

    @Test
    fun wrapEmptyIsEmpty() {
        assertEquals(emptyList<String>(), WatermarkLayout.wrapText("   ", 1000f, 100f, fake))
    }

    @Test
    fun layoutAnchorsBlockToBottomMargin() {
        val w = 4000f
        val h = 3000f
        val result = WatermarkLayout.layout(
            w, h, "22:58", "2026.12.19 星期六",
            "155 E. 9th Ave, Suite J Runnemede, NJ 08078", "GOFO", fake,
        )
        val margin = WatermarkLayout.MARGIN_FRAC * w
        // Bar bottom is the block bottom: H - margin.
        assertEquals(h - margin, result.barBottom, 0.5f)
        assertTrue(result.blockTop > 0f)
    }

    @Test
    fun layoutLineOrderAndRemarkLast() {
        val result = WatermarkLayout.layout(
            4000f, 3000f, "22:58", "2026.12.19 星期六",
            "155 E. 9th Ave", "GOFO", fake,
        )
        assertEquals("22:58", result.lines.first().text)
        assertTrue(result.lines.first().isTime)
        assertEquals("2026.12.19 星期六", result.lines[1].text)
        assertEquals("GOFO", result.lines.last().text)
    }

    @Test
    fun layoutOmitsBlankRemarkAndAddress() {
        val result = WatermarkLayout.layout(
            4000f, 3000f, "22:58", "2026.12.19 星期六", "", "  ", fake,
        )
        assertEquals(2, result.lines.size) // time + date only
    }

    @Test
    fun layoutBodyXIsRightOfBar() {
        val w = 4000f
        val result = WatermarkLayout.layout(w, 3000f, "22:58", "2026.12.19 星期六", "Addr", "", fake)
        val bodyLine = result.lines[1]
        assertTrue(bodyLine.x > result.barLeft + result.barWidth)
        assertEquals(WatermarkLayout.MARGIN_FRAC * w, result.barLeft, 0.5f)
        assertEquals(WatermarkLayout.MARGIN_FRAC * w, result.lines.first().x, 0.5f)
    }

    @Test
    fun layoutLongRemarkWrapsWithinRightMargin() {
        val w = 4000f
        val h = 3000f
        // Fake measurer: 0.5×size per char → 28 chars fit per remark line.
        val remark = "GOFO 12月20日出货三箱 已交司机 签收留档 单号IB091261020RS"
        val result = WatermarkLayout.layout(
            w, h, "22:58", "2026.12.19 星期六",
            "155 E. 9th Ave, Suite J Runnemede, NJ 08078", remark, fake,
        )
        val margin = WatermarkLayout.MARGIN_FRAC * w
        val remarkSize = WatermarkLayout.REMARK_SIZE_FRAC * w
        val remarkLines = result.lines.filter { it.fontSize == remarkSize }
        // The long remark must wrap (not run off the right edge), stay the
        // last lines, and keep the block anchored to the bottom margin.
        assertTrue(remarkLines.size >= 2)
        assertTrue(remarkLines.all { it.x + fake.width(it.text, remarkSize) <= w - margin + 0.5f })
        assertEquals(remark, remarkLines.joinToString(" ") { it.text })
        assertEquals(remarkLines.last().text, result.lines.last().text)
        assertEquals(h - margin, result.barBottom, 0.5f)
    }

    @Test
    fun layoutLongCjkRemarkWrapsByChar() {
        val w = 4000f
        val remark = "这是一个很长的中文备注用来验证不会冲出照片右边缘需要自动换行到第二行继续显示"
        val result = WatermarkLayout.layout(
            w, 3000f, "22:58", "2026.12.19 星期六", "155 E. 9th Ave", remark, fake,
        )
        val margin = WatermarkLayout.MARGIN_FRAC * w
        val remarkSize = WatermarkLayout.REMARK_SIZE_FRAC * w
        val remarkLines = result.lines.filter { it.fontSize == remarkSize }
        assertTrue(remarkLines.size >= 2)
        assertTrue(remarkLines.all { it.x + fake.width(it.text, remarkSize) <= w - margin + 0.5f })
        assertEquals(remark, remarkLines.joinToString("") { it.text })
    }

    @Test
    fun layoutFontSizesScaleWithWidth() {
        val small = WatermarkLayout.layout(1000f, 750f, "22:58", "d", "", "", fake)
        val big = WatermarkLayout.layout(4000f, 3000f, "22:58", "d", "", "", fake)
        assertEquals(4f, big.lines.first().fontSize / small.lines.first().fontSize, 0.01f)
    }
}
