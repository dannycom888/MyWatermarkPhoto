package com.dannycom888.mywatermarkphoto

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Lang { ZH, EN }

object DateTimeFmt {
    fun timeText(date: Date): String =
        SimpleDateFormat("HH:mm", Locale.US).format(date)

    /** zh: 2026.12.19 星期六 / en: 2026.12.19 Sat */
    fun dateText(date: Date, lang: Lang): String = when (lang) {
        Lang.ZH -> SimpleDateFormat("yyyy.MM.dd EEEE", Locale.CHINA).format(date)
        Lang.EN -> SimpleDateFormat("yyyy.MM.dd EEE", Locale.US).format(date)
    }

    fun fileName(date: Date): String =
        "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(date) + ".jpg"

    fun exifDateTime(date: Date): String =
        SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(date)
}
