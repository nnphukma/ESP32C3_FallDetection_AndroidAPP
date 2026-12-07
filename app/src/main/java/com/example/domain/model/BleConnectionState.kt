package com.example.domain.model

/**
 * Structured error causes for BLE scanning, GATT connection, and notification setup.
 */
enum class BleErrorReason {
    BLE_UNSUPPORTED,
    BLUETOOTH_DISABLED,
    MISSING_PERMISSIONS,
    DEVICE_NOT_FOUND,
    SCAN_FAILED,
    CONNECTION_FAILED,
    SERVICE_DISCOVERY_FAILED,
    CHARACTERISTIC_NOT_FOUND,
    NOTIFICATION_SUBSCRIPTION_FAILED
}

/**
 * Summary of a matching ESP32-C3 wearable discovered during a BLE scan.
 */
data class BleDiscoveredDevice(
    val name: String,
    val address: String,
    val rssi: Int
)

/**
 * BLE scan lifecycle state exposed to the UI.
 */
sealed interface BleScanState {
    data object Idle : BleScanState
    data object Scanning : BleScanState
    data class DeviceFound(val device: BleDiscoveredDevice) : BleScanState
    data class Failed(
        val reason: BleErrorReason,
        val detail: String? = null
    ) : BleScanState
}

/**
 * Represents the BLE connection lifecycle between the phone and the ESP32-C3 wearable.
 * Transitions to [Connected] only after GATT service discovery and CCCD notification
 * subscription have succeeded.
 */
sealed interface BleConnectionState {
    data object Disconnected : BleConnectionState
    data object Scanning : BleConnectionState
    data object Connecting : BleConnectionState
    data class DiscoveringServices(val deviceName: String) : BleConnectionState
    data class SubscribingNotifications(val deviceName: String) : BleConnectionState
    data class Connected(
        val deviceName: String,
        val deviceAddress: String = "",
        val negotiatedMtu: Int = 23
    ) : BleConnectionState
    data class Error(
        val reason: BleErrorReason,
        val detail: String? = null
    ) : BleConnectionState
    data class Unavailable(val reason: String? = null) : BleConnectionState
}
