package com.gamingfynn.qrbarcodescanner.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    companion object {
        val DARK_MODE = stringPreferencesKey("dark_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback")
        val SCAN_COOLDOWN = longPreferencesKey("scan_cooldown")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val BATCH_MODE = booleanPreferencesKey("batch_mode")
        val PRIVATE_MODE = booleanPreferencesKey("private_mode")
        val DUPLICATE_WINDOW = longPreferencesKey("duplicate_window")
        val AUTO_DELETE_DAYS = intPreferencesKey("auto_delete_days")
        val HISTORY_LOCK = booleanPreferencesKey("history_lock")
        val UPDATE_BANNER_DISMISSED_VERSION = stringPreferencesKey("update_banner_dismissed_version")
    }

    val darkModeFlow: Flow<String> = context.dataStore.data.map { it[DARK_MODE] ?: "system" }
    val dynamicColorFlow: Flow<Boolean> = context.dataStore.data.map { it[DYNAMIC_COLOR] ?: true }
    val hapticFeedbackFlow: Flow<Boolean> = context.dataStore.data.map { it[HAPTIC_FEEDBACK] ?: true }
    val soundFeedbackFlow: Flow<Boolean> = context.dataStore.data.map { it[SOUND_FEEDBACK] ?: true }
    val scanCooldownFlow: Flow<Long> = context.dataStore.data.map { it[SCAN_COOLDOWN] ?: 200L }
    val appLanguageFlow: Flow<String> = context.dataStore.data.map { it[APP_LANGUAGE] ?: "en" }
    val batchModeFlow: Flow<Boolean> = context.dataStore.data.map { it[BATCH_MODE] ?: false }
    val privateModeFlow: Flow<Boolean> = context.dataStore.data.map { it[PRIVATE_MODE] ?: false }
    val duplicateWindowFlow: Flow<Long> = context.dataStore.data.map { it[DUPLICATE_WINDOW] ?: 2_500L }
    val autoDeleteDaysFlow: Flow<Int> = context.dataStore.data.map { it[AUTO_DELETE_DAYS] ?: 0 }
    val historyLockFlow: Flow<Boolean> = context.dataStore.data.map { it[HISTORY_LOCK] ?: false }
    val updateBannerDismissedVersionFlow: Flow<String> = context.dataStore.data.map { it[UPDATE_BANNER_DISMISSED_VERSION] ?: "" }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { it[DARK_MODE] = mode }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setSoundFeedback(enabled: Boolean) {
        context.dataStore.edit { it[SOUND_FEEDBACK] = enabled }
    }

    suspend fun setScanCooldown(cooldown: Long) {
        context.dataStore.edit { it[SCAN_COOLDOWN] = cooldown }
    }

    suspend fun setAppLanguage(language: String) {
        context.dataStore.edit { it[APP_LANGUAGE] = language }
    }

    suspend fun setBatchMode(enabled: Boolean) {
        context.dataStore.edit { it[BATCH_MODE] = enabled }
    }

    suspend fun setPrivateMode(enabled: Boolean) {
        context.dataStore.edit { it[PRIVATE_MODE] = enabled }
    }

    suspend fun setDuplicateWindow(windowMs: Long) {
        context.dataStore.edit { it[DUPLICATE_WINDOW] = windowMs }
    }

    suspend fun setAutoDeleteDays(days: Int) {
        context.dataStore.edit { it[AUTO_DELETE_DAYS] = days }
    }

    suspend fun setHistoryLock(enabled: Boolean) {
        context.dataStore.edit { it[HISTORY_LOCK] = enabled }
    }

    suspend fun setUpdateBannerDismissedVersion(version: String) {
        context.dataStore.edit { it[UPDATE_BANNER_DISMISSED_VERSION] = version }
    }
}
