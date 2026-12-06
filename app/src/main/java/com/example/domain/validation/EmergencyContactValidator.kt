package com.example.domain.validation

/**
 * Pure Kotlin validator for emergency contact name and phone number inputs.
 */
object EmergencyContactValidator {

    enum class NameError {
        EMPTY,
        TOO_SHORT
    }

    enum class PhoneError {
        EMPTY,
        INVALID_FORMAT
    }

    data class ValidationResult(
        val nameError: NameError? = null,
        val phoneError: PhoneError? = null,
        val normalizedName: String = "",
        val normalizedPhone: String = ""
    ) {
        val isValid: Boolean
            get() = nameError == null && phoneError == null
    }

    fun validate(name: String, phoneNumber: String): ValidationResult {
        val trimmedName = name.trim()
        val nameError = when {
            trimmedName.isEmpty() -> NameError.EMPTY
            trimmedName.length < 2 -> NameError.TOO_SHORT
            else -> null
        }

        val trimmedPhone = phoneNumber.trim()
        val normalizedPhone = normalizePhone(trimmedPhone)
        val phoneError = when {
            trimmedPhone.isEmpty() -> PhoneError.EMPTY
            !isValidPhone(trimmedPhone, normalizedPhone) -> PhoneError.INVALID_FORMAT
            else -> null
        }

        return ValidationResult(
            nameError = nameError,
            phoneError = phoneError,
            normalizedName = trimmedName,
            normalizedPhone = normalizedPhone
        )
    }

    private fun normalizePhone(raw: String): String {
        if (raw.isEmpty()) return ""
        val hasLeadingPlus = raw.startsWith("+")
        val digitsOnly = raw.filter { it.isDigit() }
        return if (hasLeadingPlus) "+$digitsOnly" else digitsOnly
    }

    private fun isValidPhone(raw: String, normalized: String): Boolean {
        val allowedChars = raw.all { it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')' }
        if (!allowedChars) return false
        if (raw.indexOf('+', startIndex = 1) != -1) return false

        val digitCount = normalized.count { it.isDigit() }
        return digitCount in 7..15
    }
}
