package com.example.ble

import com.example.domain.model.BleConnectionState
import com.example.domain.model.EmergencyEventType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * Contract for BLE communication with the ESP32-C3 wearable fall detection device.
 * GATT UUIDs, device discovery filters, and packet parsing will be added in the BLE milestone.
 */
interface BleWearableClient {
    val connectionState: StateFlow<BleConnectionState>
    val incomingEvents: Flow<EmergencyEventType>

    suspend fun connect()
    suspend fun disconnect()
}
