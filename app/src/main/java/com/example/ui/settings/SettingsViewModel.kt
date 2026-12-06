package com.example.ui.settings

import android.os.Build
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.BuildConfig
import com.example.data.diagnostics.AndroidPermissionChecker
import com.example.domain.model.PermissionStatusItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsUiState(
    val permissions: List<PermissionStatusItem> = emptyList(),
    val versionName: String = BuildConfig.VERSION_NAME,
    val minSdk: Int = 26,
    val targetSdk: Int = 36,
    val deviceOsVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
)

class SettingsViewModel(
    private val permissionChecker: AndroidPermissionChecker
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(permissions = permissionChecker.checkAllPermissions())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun refreshPermissions() {
        _uiState.update { current ->
            current.copy(permissions = permissionChecker.checkAllPermissions())
        }
    }

    class Factory(
        private val permissionChecker: AndroidPermissionChecker
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(permissionChecker) as T
        }
    }
}
