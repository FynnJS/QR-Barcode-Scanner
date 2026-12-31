package com.gamingfynn.qrbarcodescanner.data.datastore

import kotlinx.coroutines.flow.Flow

interface SettingsDataStore {
    val darkModeFlow: Flow<String>
    val dynamicColorFlow: Flow<Boolean>
    val hapticFeedbackFlow: Flow<Boolean>
    val soundFeedbackFlow: Flow<Boolean>
    val scanCooldownFlow: Flow<Long>
    val appLanguageFlow: Flow<String>
    val batchModeFlow: Flow<Boolean>
    val privateModeFlow: Flow<Boolean>
    val duplicateWindowFlow: Flow<Long>
    val autoDeleteDaysFlow: Flow<Int>
    val historyLockFlow: Flow<Boolean>

    suspend fun setDarkMode(mode: String)
    suspend fun setDynamicColor(enabled: Boolean)
    suspend fun setHapticFeedback(enabled: Boolean)
    suspend fun setSoundFeedback(enabled: Boolean)
    suspend fun setScanCooldown(cooldown: Long)
    suspend fun setAppLanguage(language: String)
    suspend fun setBatchMode(enabled: Boolean)
    suspend fun setPrivateMode(enabled: Boolean)
    suspend fun setDuplicateWindow(windowMs: Long)
    suspend fun setAutoDeleteDays(days: Int)
    suspend fun setHistoryLock(enabled: Boolean)
}
