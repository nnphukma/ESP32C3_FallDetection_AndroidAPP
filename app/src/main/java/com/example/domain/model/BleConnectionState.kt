package com.example.domain.model

/**
 * Represents the BLE connection lifecycle between the phone and the ESP32-C3 wearable.
 * Milestone 1 remains in [Disconnected] until BLE scanning/GATT is implemented.
 */
sealed interface BleConnectionState {
    data object Disconnected : BleConnectionState
    data object Connecting : BleConnectionState
    data class Connected(val deviceName: String) : BleConnectionState
    data class Unavailable(val reason: String? = null) : BleConnectionState
}
