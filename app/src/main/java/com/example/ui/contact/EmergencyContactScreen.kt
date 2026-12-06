package com.example.ui.contact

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.EmergencyContact
import com.example.domain.validation.EmergencyContactValidator
import com.example.ui.components.SafetySurfaceCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TimestampFormatter
import com.example.ui.theme.safetyColors

@Composable
fun EmergencyContactScreen(
    viewModel: EmergencyContactViewModel,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val snackbarText = uiState.snackbarMessageRes?.let { stringResource(it) }
    LaunchedEffect(uiState.snackbarMessageRes) {
        if (snackbarText != null) {
            onShowSnackbar(snackbarText)
            viewModel.consumeSnackbarMessage()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.contact_screen_title),
                subtitle = stringResource(R.string.contact_screen_subtitle)
            )
        }

        item {
            ActiveContactSummaryCard(
                savedContact = uiState.savedContact,
                onClearContact = viewModel::clearSavedContact
            )
        }

        item {
            ContactFormCard(
                nameInput = uiState.nameInput,
                phoneInput = uiState.phoneInput,
                nameError = uiState.nameError,
                phoneError = uiState.phoneError,
                onNameChanged = viewModel::onNameChanged,
                onPhoneChanged = viewModel::onPhoneChanged,
                onSaveClick = viewModel::saveContact
            )
        }
    }
}

@Composable
private fun ActiveContactSummaryCard(
    savedContact: EmergencyContact?,
    onClearContact: () -> Unit
) {
    val safetyColors = MaterialTheme.safetyColors
    SafetySurfaceCard(modifier = Modifier.testTag("saved_contact_summary_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.contact_saved_card_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (savedContact != null) {
                StatusPill(
                    label = stringResource(R.string.home_contact_configured_badge),
                    containerColor = safetyColors.connectedGreenContainer,
                    contentColor = safetyColors.onConnectedGreenContainer,
                    icon = Icons.Filled.CheckCircle
                )
            } else {
                StatusPill(
                    label = stringResource(R.string.history_sms_not_configured),
                    containerColor = safetyColors.warningOrangeContainer,
                    contentColor = safetyColors.onWarningOrangeContainer,
                    icon = Icons.Filled.Warning
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        if (savedContact == null) {
            Text(
                text = stringResource(R.string.contact_none_saved),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("no_saved_contact_text")
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = savedContact.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("saved_contact_name")
                    )
                    Text(
                        text = savedContact.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("saved_contact_phone")
                    )
                    val activeLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
                    Text(
                        text = TimestampFormatter.format(savedContact.updatedAtEpochMillis, activeLocale),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onClearContact,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("clear_contact_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = safetyColors.emergencyRed
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.contact_clear_button))
            }
        }
    }
}

@Composable
private fun ContactFormCard(
    nameInput: String,
    phoneInput: String,
    nameError: EmergencyContactValidator.NameError?,
    phoneError: EmergencyContactValidator.PhoneError?,
    onNameChanged: (String) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    val nameErrorText = when (nameError) {
        EmergencyContactValidator.NameError.EMPTY -> stringResource(R.string.contact_error_name_empty)
        EmergencyContactValidator.NameError.TOO_SHORT -> stringResource(R.string.contact_error_name_short)
        null -> null
    }
    val phoneErrorText = when (phoneError) {
        EmergencyContactValidator.PhoneError.EMPTY -> stringResource(R.string.contact_error_phone_empty)
        EmergencyContactValidator.PhoneError.INVALID_FORMAT -> stringResource(R.string.contact_error_phone_invalid)
        null -> null
    }

    SafetySurfaceCard {
        OutlinedTextField(
            value = nameInput,
            onValueChange = onNameChanged,
            label = { Text(stringResource(R.string.contact_name_label)) },
            placeholder = { Text(stringResource(R.string.contact_name_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null
                )
            },
            isError = nameErrorText != null,
            supportingText = nameErrorText?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contact_name_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = phoneInput,
            onValueChange = onPhoneChanged,
            label = { Text(stringResource(R.string.contact_phone_label)) },
            placeholder = { Text(stringResource(R.string.contact_phone_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Phone,
                    contentDescription = null
                )
            },
            isError = phoneErrorText != null,
            supportingText = phoneErrorText?.let { msg -> { Text(msg) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Done
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contact_phone_input")
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = onSaveClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("save_contact_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.contact_save_button),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
