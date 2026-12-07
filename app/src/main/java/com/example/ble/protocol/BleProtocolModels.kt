package com.example.ble.protocol

/**
 * Firmware fall detection FSM state matching `FallState` in `fall_detector.h`.
 */
enum class FallState(val code: Int) {
    CALIBRATING(0),
    NORMAL_MONITOR(1),
    EVENT_CANDIDATE(2),
    POSTURE_VERIFY(3),
    INACTIVITY_VERIFY(4),
    ALARM_COUNTDOWN(5),
    FALL_CONFIRMED(6),
    MANUAL_SOS(7),
    UNKNOWN(-1);

    companion object {
        fun fromCode(code: Int): FallState =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

/**
 * Firmware fall detection event matching `FallEventType` in `fall_detector.h`.
 * Distinct from Android's local [com.example.domain.model.EmergencyEventType].
 */
enum class FallEventType(val code: Int) {
    NONE(0),
    BASELINE_READY(1),
    BTN_SOS_PRESSED(2),
    BTN_CANCEL_PRESSED(3),
    CANDIDATE_STARTED(4),
    POSTURE_CONFIRMED(5),
    COUNTDOWN_STARTED(6),
    FALL_DETECTED(7),
    MANUAL_SOS_TRIGGERED(8),
    ALERT_CANCELLED(9),
    CANDIDATE_REJECTED(10),
    UNKNOWN(-1);

    companion object {
        fun fromCode(code: Int): FallEventType =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

/**
 * Decoded bit-field flags from Protocol V2 payload byte 39.
 */
data class BleTelemetryFlags(
    val postureValid: Boolean,
    val freeFallCondition: Boolean,
    val freeFallTrigger: Boolean,
    val impactTrigger: Boolean,
    val rotationTrigger: Boolean,
    val postureCondition: Boolean,
    val postureConfirmed: Boolean,
    val stillnessCondition: Boolean,
    val rawByte: Int
) {
    companion object {
        fun fromByte(raw: Int): BleTelemetryFlags {
            val masked = raw and 0xFF
            return BleTelemetryFlags(
                postureValid = (masked and (1 shl 0)) != 0,
                freeFallCondition = (masked and (1 shl 1)) != 0,
                freeFallTrigger = (masked and (1 shl 2)) != 0,
                impactTrigger = (masked and (1 shl 3)) != 0,
                rotationTrigger = (masked and (1 shl 4)) != 0,
                postureCondition = (masked and (1 shl 5)) != 0,
                postureConfirmed = (masked and (1 shl 6)) != 0,
                stillnessCondition = (masked and (1 shl 7)) != 0,
                rawByte = masked
            )
        }
    }
}

/**
 * MPU6050 sensor values decoded from signed 16-bit fixed-point fields.
 */
data class BleSensorData(
    val accelXRawG: Float,
    val accelYRawG: Float,
    val accelZRawG: Float,
    val gyroXRawDps: Float,
    val gyroYRawDps: Float,
    val gyroZRawDps: Float,
    val accelXG: Float,
    val accelYG: Float,
    val accelZG: Float,
    val gyroXDps: Float,
    val gyroYDps: Float,
    val gyroZDps: Float,
    val accelMagnitudeRawG: Float,
    val gyroMagnitudeRawDps: Float,
    val postureAngleDeg: Float
)

/**
 * Fall detection FSM telemetry snapshot decoded from Protocol V2.
 */
data class BleFallStatus(
    val state: FallState,
    val rawStateCode: Int,
    val event: FallEventType,
    val rawEventCode: Int,
    val flags: BleTelemetryFlags,
    val stateElapsedMs: Long,
    val postureElapsedMs: Long,
    val stillnessElapsedMs: Long,
    val countdownRemainingMs: Long
)

/**
 * Battery telemetry decoded from Protocol V2 (millivolts + percentage).
 */
data class BleBatteryStatus(
    val voltageMv: Int,
    val percent: Int
) {
    val voltageVolts: Float
        get() = voltageMv / 1000f
}

/**
 * Complete decoded Protocol V2 telemetry sample from the ESP32-C3 wearable.
 */
data class BleTelemetry(
    val protocolVersion: Int,
    val sequence: Long,
    val timestampMs: Long,
    val sensorData: BleSensorData,
    val fallStatus: BleFallStatus,
    val droppedPackets: Long,
    val batteryStatus: BleBatteryStatus,
    val receivedAtEpochMillis: Long
)

/**
 * Cumulative BLE frame and packet reception counters.
 */
data class BlePacketStats(
    val validPackets: Long = 0L,
    val crcErrors: Long = 0L,
    val malformedFrames: Long = 0L,
    val firmwareDroppedPackets: Long = 0L,
    val incompleteFramesDiscarded: Long = 0L,
    val duplicateFragments: Long = 0L
)
