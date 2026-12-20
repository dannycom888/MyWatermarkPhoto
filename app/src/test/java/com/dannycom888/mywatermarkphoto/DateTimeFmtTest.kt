package com.dannycom888.mywatermarkphoto

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateTimeFmtTest {
    private lateinit var previousZone: TimeZone

    @Before
    fun pinZone() {
        // DateTimeFmt formats in the device zone; pin the test JVM to the
        // same zone the fixture date is built in, wherever tests run.
        previousZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
    }

    @After
    fun restoreZone() {
        TimeZone.setDefault(previousZone)
    }

    private fun date20261219_2258() = Calendar.getInstance(TimeZone.getTimeZone("America/New_York")).apply {
        set(2026, Calendar.DECEMBER, 19, 22, 58, 5)
        set(Calendar.MILLISECOND, 0)
    }.time

    @Test
    fun timeText24h() {
        assertEquals("22:58", DateTimeFmt.timeText(date20261219_2258()))
    }

    @Test
    fun dateTextZh() {
        assertEquals("2026.12.19 星期六", DateTimeFmt.dateText(date20261219_2258(), Lang.ZH))
    }

    @Test
    fun dateTextEn() {
        assertEquals("2026.12.19 Sat", DateTimeFmt.dateText(date20261219_2258(), Lang.EN))
    }

    @Test
    fun fileNameFormat() {
        assertEquals("IMG_20261219_225805.jpg", DateTimeFmt.fileName(date20261219_2258()))
    }

    @Test
    fun exifDateTimeFormat() {
        assertEquals("2026:12:19 22:58:05", DateTimeFmt.exifDateTime(date20261219_2258()))
    }
}
