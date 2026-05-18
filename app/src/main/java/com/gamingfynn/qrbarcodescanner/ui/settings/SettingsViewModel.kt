package com.gamingfynn.qrbarcodescanner.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.BackupManager
import com.gamingfynn.qrbarcodescanner.util.LocaleHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val darkMode: String = "system",
    val dynamicColor: Boolean = true,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = true,
    val scanCooldown: Long = 200L,
    val appLanguage: String = "en"
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val repository: ScanHistoryRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(
            settingsDataStore.darkModeFlow,
            settingsDataStore.dynamicColorFlow,
            settingsDataStore.hapticFeedbackFlow,
            settingsDataStore.soundFeedbackFlow,
            settingsDataStore.scanCooldownFlow
        ) { darkMode, dynamicColor, haptic, sound, cooldown ->
            SettingsUiState(
                darkMode = darkMode,
                dynamicColor = dynamicColor,
                hapticFeedback = haptic,
                soundFeedback = sound,
                scanCooldown = cooldown
            )
        },
        settingsDataStore.appLanguageFlow
    ) { state, language ->
        state.copy(appLanguage = language)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setDarkMode(mode: String) {
        viewModelScope.launch {
            settingsDataStore.setDarkMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDynamicColor(enabled)
        }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setHapticFeedback(enabled)
        }
    }

    fun setSoundFeedback(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setSoundFeedback(enabled)
        }
    }

    fun setScanCooldown(cooldown: Long) {
        viewModelScope.launch {
            settingsDataStore.setScanCooldown(cooldown)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsDataStore.setAppLanguage(language)
            LocaleHelper.applyLocale(language)
        }
    }

    private val _scans = repository.getAllScans()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun exportBackup(context: Context) {
        BackupManager.exportBackup(context, _scans.value)
    }

    fun importBackup(context: Context, uri: Uri) {
        viewModelScope.launch {
            val list = BackupManager.importBackup(context, uri)
            if (list != null) {
                repository.insertScans(list)
            }
        }
    }
}
