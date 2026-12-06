package com.example.ui.contact

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.domain.model.EmergencyContact
import com.example.domain.repository.EmergencyContactRepository
import com.example.domain.validation.EmergencyContactValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EmergencyContactUiState(
    val nameInput: String = "",
    val phoneInput: String = "",
    val nameError: EmergencyContactValidator.NameError? = null,
    val phoneError: EmergencyContactValidator.PhoneError? = null,
    val savedContact: EmergencyContact? = null,
    @StringRes val snackbarMessageRes: Int? = null
)

class EmergencyContactViewModel(
    private val contactRepository: EmergencyContactRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EmergencyContactUiState())
    val uiState: StateFlow<EmergencyContactUiState> = _uiState.asStateFlow()

    private var hasPreloadedFromStorage = false

    init {
        viewModelScope.launch {
            contactRepository.observeContact().collect { storedContact ->
                _uiState.update { current ->
                    if (!hasPreloadedFromStorage && storedContact != null) {
                        hasPreloadedFromStorage = true
                        current.copy(
                            nameInput = storedContact.name,
                            phoneInput = storedContact.phoneNumber,
                            savedContact = storedContact
                        )
                    } else {
                        current.copy(savedContact = storedContact)
                    }
                }
            }
        }
    }

    fun onNameChanged(value: String) {
        _uiState.update { current ->
            current.copy(
                nameInput = value,
                nameError = null
            )
        }
    }

    fun onPhoneChanged(value: String) {
        _uiState.update { current ->
            current.copy(
                phoneInput = value,
                phoneError = null
            )
        }
    }

    fun saveContact() {
        val current = _uiState.value
        val result = EmergencyContactValidator.validate(
            name = current.nameInput,
            phoneNumber = current.phoneInput
        )

        if (!result.isValid) {
            _uiState.update {
                it.copy(
                    nameError = result.nameError,
                    phoneError = result.phoneError
                )
            }
            return
        }

        val contact = EmergencyContact(
            name = result.normalizedName,
            phoneNumber = result.normalizedPhone,
            updatedAtEpochMillis = System.currentTimeMillis()
        )

        viewModelScope.launch {
            contactRepository.saveContact(contact)
            hasPreloadedFromStorage = true
            _uiState.update {
                it.copy(
                    nameInput = contact.name,
                    phoneInput = contact.phoneNumber,
                    nameError = null,
                    phoneError = null,
                    snackbarMessageRes = R.string.contact_saved_snackbar
                )
            }
        }
    }

    fun clearSavedContact() {
        viewModelScope.launch {
            contactRepository.clearContact()
            _uiState.update {
                it.copy(
                    nameInput = "",
                    phoneInput = "",
                    nameError = null,
                    phoneError = null,
                    snackbarMessageRes = R.string.contact_cleared_snackbar
                )
            }
        }
    }

    fun consumeSnackbarMessage() {
        _uiState.update { it.copy(snackbarMessageRes = null) }
    }

    class Factory(
        private val contactRepository: EmergencyContactRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EmergencyContactViewModel(contactRepository) as T
        }
    }
}
