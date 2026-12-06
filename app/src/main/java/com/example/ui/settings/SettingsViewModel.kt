package com.example.ui.settings

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.diagnostics.AndroidPermissionChecker
import com.example.domain.model.AppLanguage
import com.example.domain.model.PermissionStatusItem
import com.example.domain.repository.LanguageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val selectedLanguage: AppLanguage = AppLanguage.ENGLISH,
    val permissions: List<PermissionStatusItem> = emptyList(),
    val versionName: String = BuildConfig.VERSION_NAME,
    val minSdk: Int = 26,
    val targetSdk: Int = 36,
    val deviceOsVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
)

class SettingsViewModel(
    private val permissionChecker: AndroidPermissionChecker,
    private val languageRepository: LanguageRepository
) : ViewModel() {

    private val permissionsFlow = MutableStateFlow(permissionChecker.checkAllPermissions())

    val uiState: StateFlow<SettingsUiState> = combine(
        languageRepository.observeSelectedLanguage(),
        permissionsFlow
    ) { language, permissions ->
        SettingsUiState(
            selectedLanguage = language,
            permissions = permissions
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(permissions = permissionsFlow.value)
    )

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            languageRepository.setSelectedLanguage(language)
        }
    }

    fun refreshPermissions() {
        permissionsFlow.value = permissionChecker.checkAllPermissions()
    }

    class Factory(
        private val permissionChecker: AndroidPermissionChecker,
        private val languageRepository: LanguageRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                permissionChecker = permissionChecker,
                languageRepository = languageRepository
            ) as T
        }
    }
}
