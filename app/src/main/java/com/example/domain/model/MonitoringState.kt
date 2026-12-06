package com.example.domain.model

/**
 * Represents the local monitoring state of the companion app.
 */
sealed interface MonitoringState {
    data object Idle : MonitoringState
    data class Active(val startedAtEpochMillis: Long) : MonitoringState
    data class Error(val message: String) : MonitoringState
}
