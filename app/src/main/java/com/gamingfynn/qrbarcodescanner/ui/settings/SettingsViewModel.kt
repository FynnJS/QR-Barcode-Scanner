package com.gamingfynn.qrbarcodescanner.ui.settings

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.util.BackupExportResult
import com.gamingfynn.qrbarcodescanner.util.BackupGateway
import com.gamingfynn.qrbarcodescanner.util.BackupReadResult
import com.gamingfynn.qrbarcodescanner.util.LocaleHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SettingsUiState(
    val darkMode: String = "system",
    val dynamicColor: Boolean = true,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = true,
    val scanCooldown: Long = 200L,
    val appLanguage: String = "en",
    val privateMode: Boolean = false,
    val duplicateWindow: Long = 2500L,
    val autoDeleteDays: Int = 0,
    val historyLock: Boolean = false
)

sealed interface SettingsEvent {
    data class ShowMessage(@param:StringRes val messageRes: Int, val count: Int? = null) : SettingsEvent
}

private data class FeedbackSettings(
    val darkMode: String,
    val dynamicColor: Boolean,
    val hapticFeedback: Boolean,
    val soundFeedback: Boolean,
    val scanCooldown: Long
)

private data class PrivacySettings(
    val appLanguage: String,
    val privateMode: Boolean,
    val duplicateWindow: Long,
    val autoDeleteDays: Int,
    val historyLock: Boolean
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val repository: ScanHistoryRepository,
    private val backupGateway: BackupGateway
) : ViewModel() {

    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    private val feedbackSettingsFlow = combine(
        settingsDataStore.darkModeFlow,
        settingsDataStore.dynamicColorFlow,
        settingsDataStore.hapticFeedbackFlow,
        settingsDataStore.soundFeedbackFlow,
        settingsDataStore.scanCooldownFlow
    ) { darkMode, dynamicColor, haptic, sound, cooldown ->
        FeedbackSettings(darkMode, dynamicColor, haptic, sound, cooldown)
    }

    private val privacySettingsFlow = combine(
        settingsDataStore.appLanguageFlow,
        settingsDataStore.privateModeFlow,
        settingsDataStore.duplicateWindowFlow,
        settingsDataStore.autoDeleteDaysFlow,
        settingsDataStore.historyLockFlow
    ) { language, privateMode, duplicateWindow, autoDeleteDays, historyLock ->
        PrivacySettings(language, privateMode, duplicateWindow, autoDeleteDays, historyLock)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        feedbackSettingsFlow,
        privacySettingsFlow
    ) { feedback, privacy ->
        SettingsUiState(
            darkMode = feedback.darkMode,
            dynamicColor = feedback.dynamicColor,
            hapticFeedback = feedback.hapticFeedback,
            soundFeedback = feedback.soundFeedback,
            scanCooldown = feedback.scanCooldown,
            appLanguage = privacy.appLanguage,
            privateMode = privacy.privateMode,
            duplicateWindow = privacy.duplicateWindow,
            autoDeleteDays = privacy.autoDeleteDays,
            historyLock = privacy.historyLock
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch {
            settingsDataStore.autoDeleteDaysFlow.collect { days ->
                if (days > 0) {
                    val cutoff = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
                    repository.deleteOlderThan(cutoff)
                }
            }
        }
    }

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

    fun setPrivateMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPrivateMode(enabled)
        }
    }

    fun setDuplicateWindow(windowMs: Long) {
        viewModelScope.launch {
            settingsDataStore.setDuplicateWindow(windowMs)
        }
    }

    fun setAutoDeleteDays(days: Int) {
        viewModelScope.launch {
            settingsDataStore.setAutoDeleteDays(days)
        }
    }

    fun setHistoryLock(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setHistoryLock(enabled)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsDataStore.setAppLanguage(language)
            LocaleHelper.applyLocale(language)
        }
    }

    fun exportBackup() {
        viewModelScope.launch {
            val scans = repository.getAllScans().first()
            val result = backupGateway.exportBackup(scans)
            val event = when (result) {
                is BackupExportResult.Success -> SettingsEvent.ShowMessage(R.string.backup_export_success, result.count)
                BackupExportResult.Empty -> SettingsEvent.ShowMessage(R.string.backup_export_empty)
                is BackupExportResult.Error -> SettingsEvent.ShowMessage(result.messageRes)
            }
            _events.send(event)
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val result = backupGateway.readBackup(uri)
            val event = when (result) {
                is BackupReadResult.Success -> {
                    val inserted = try {
                        withContext(Dispatchers.IO) { repository.insertScans(result.scans) }
                        true
                    } catch (e: Exception) {
                        false
                    }
                    if (inserted) {
                        SettingsEvent.ShowMessage(R.string.backup_import_success, result.scans.size)
                    } else {
                        SettingsEvent.ShowMessage(R.string.backup_import_failed)
                    }
                }
                BackupReadResult.Empty -> SettingsEvent.ShowMessage(R.string.backup_import_empty)
                BackupReadResult.Invalid -> SettingsEvent.ShowMessage(R.string.backup_import_invalid)
                is BackupReadResult.Error -> SettingsEvent.ShowMessage(result.messageRes)
            }
            _events.send(event)
        }
    }
}
