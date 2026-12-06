package com.example.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimestampFormatter {
    fun format(epochMillis: Long, locale: Locale = Locale.getDefault()): String {
        if (epochMillis <= 0L) return "—"
        val pattern = if (locale.language.equals("vi", ignoreCase = true)) {
            "dd/MM/yyyy • HH:mm:ss"
        } else {
            "MMM dd, yyyy • HH:mm:ss"
        }
        val formatter = DateTimeFormatter.ofPattern(pattern, locale)
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
}
