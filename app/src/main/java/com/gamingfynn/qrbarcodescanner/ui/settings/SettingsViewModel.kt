package com.gamingfynn.qrbarcodescanner.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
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
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        listOf<Flow<Any?>>(
            settingsDataStore.darkModeFlow,
            settingsDataStore.dynamicColorFlow,
            settingsDataStore.hapticFeedbackFlow,
            settingsDataStore.soundFeedbackFlow,
            settingsDataStore.scanCooldownFlow,
            settingsDataStore.appLanguageFlow
        )
    ) { flows ->
        SettingsUiState(
            darkMode = flows[0] as String,
            dynamicColor = flows[1] as Boolean,
            hapticFeedback = flows[2] as Boolean,
            soundFeedback = flows[3] as Boolean,
            scanCooldown = flows[4] as Long,
            appLanguage = flows[5] as String
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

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
}
