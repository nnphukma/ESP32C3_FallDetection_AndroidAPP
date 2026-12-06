package com.example.domain.model

/**
 * Locally configured primary emergency contact for fall and SOS alerts.
 */
data class EmergencyContact(
    val name: String,
    val phoneNumber: String,
    val updatedAtEpochMillis: Long
)
