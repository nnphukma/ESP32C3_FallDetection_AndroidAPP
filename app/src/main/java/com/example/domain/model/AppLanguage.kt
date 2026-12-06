package com.example.domain.model

import java.util.Locale

/**
 * Supported application display languages.
 */
enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    VIETNAMESE("vi");

    companion object {
        fun fromTag(tag: String?): AppLanguage? {
            return entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) }
        }

        fun resolveFromDeviceLocale(locale: Locale): AppLanguage {
            return when (locale.language.lowercase(Locale.ROOT)) {
                "vi" -> VIETNAMESE
                "en" -> ENGLISH
                else -> ENGLISH
            }
        }
    }
}
