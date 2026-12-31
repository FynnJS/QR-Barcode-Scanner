package com.gamingfynn.qrbarcodescanner.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamingfynn.qrbarcodescanner.util.LocaleHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class PreferencesSettingsDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context
) : SettingsDataStore {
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
    }

    override val darkModeFlow: Flow<String> = context.dataStore.data.map { it[DARK_MODE] ?: "system" }
    override val dynamicColorFlow: Flow<Boolean> = context.dataStore.data.map { it[DYNAMIC_COLOR] ?: true }
    override val hapticFeedbackFlow: Flow<Boolean> = context.dataStore.data.map { it[HAPTIC_FEEDBACK] ?: true }
    override val soundFeedbackFlow: Flow<Boolean> = context.dataStore.data.map { it[SOUND_FEEDBACK] ?: true }
    override val scanCooldownFlow: Flow<Long> = context.dataStore.data.map { it[SCAN_COOLDOWN] ?: 200L }
    override val appLanguageFlow: Flow<String> = context.dataStore.data.map { it[APP_LANGUAGE] ?: LocaleHelper.SYSTEM_LANGUAGE }
    override val batchModeFlow: Flow<Boolean> = context.dataStore.data.map { it[BATCH_MODE] ?: false }
    override val privateModeFlow: Flow<Boolean> = context.dataStore.data.map { it[PRIVATE_MODE] ?: false }
    override val duplicateWindowFlow: Flow<Long> = context.dataStore.data.map { it[DUPLICATE_WINDOW] ?: 2_000L }
    override val autoDeleteDaysFlow: Flow<Int> = context.dataStore.data.map { it[AUTO_DELETE_DAYS] ?: 0 }
    override val historyLockFlow: Flow<Boolean> = context.dataStore.data.map { it[HISTORY_LOCK] ?: false }

    override suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { it[DARK_MODE] = mode }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[HAPTIC_FEEDBACK] = enabled }
    }

    override suspend fun setSoundFeedback(enabled: Boolean) {
        context.dataStore.edit { it[SOUND_FEEDBACK] = enabled }
    }

    override suspend fun setScanCooldown(cooldown: Long) {
        context.dataStore.edit { it[SCAN_COOLDOWN] = cooldown }
    }

    override suspend fun setAppLanguage(language: String) {
        context.dataStore.edit { it[APP_LANGUAGE] = language }
    }

    override suspend fun setBatchMode(enabled: Boolean) {
        context.dataStore.edit { it[BATCH_MODE] = enabled }
    }

    override suspend fun setPrivateMode(enabled: Boolean) {
        context.dataStore.edit { it[PRIVATE_MODE] = enabled }
    }

    override suspend fun setDuplicateWindow(windowMs: Long) {
        context.dataStore.edit { it[DUPLICATE_WINDOW] = windowMs }
    }

    override suspend fun setAutoDeleteDays(days: Int) {
        context.dataStore.edit { it[AUTO_DELETE_DAYS] = days }
    }

    override suspend fun setHistoryLock(enabled: Boolean) {
        context.dataStore.edit { it[HISTORY_LOCK] = enabled }
    }
}
