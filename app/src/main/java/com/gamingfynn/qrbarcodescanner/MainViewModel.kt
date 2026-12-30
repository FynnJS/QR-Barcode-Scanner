package com.gamingfynn.qrbarcodescanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.util.UpdateInfo
import com.gamingfynn.qrbarcodescanner.util.UpdateInstallResult
import com.gamingfynn.qrbarcodescanner.util.UpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val updateInfo: UpdateInfo? = null,
    val isDownloading: Boolean = false,
    val updateError: UpdateInstallResult? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val updateManager: UpdateManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var hasCheckedForUpdates = false

    fun checkForUpdates(currentVersion: String) {
        if (hasCheckedForUpdates) return
        hasCheckedForUpdates = true

        viewModelScope.launch {
            val info = updateManager.checkForUpdates(currentVersion)
            if (info != null) {
                _uiState.update { it.copy(updateInfo = info) }
            }
        }
    }

    fun startUpdate() {
        val info = _uiState.value.updateInfo ?: return
        if (_uiState.value.isDownloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, updateError = null) }
            val result = updateManager.downloadAndInstallApk(info.downloadUrl)
            _uiState.update {
                it.copy(
                    isDownloading = false,
                    updateError = result.takeUnless { installResult ->
                        installResult is UpdateInstallResult.InstallerStarted
                    }
                )
            }
        }
    }

    fun clearUpdateError() {
        _uiState.update { it.copy(updateError = null) }
    }
}
