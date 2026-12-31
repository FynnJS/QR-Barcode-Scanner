package com.gamingfynn.qrbarcodescanner.ui.settings

import android.net.Uri
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryCleaner
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.AutoDeleteUseCase
import com.gamingfynn.qrbarcodescanner.util.BackupExportResult
import com.gamingfynn.qrbarcodescanner.util.BackupGateway
import com.gamingfynn.qrbarcodescanner.util.BackupReadResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exportBackupUsesRepositoryScansWithoutUiSubscribers() = runTest(dispatcher) {
        val dao = FakeScanDao(
            listOf(
                entity(1, "alpha"),
                entity(2, "https://example.com", ScanCategory.URL)
            )
        )
        val repository = ScanHistoryRepository(dao)
        val gateway = FakeBackupGateway(exportResult = BackupExportResult.Success(2))
        val dataStore = FakeSettingsDataStore()
        val viewModel = SettingsViewModel(
            dataStore,
            repository,
            gateway,
            AutoDeleteUseCase(dataStore, FakeScanHistoryCleaner())
        )

        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { events += it }
        }
        runCurrent()

        viewModel.exportBackup()
        advanceUntilIdle()

        assertEquals(listOf(1L, 2L), gateway.exportedScans?.map { it.id })
        assertEquals(listOf("alpha", "https://example.com"), gateway.exportedScans?.map { it.rawValue })
        assertEquals(
            listOf(SettingsEvent.ShowMessage(R.string.backup_export_success, 2)),
            events
        )
    }

    @Test
    fun emptyExportSendsLocalizedEmptyMessage() = runTest(dispatcher) {
        val repository = ScanHistoryRepository(FakeScanDao(emptyList()))
        val gateway = FakeBackupGateway(exportResult = BackupExportResult.Empty)
        val dataStore = FakeSettingsDataStore()
        val viewModel = SettingsViewModel(
            dataStore,
            repository,
            gateway,
            AutoDeleteUseCase(dataStore, FakeScanHistoryCleaner())
        )

        val events = mutableListOf<SettingsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect { events += it }
        }
        runCurrent()

        viewModel.exportBackup()
        advanceUntilIdle()

        assertEquals(emptyList<ScanResult>(), gateway.exportedScans)
        assertEquals(
            listOf(SettingsEvent.ShowMessage(R.string.backup_export_empty)),
            events
        )
    }

    private fun entity(
        id: Long,
        rawValue: String,
        category: ScanCategory = ScanCategory.TEXT
    ) = ScanEntity(
        id = id,
        rawValue = rawValue,
        type = "TEXT",
        timestamp = 1_000L + id,
        category = category.name
    )

    private class FakeScanHistoryCleaner : ScanHistoryCleaner {
        override suspend fun deleteOlderThan(cutoff: Long) = Unit
    }

    private class FakeBackupGateway(
        private val exportResult: BackupExportResult = BackupExportResult.Success(0),
        private val readResult: BackupReadResult = BackupReadResult.Empty
    ) : BackupGateway {
        var exportedScans: List<ScanResult>? = null

        override suspend fun exportBackup(scans: List<ScanResult>): BackupExportResult {
            exportedScans = scans
            return exportResult
        }

        override suspend fun readBackup(uri: Uri): BackupReadResult = readResult
    }

    private class FakeSettingsDataStore : SettingsDataStore {
        override val darkModeFlow = MutableStateFlow("system")
        override val dynamicColorFlow = MutableStateFlow(true)
        override val hapticFeedbackFlow = MutableStateFlow(true)
        override val soundFeedbackFlow = MutableStateFlow(true)
        override val scanCooldownFlow = MutableStateFlow(200L)
        override val appLanguageFlow = MutableStateFlow("system")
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

    private class FakeScanDao(initial: List<ScanEntity> = emptyList()) : ScanDao {
        private val entities = MutableStateFlow(initial)

        override fun getAllScans(): Flow<List<ScanEntity>> = entities

        override fun searchScans(query: String): Flow<List<ScanEntity>> =
            entities.map { list -> list.filter { it.rawValue.contains(query, ignoreCase = true) } }

        override suspend fun insertScan(scan: ScanEntity): Long {
            entities.update { current -> current.filterNot { it.id == scan.id } + scan }
            return scan.id
        }

        override suspend fun deleteScan(scan: ScanEntity) {
            entities.update { current -> current.filterNot { it.id == scan.id } }
        }

        override suspend fun deleteScans(ids: List<Long>) {
            entities.update { current -> current.filterNot { it.id in ids } }
        }

        override suspend fun updateNote(id: Long, note: String?) {
            entities.update { current -> current.map { if (it.id == id) it.copy(note = note) else it } }
        }

        override suspend fun updateFavorite(id: Long, isFavorite: Boolean) {
            entities.update { current -> current.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it } }
        }

        override suspend fun updateFavorites(ids: List<Long>, isFavorite: Boolean) {
            entities.update { current -> current.map { if (it.id in ids) it.copy(isFavorite = isFavorite) else it } }
        }

        override suspend fun insertScans(scans: List<ScanEntity>) {
            scans.forEach { insertScan(it) }
        }

        override suspend fun deleteOlderThan(cutoff: Long) {
            entities.update { current -> current.filterNot { it.timestamp < cutoff } }
        }

        override suspend fun deleteAllScans() {
            entities.value = emptyList()
        }
    }
}
