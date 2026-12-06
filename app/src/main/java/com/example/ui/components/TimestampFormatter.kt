package com.example.ui.components

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimestampFormatter {
    private val formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd, yyyy • HH:mm:ss", Locale.getDefault())

    fun format(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(formatter)
    }
}
