package com.example.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.AppPermissionType
import com.example.domain.model.PermissionStatusItem
import com.example.ui.components.SafetySurfaceCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.safetyColors

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.settings_screen_title),
                subtitle = stringResource(R.string.settings_screen_subtitle)
            )
        }

        item {
            Column(modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    text = stringResource(R.string.settings_permissions_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.settings_permissions_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(uiState.permissions, key = { it.type.name }) { item ->
            PermissionStatusRowCard(
                item = item,
                onOpenAppSettings = { openAppSettings(context) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.settings_app_info_header),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            AppInfoCard(uiState = uiState)
        }
    }
}

@Composable
private fun PermissionStatusRowCard(
    item: PermissionStatusItem,
    onOpenAppSettings: () -> Unit
) {
    val safetyColors = MaterialTheme.safetyColors
    val (labelRes, icon) = when (item.type) {
        AppPermissionType.BLUETOOTH -> R.string.settings_perm_bluetooth to Icons.Filled.Bluetooth
        AppPermissionType.LOCATION -> R.string.settings_perm_location to Icons.Filled.LocationOn
        AppPermissionType.NOTIFICATIONS -> R.string.settings_perm_notifications to Icons.Filled.Notifications
        AppPermissionType.SMS -> R.string.settings_perm_sms to Icons.Filled.Sms
    }

    val statusText = if (item.isGranted) {
        stringResource(R.string.settings_status_granted)
    } else {
        stringResource(R.string.settings_status_not_granted)
    }

    SafetySurfaceCard(
        onClick = onOpenAppSettings,
        modifier = Modifier
            .heightIn(min = 64.dp)
            .testTag("permission_card_${item.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = stringResource(labelRes),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            StatusPill(
                label = statusText,
                containerColor = if (item.isGranted) {
                    safetyColors.connectedGreenContainer
                } else {
                    safetyColors.warningOrangeContainer
                },
                contentColor = if (item.isGranted) {
                    safetyColors.onConnectedGreenContainer
                } else {
                    safetyColors.onWarningOrangeContainer
                },
                icon = if (item.isGranted) Icons.Filled.CheckCircle else Icons.Filled.Warning
            )

            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = stringResource(R.string.settings_open_app_settings),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun AppInfoCard(uiState: SettingsUiState) {
    SafetySurfaceCard(modifier = Modifier.testTag("app_info_card")) {
        InfoRow(
            label = stringResource(R.string.settings_info_name_label),
            value = stringResource(R.string.app_name)
        )
        InfoDivider()
        InfoRow(
            label = stringResource(R.string.settings_info_version_label),
            value = uiState.versionName
        )
        InfoDivider()
        InfoRow(
            label = stringResource(R.string.settings_info_sdk_label),
            value = "Min SDK ${uiState.minSdk} • Target SDK ${uiState.targetSdk} (${uiState.deviceOsVersion})"
        )
        InfoDivider()
        InfoRow(
            label = stringResource(R.string.settings_info_hardware_label),
            value = stringResource(R.string.settings_info_hardware_value)
        )
        InfoDivider()
        InfoRow(
            label = stringResource(R.string.settings_info_milestone_label),
            value = stringResource(R.string.settings_info_milestone_value)
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun InfoDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
