package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryCleaner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoDeleteUseCaseTest {

    @Test
    fun startupCleanupDeletesScansOlderThanConfiguredDays() = runTest {
        val settings = FakeSettingsDataStore().apply { autoDeleteDaysFlow.value = 7 }
        val repository = FakeScanHistoryRepository()
        val useCase = AutoDeleteUseCase(settings, repository)
        val now = 10 * DAY_MS

        useCase.run(now)

        assertEquals(listOf(3 * DAY_MS), repository.deletedCutoffs)
    }

    @Test
    fun startupCleanupDoesNothingWhenAutoDeleteIsDisabled() = runTest {
        val settings = FakeSettingsDataStore().apply { autoDeleteDaysFlow.value = 0 }
        val repository = FakeScanHistoryRepository()
        val useCase = AutoDeleteUseCase(settings, repository)

        useCase.run(10 * DAY_MS)

        assertEquals(emptyList<Long>(), repository.deletedCutoffs)
    }

    @Test
    fun changingAutoDeleteDaysRunsCleanupImmediately() = runTest {
        val settings = FakeSettingsDataStore()
        val repository = FakeScanHistoryRepository()
        val useCase = AutoDeleteUseCase(settings, repository)

        useCase.runForDays(30, 31 * DAY_MS)

        assertEquals(listOf(DAY_MS), repository.deletedCutoffs)
    }

    private class FakeScanHistoryRepository : ScanHistoryCleaner {
        val deletedCutoffs = mutableListOf<Long>()

        override suspend fun deleteOlderThan(cutoff: Long) {
            deletedCutoffs += cutoff
        }
    }

    private class FakeSettingsDataStore : SettingsDataStore {
        override val darkModeFlow = MutableStateFlow("system")
        override val dynamicColorFlow = MutableStateFlow(true)
        override val hapticFeedbackFlow = MutableStateFlow(true)
        override val soundFeedbackFlow = MutableStateFlow(true)
        override val scanCooldownFlow = MutableStateFlow(200L)
        override val appLanguageFlow = MutableStateFlow("en")
        override val batchModeFlow = MutableStateFlow(false)
        override val privateModeFlow = MutableStateFlow(false)
        override val duplicateWindowFlow = MutableStateFlow(2_000L)
        override val autoDeleteDaysFlow = MutableStateFlow(0)
        override val historyLockFlow = MutableStateFlow(false)

        override suspend fun setDarkMode(mode: String) { darkModeFlow.value = mode }
        override suspend fun setDynamicColor(enabled: Boolean) { dynamicColorFlow.value = enabled }
        override suspend fun setHapticFeedback(enabled: Boolean) { hapticFeedbackFlow.value = enabled }
        override suspend fun setSoundFeedback(enabled: Boolean) { soundFeedbackFlow.value = enabled }
        override suspend fun setScanCooldown(cooldown: Long) { scanCooldownFlow.value = cooldown }
        override suspend fun setAppLanguage(language: String) { appLanguageFlow.value = language }
        override suspend fun setBatchMode(enabled: Boolean) { batchModeFlow.value = enabled }
        override suspend fun setPrivateMode(enabled: Boolean) { privateModeFlow.value = enabled }
        override suspend fun setDuplicateWindow(windowMs: Long) { duplicateWindowFlow.value = windowMs }
        override suspend fun setAutoDeleteDays(days: Int) { autoDeleteDaysFlow.value = days }
        override suspend fun setHistoryLock(enabled: Boolean) { historyLockFlow.value = enabled }
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
