package com.example.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ble.protocol.BlePacketStats
import com.example.ble.protocol.BleTelemetry
import com.example.ble.protocol.FallEventType
import com.example.ble.protocol.FallState
import com.example.domain.model.BleConnectionState
import com.example.ui.components.SafetySurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.safetyColors
import java.util.Locale

@Composable
internal fun LiveTelemetryCard(
    bleState: BleConnectionState,
    telemetry: BleTelemetry?,
    packetStats: BlePacketStats,
    modifier: Modifier = Modifier
) {
    val safetyColors = MaterialTheme.safetyColors
    val isConnected = bleState is BleConnectionState.Connected

    SafetySurfaceCard(modifier = modifier.testTag("ble_telemetry_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_telemetry_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (telemetry != null) {
                StatusPill(
                    label = "#${telemetry.sequence}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = Icons.Filled.Sensors,
                    modifier = Modifier.testTag("telemetry_sequence_pill")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        if (telemetry == null) {
            TelemetryWaitingState(
                isConnected = isConnected,
                packetStats = packetStats
            )
        } else {
            val fallStatus = telemetry.fallStatus
            val sensors = telemetry.sensorData
            val battery = telemetry.batteryStatus

            // 1. Fall Detection FSM section
            TelemetrySectionHeader(text = stringResource(R.string.home_telemetry_fsm_section))
            Spacer(modifier = Modifier.height(8.dp))

            val (stateContainer, stateContent, stateIcon) = when (fallStatus.state) {
                FallState.NORMAL_MONITOR -> Triple(
                    safetyColors.connectedGreenContainer,
                    safetyColors.onConnectedGreenContainer,
                    Icons.Filled.CheckCircle
                )
                FallState.ALARM_COUNTDOWN,
                FallState.FALL_CONFIRMED,
                FallState.MANUAL_SOS -> Triple(
                    safetyColors.emergencyRedContainer,
                    safetyColors.onEmergencyRedContainer,
                    if (fallStatus.state == FallState.MANUAL_SOS) Icons.Filled.Sos else Icons.Filled.Warning
                )
                else -> Triple(
                    safetyColors.warningOrangeContainer,
                    safetyColors.onWarningOrangeContainer,
                    Icons.Filled.Sensors
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_telemetry_state_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    StatusPill(
                        label = fallStateLabel(fallStatus.state, fallStatus.rawStateCode),
                        containerColor = stateContainer,
                        contentColor = stateContent,
                        icon = stateIcon,
                        modifier = Modifier.testTag("telemetry_fall_state")
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_telemetry_event_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val isEmergencyEvent = fallStatus.event == FallEventType.FALL_DETECTED ||
                        fallStatus.event == FallEventType.MANUAL_SOS_TRIGGERED
                    StatusPill(
                        label = fallEventLabel(fallStatus.event, fallStatus.rawEventCode),
                        containerColor = if (isEmergencyEvent) {
                            safetyColors.emergencyRed
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (isEmergencyEvent) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.testTag("telemetry_fall_event")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_posture_angle_label),
                    value = String.format(Locale.US, "%.2f°", sensors.postureAngleDeg),
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_countdown_label),
                    value = String.format(Locale.US, "%.1f s", fallStatus.countdownRemainingMs / 1000f),
                    highlightEmergency = fallStatus.countdownRemainingMs > 0L,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // 2. Battery & Stream diagnostics section
            TelemetrySectionHeader(text = stringResource(R.string.home_telemetry_battery_section))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_battery_percent_label),
                    value = "${battery.percent}%",
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_battery_voltage_label),
                    value = String.format(Locale.US, "%.2f V (%d mV)", battery.voltageVolts, battery.voltageMv),
                    modifier = Modifier.weight(1.4f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_sequence_label),
                    value = telemetry.sequence.toString(),
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_dropped_label),
                    value = telemetry.droppedPackets.toString(),
                    highlightEmergency = telemetry.droppedPackets > 0L,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // 3. MPU6050 Sensors section
            TelemetrySectionHeader(text = stringResource(R.string.home_telemetry_sensors_section))
            Spacer(modifier = Modifier.height(8.dp))

            TelemetryVectorRow(
                label = stringResource(R.string.home_telemetry_accel_xyz_label),
                value = String.format(
                    Locale.US,
                    "X: %+.3f  Y: %+.3f  Z: %+.3f g",
                    sensors.accelXG,
                    sensors.accelYG,
                    sensors.accelZG
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            TelemetryVectorRow(
                label = stringResource(R.string.home_telemetry_gyro_xyz_label),
                value = String.format(
                    Locale.US,
                    "X: %+.1f  Y: %+.1f  Z: %+.1f °/s",
                    sensors.gyroXDps,
                    sensors.gyroYDps,
                    sensors.gyroZDps
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_accel_mag_label),
                    value = String.format(Locale.US, "%.3f g", sensors.accelMagnitudeRawG),
                    modifier = Modifier.weight(1f)
                )
                TelemetryMetricTile(
                    label = stringResource(R.string.home_telemetry_gyro_mag_label),
                    value = String.format(Locale.US, "%.1f °/s", sensors.gyroMagnitudeRawDps),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(
                    R.string.home_telemetry_packet_counters,
                    packetStats.validPackets,
                    packetStats.crcErrors,
                    packetStats.malformedFrames
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("telemetry_packet_counters")
            )
        }
    }
}

@Composable
private fun TelemetryWaitingState(
    isConnected: Boolean,
    packetStats: BlePacketStats
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isConnected) Icons.Filled.Sensors else Icons.Filled.BatteryChargingFull,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isConnected) {
                        stringResource(R.string.home_telemetry_waiting_packets_title)
                    } else {
                        stringResource(R.string.home_telemetry_waiting_disconnected_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("telemetry_waiting_title")
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isConnected) {
                        stringResource(R.string.home_telemetry_waiting_packets_desc)
                    } else {
                        stringResource(R.string.home_telemetry_waiting_disconnected_desc)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (packetStats.crcErrors > 0L || packetStats.malformedFrames > 0L) {
            Text(
                text = stringResource(
                    R.string.home_telemetry_packet_counters,
                    packetStats.validPackets,
                    packetStats.crcErrors,
                    packetStats.malformedFrames
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.safetyColors.warningOrange
            )
        }
    }
}

@Composable
private fun TelemetrySectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun TelemetryMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightEmergency: Boolean = false
) {
    val safetyColors = MaterialTheme.safetyColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlightEmergency) {
            safetyColors.emergencyRedContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        }
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightEmergency) {
                    safetyColors.onEmergencyRedContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                color = if (highlightEmergency) {
                    safetyColors.onEmergencyRedContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun TelemetryVectorRow(
    label: String,
    value: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun fallStateLabel(state: FallState, rawCode: Int): String = when (state) {
    FallState.CALIBRATING -> stringResource(R.string.fall_state_calibrating)
    FallState.NORMAL_MONITOR -> stringResource(R.string.fall_state_normal_monitor)
    FallState.EVENT_CANDIDATE -> stringResource(R.string.fall_state_event_candidate)
    FallState.POSTURE_VERIFY -> stringResource(R.string.fall_state_posture_verify)
    FallState.INACTIVITY_VERIFY -> stringResource(R.string.fall_state_inactivity_verify)
    FallState.ALARM_COUNTDOWN -> stringResource(R.string.fall_state_alarm_countdown)
    FallState.FALL_CONFIRMED -> stringResource(R.string.fall_state_fall_confirmed)
    FallState.MANUAL_SOS -> stringResource(R.string.fall_state_manual_sos)
    FallState.UNKNOWN -> stringResource(R.string.fall_state_unknown, rawCode)
}

@Composable
private fun fallEventLabel(event: FallEventType, rawCode: Int): String = when (event) {
    FallEventType.NONE -> stringResource(R.string.fall_event_none)
    FallEventType.BASELINE_READY -> stringResource(R.string.fall_event_baseline_ready)
    FallEventType.BTN_SOS_PRESSED -> stringResource(R.string.fall_event_btn_sos_pressed)
    FallEventType.BTN_CANCEL_PRESSED -> stringResource(R.string.fall_event_btn_cancel_pressed)
    FallEventType.CANDIDATE_STARTED -> stringResource(R.string.fall_event_candidate_started)
    FallEventType.POSTURE_CONFIRMED -> stringResource(R.string.fall_event_posture_confirmed)
    FallEventType.COUNTDOWN_STARTED -> stringResource(R.string.fall_event_countdown_started)
    FallEventType.FALL_DETECTED -> stringResource(R.string.fall_event_fall_detected)
    FallEventType.MANUAL_SOS_TRIGGERED -> stringResource(R.string.fall_event_manual_sos_triggered)
    FallEventType.ALERT_CANCELLED -> stringResource(R.string.fall_event_alert_cancelled)
    FallEventType.CANDIDATE_REJECTED -> stringResource(R.string.fall_event_candidate_rejected)
    FallEventType.UNKNOWN -> stringResource(R.string.fall_event_unknown, rawCode)
}
