package com.example.monitoring

import com.example.domain.model.MonitoringState
import kotlinx.coroutines.flow.StateFlow

/**
 * Coordinates the active monitoring lifecycle (future Android Foreground Service + BLE observer).
 */
interface MonitoringController {
    val monitoringState: StateFlow<MonitoringState>

    suspend fun startMonitoring()
    suspend fun stopMonitoring()
}
