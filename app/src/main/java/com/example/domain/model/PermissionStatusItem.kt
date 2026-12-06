package com.example.domain.model

/**
 * Categories of system permissions required across the companion app's features.
 */
enum class AppPermissionType {
    BLUETOOTH,
    LOCATION,
    NOTIFICATIONS,
    SMS
}

/**
 * Live diagnostic status for a single permission category on the Settings screen.
 */
data class PermissionStatusItem(
    val type: AppPermissionType,
    val isGranted: Boolean,
    val detailText: String
)
