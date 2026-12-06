package com.example.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.BleConnectionState
import com.example.domain.model.EmergencyEvent
import com.example.domain.model.EmergencyEventType
import com.example.domain.model.GpsAvailabilityStatus
import com.example.domain.model.MonitoringState
import com.example.domain.model.SmsDeliveryStatus
import com.example.ui.components.SafetySurfaceCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TimestampFormatter
import com.example.ui.theme.safetyColors

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToContacts: () -> Unit,
    onNavigateToHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HeroBannerCard(
                hasContact = uiState.emergencyContact != null,
                onContactBadgeClick = onNavigateToContacts
            )
        }

        if (uiState.emergencyContact == null) {
            item {
                MissingContactWarningCard(onClick = onNavigateToContacts)
            }
        }

        item {
            BleConnectionCard(bleState = uiState.bleConnectionState)
        }

        item {
            MonitoringStatusCard(
                monitoringState = uiState.monitoringState,
                onStartMonitoring = viewModel::startMonitoring,
                onStopMonitoring = viewModel::stopMonitoring
            )
        }

        item {
            LastEmergencyEventCard(
                latestEvent = uiState.latestEvent,
                onOpenHistory = onNavigateToHistory
            )
        }
    }
}

@Composable
private fun HeroBannerCard(
    hasContact: Boolean,
    onContactBadgeClick: () -> Unit
) {
    val safetyColors = MaterialTheme.safetyColors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = safetyColors.navyHeroContainer
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle geometric pulse arcs for depth without clutter
            Canvas(modifier = Modifier.matchParentSize()) {
                val arcColor = Color.White.copy(alpha = 0.06f)
                val center = Offset(size.width * 0.88f, size.height * 0.28f)
                drawCircle(
                    color = arcColor,
                    radius = size.minDimension * 0.55f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = arcColor,
                    radius = size.minDimension * 0.85f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = stringResource(R.string.app_name),
                                tint = safetyColors.onNavyHeroContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            color = safetyColors.onNavyHeroContainer
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = safetyColors.onNavyHeroContainer.copy(alpha = 0.8f)
                        )
                    }
                }

                Surface(
                    onClick = onContactBadgeClick,
                    shape = RoundedCornerShape(50),
                    color = if (hasContact) {
                        safetyColors.connectedGreenContainer
                    } else {
                        safetyColors.warningOrangeContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (hasContact) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (hasContact) {
                                safetyColors.connectedGreen
                            } else {
                                safetyColors.warningOrange
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasContact) {
                                stringResource(R.string.home_contact_configured_badge)
                            } else {
                                stringResource(R.string.home_contact_warning_title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasContact) {
                                safetyColors.onConnectedGreenContainer
                            } else {
                                safetyColors.onWarningOrangeContainer
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingContactWarningCard(onClick: () -> Unit) {
    val safetyColors = MaterialTheme.safetyColors
    SafetySurfaceCard(
        containerColor = safetyColors.warningOrangeContainer,
        borderColor = safetyColors.warningOrange.copy(alpha = 0.45f),
        onClick = onClick,
        modifier = Modifier.testTag("missing_contact_warning_card")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = stringResource(R.string.home_contact_warning_title),
                tint = safetyColors.warningOrange,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_contact_warning_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = safetyColors.onWarningOrangeContainer
                )
                Text(
                    text = stringResource(R.string.home_contact_warning_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = safetyColors.onWarningOrangeContainer
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.nav_contacts),
                tint = safetyColors.onWarningOrangeContainer
            )
        }
    }
}

@Composable
private fun BleConnectionCard(bleState: BleConnectionState) {
    val safetyColors = MaterialTheme.safetyColors
    val isConnected = bleState is BleConnectionState.Connected

    val statusLabel = when (bleState) {
        is BleConnectionState.Connected -> stringResource(R.string.home_ble_status_connected)
        is BleConnectionState.Connecting -> stringResource(R.string.home_ble_status_connecting)
        is BleConnectionState.Disconnected -> stringResource(R.string.home_ble_status_disconnected)
        is BleConnectionState.Unavailable -> stringResource(R.string.home_ble_status_unavailable)
    }

    val deviceName = when (bleState) {
        is BleConnectionState.Connected -> bleState.deviceName
        else -> stringResource(R.string.home_device_name_unpaired)
    }

    val pillContainer = if (isConnected) {
        safetyColors.connectedGreenContainer
    } else {
        safetyColors.warningOrangeContainer
    }
    val pillContent = if (isConnected) {
        safetyColors.onConnectedGreenContainer
    } else {
        safetyColors.onWarningOrangeContainer
    }
    val statusIcon = if (isConnected) {
        Icons.Filled.BluetoothConnected
    } else {
        Icons.Filled.BluetoothDisabled
    }

    SafetySurfaceCard(modifier = Modifier.testTag("ble_connection_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_ble_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            StatusPill(
                label = statusLabel,
                containerColor = pillContainer,
                contentColor = pillContent,
                icon = statusIcon,
                modifier = Modifier.testTag("ble_status_pill")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_device_name_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = deviceName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("connected_device_name")
                )
            }
        }
    }
}

@Composable
private fun MonitoringStatusCard(
    monitoringState: MonitoringState,
    onStartMonitoring: () -> Unit,
    onStopMonitoring: () -> Unit
) {
    val safetyColors = MaterialTheme.safetyColors
    val isActive = monitoringState is MonitoringState.Active

    SafetySurfaceCard(modifier = Modifier.testTag("monitoring_status_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_monitoring_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            AnimatedContent(targetState = isActive, label = "monitoring_pill") { active ->
                if (active) {
                    StatusPill(
                        label = stringResource(R.string.home_monitoring_active),
                        containerColor = safetyColors.connectedGreenContainer,
                        contentColor = safetyColors.onConnectedGreenContainer,
                        icon = Icons.Outlined.Sensors,
                        modifier = Modifier.testTag("monitoring_status_pill")
                    )
                } else {
                    StatusPill(
                        label = stringResource(R.string.home_monitoring_idle),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        icon = Icons.Outlined.Sensors,
                        modifier = Modifier.testTag("monitoring_status_pill")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isActive) {
                stringResource(R.string.home_monitoring_active_desc)
            } else {
                stringResource(R.string.home_monitoring_idle_desc)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onStartMonitoring,
                enabled = !isActive,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("start_monitoring_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.home_start_monitoring),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onStopMonitoring,
                enabled = isActive,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .testTag("stop_monitoring_button"),
                shape = RoundedCornerShape(12.dp),
                border = ButtonDefaults.outlinedButtonBorder(enabled = isActive).copy(
                    brush = SolidColor(
                        if (isActive) {
                            safetyColors.emergencyRed
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    )
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = safetyColors.emergencyRed
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.home_stop_monitoring),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun LastEmergencyEventCard(
    latestEvent: EmergencyEvent?,
    onOpenHistory: () -> Unit
) {
    val safetyColors = MaterialTheme.safetyColors
    SafetySurfaceCard(
        containerColor = if (latestEvent != null) {
            safetyColors.emergencyRedContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        borderColor = if (latestEvent != null) {
            safetyColors.emergencyRed.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        onClick = onOpenHistory,
        modifier = Modifier.testTag("last_event_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.home_last_event_title),
                style = MaterialTheme.typography.titleMedium,
                color = if (latestEvent != null) {
                    safetyColors.onEmergencyRedContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.nav_history),
                tint = if (latestEvent != null) {
                    safetyColors.onEmergencyRedContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (latestEvent == null) {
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
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_last_event_empty_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_last_event_empty_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val eventLabel = when (latestEvent.eventType) {
                EmergencyEventType.FALL_DETECTED -> stringResource(R.string.history_event_fall)
                EmergencyEventType.MANUAL_SOS -> stringResource(R.string.history_event_sos)
            }
            val gpsLabel = when (latestEvent.gpsAvailability) {
                GpsAvailabilityStatus.AVAILABLE -> stringResource(R.string.history_gps_available)
                GpsAvailabilityStatus.UNAVAILABLE -> stringResource(R.string.history_gps_unavailable)
                GpsAvailabilityStatus.NOT_REQUESTED -> stringResource(R.string.history_gps_not_requested)
                GpsAvailabilityStatus.PERMISSION_MISSING -> stringResource(R.string.history_gps_permission_missing)
            }
            val smsLabel = when (latestEvent.smsDeliveryStatus) {
                SmsDeliveryStatus.SENT -> stringResource(R.string.history_sms_sent)
                SmsDeliveryStatus.FAILED -> stringResource(R.string.history_sms_failed)
                SmsDeliveryStatus.NOT_CONFIGURED -> stringResource(R.string.history_sms_not_configured)
                SmsDeliveryStatus.PENDING -> stringResource(R.string.history_sms_pending)
                SmsDeliveryStatus.SKIPPED -> stringResource(R.string.history_sms_skipped)
            }

            StatusPill(
                label = eventLabel,
                containerColor = safetyColors.emergencyRed,
                contentColor = MaterialTheme.colorScheme.onError,
                icon = Icons.Filled.Warning
            )
            Spacer(modifier = Modifier.height(8.dp))
            val activeLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
            Text(
                text = TimestampFormatter.format(latestEvent.timestampEpochMillis, activeLocale),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = safetyColors.onEmergencyRedContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${stringResource(R.string.history_gps_label)}: $gpsLabel • ${stringResource(R.string.history_sms_label)}: $smsLabel",
                style = MaterialTheme.typography.bodySmall,
                color = safetyColors.onEmergencyRedContainer
            )
        }
    }
}
