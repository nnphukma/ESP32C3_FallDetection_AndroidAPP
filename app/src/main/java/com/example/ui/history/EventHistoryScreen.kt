package com.example.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.EmergencyEvent
import com.example.domain.model.EmergencyEventType
import com.example.domain.model.GpsAvailabilityStatus
import com.example.domain.model.SmsDeliveryStatus
import com.example.ui.components.SafetySurfaceCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TimestampFormatter
import com.example.ui.theme.safetyColors

@Composable
fun EventHistoryScreen(
    viewModel: EventHistoryViewModel,
    modifier: Modifier = Modifier
) {
    val events by viewModel.events.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("event_history_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.history_screen_title),
                subtitle = stringResource(R.string.history_screen_subtitle)
            )
        }

        if (events.isEmpty()) {
            item {
                EmptyHistoryCard()
            }
        } else {
            items(events, key = { it.id }) { event ->
                EmergencyEventCard(event = event)
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard() {
    SafetySurfaceCard(modifier = Modifier.testTag("history_empty_state")) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(60.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = stringResource(R.string.history_empty_title),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.history_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.history_empty_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun EmergencyEventCard(event: EmergencyEvent) {
    val safetyColors = MaterialTheme.safetyColors
    val isFall = event.eventType == EmergencyEventType.FALL_DETECTED
    val eventTitle = if (isFall) {
        stringResource(R.string.history_event_fall)
    } else {
        stringResource(R.string.history_event_sos)
    }
    val eventIcon = if (isFall) Icons.Filled.Warning else Icons.Filled.Sos

    val (gpsLabel, gpsContainer, gpsContent) = when (event.gpsAvailability) {
        GpsAvailabilityStatus.AVAILABLE -> Triple(
            stringResource(R.string.history_gps_available),
            safetyColors.connectedGreenContainer,
            safetyColors.onConnectedGreenContainer
        )
        GpsAvailabilityStatus.UNAVAILABLE -> Triple(
            stringResource(R.string.history_gps_unavailable),
            safetyColors.warningOrangeContainer,
            safetyColors.onWarningOrangeContainer
        )
        GpsAvailabilityStatus.NOT_REQUESTED -> Triple(
            stringResource(R.string.history_gps_not_requested),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        GpsAvailabilityStatus.PERMISSION_MISSING -> Triple(
            stringResource(R.string.history_gps_permission_missing),
            safetyColors.warningOrangeContainer,
            safetyColors.onWarningOrangeContainer
        )
    }

    val (smsLabel, smsContainer, smsContent) = when (event.smsDeliveryStatus) {
        SmsDeliveryStatus.SENT -> Triple(
            stringResource(R.string.history_sms_sent),
            safetyColors.connectedGreenContainer,
            safetyColors.onConnectedGreenContainer
        )
        SmsDeliveryStatus.FAILED -> Triple(
            stringResource(R.string.history_sms_failed),
            safetyColors.emergencyRedContainer,
            safetyColors.onEmergencyRedContainer
        )
        SmsDeliveryStatus.NOT_CONFIGURED -> Triple(
            stringResource(R.string.history_sms_not_configured),
            safetyColors.warningOrangeContainer,
            safetyColors.onWarningOrangeContainer
        )
        SmsDeliveryStatus.PENDING -> Triple(
            stringResource(R.string.history_sms_pending),
            safetyColors.warningOrangeContainer,
            safetyColors.onWarningOrangeContainer
        )
        SmsDeliveryStatus.SKIPPED -> Triple(
            stringResource(R.string.history_sms_skipped),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    SafetySurfaceCard(
        borderColor = safetyColors.emergencyRed.copy(alpha = 0.35f),
        modifier = Modifier.testTag("event_card_${event.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = eventTitle,
                containerColor = safetyColors.emergencyRedContainer,
                contentColor = safetyColors.emergencyRed,
                icon = eventIcon
            )
            val activeLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
            Text(
                text = TimestampFormatter.format(event.timestampEpochMillis, activeLocale),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.history_gps_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(
                    label = gpsLabel,
                    containerColor = gpsContainer,
                    contentColor = gpsContent,
                    icon = Icons.Filled.LocationOn
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.history_sms_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(
                    label = smsLabel,
                    containerColor = smsContainer,
                    contentColor = smsContent,
                    icon = Icons.Filled.Sms
                )
            }
        }
    }
}
