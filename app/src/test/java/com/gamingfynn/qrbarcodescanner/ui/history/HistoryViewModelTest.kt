package com.gamingfynn.qrbarcodescanner.ui.history

import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun entity(
        id: Long,
        rawValue: String,
        category: ScanCategory = ScanCategory.TEXT,
        timestamp: Long = 1_000L + id
    ): ScanEntity = ScanEntity(
        id = id,
        rawValue = rawValue,
        type = "TEXT",
        timestamp = timestamp,
        category = category.name
    )

    private fun TestScope.collectUiState(viewModel: HistoryViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

    @Test
    fun searchQueryUpdatesImmediatelyWhileDatabaseQueryIsDebounced() = runTest(dispatcher) {
        val dao = FakeScanDao(listOf(entity(1, "alpha"), entity(2, "beta")))
        val viewModel = HistoryViewModel(ScanHistoryRepository(dao))
        collectUiState(viewModel)
        runCurrent()
        advanceTimeBy(301)
        runCurrent()
        assertEquals(2, viewModel.uiState.value.scans.size)

        viewModel.onSearchQueryChanged("alp")
        runCurrent()
        assertEquals("alp", viewModel.uiState.value.searchQuery)
        assertTrue(dao.searchQueries.isEmpty())

        advanceTimeBy(100)
        runCurrent()
        assertEquals("alp", viewModel.uiState.value.searchQuery)
        assertTrue(dao.searchQueries.isEmpty())

        advanceTimeBy(201)
        runCurrent()
        assertEquals(listOf("alp"), dao.searchQueries)
        assertEquals("alp", viewModel.uiState.value.searchQuery)
        assertEquals(listOf(1L), viewModel.uiState.value.scans.map { it.id })
    }

    @Test
    fun rapidSearchChangesOnlyQueryOnceWithLatestText() = runTest(dispatcher) {
        val dao = FakeScanDao(listOf(entity(1, "alpha"), entity(2, "beta")))
        val viewModel = HistoryViewModel(ScanHistoryRepository(dao))
        collectUiState(viewModel)
        runCurrent()
        advanceTimeBy(301)
        runCurrent()

        viewModel.onSearchQueryChanged("a")
        advanceTimeBy(100)
        runCurrent()
        viewModel.onSearchQueryChanged("al")
        advanceTimeBy(100)
        runCurrent()
        viewModel.onSearchQueryChanged("alpha")
        runCurrent()

        assertEquals("alpha", viewModel.uiState.value.searchQuery)
        assertTrue(dao.searchQueries.isEmpty())

        advanceTimeBy(301)
        runCurrent()
        assertEquals(listOf("alpha"), dao.searchQueries)
        assertEquals(listOf(1L), viewModel.uiState.value.scans.map { it.id })
    }

    @Test
    fun selectionIsPrunedAndExitedWhenFilterHidesSelectedScans() = runTest(dispatcher) {
        val dao = FakeScanDao(
            listOf(
                entity(1, "https://example.com", ScanCategory.URL),
                entity(2, "plain text", ScanCategory.TEXT)
            )
        )
        val viewModel = HistoryViewModel(ScanHistoryRepository(dao))
        collectUiState(viewModel)
        runCurrent()
        advanceTimeBy(301)
        runCurrent()

        viewModel.toggleSelection(1)
        runCurrent()
        assertEquals(setOf(1L), viewModel.uiState.value.selectedIds)
        assertTrue(viewModel.uiState.value.isSelectionMode)
        assertEquals(listOf(1L), viewModel.uiState.value.selectedScans.map { it.id })

        viewModel.onCategorySelected(ScanCategory.TEXT)
        runCurrent()
        assertEquals(listOf(2L), viewModel.uiState.value.scans.map { it.id })
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
        assertFalse(viewModel.uiState.value.isSelectionMode)
        assertTrue(viewModel.uiState.value.selectedScans.isEmpty())
    }

    @Test
    fun selectionIsPrunedWhenSearchHidesSelectedScans() = runTest(dispatcher) {
        val dao = FakeScanDao(listOf(entity(1, "alpha"), entity(2, "beta")))
        val viewModel = HistoryViewModel(ScanHistoryRepository(dao))
        collectUiState(viewModel)
        runCurrent()
        advanceTimeBy(301)
        runCurrent()

        viewModel.toggleSelection(1)
        runCurrent()
        assertTrue(viewModel.uiState.value.isSelectionMode)

        viewModel.onSearchQueryChanged("beta")
        runCurrent()
        // Selection stays until the debounced search result is available.
        assertEquals(setOf(1L), viewModel.uiState.value.selectedIds)

        advanceTimeBy(301)
        runCurrent()
        assertEquals(listOf(2L), viewModel.uiState.value.scans.map { it.id })
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
        assertFalse(viewModel.uiState.value.isSelectionMode)
    }

    @Test
    fun statisticsBasisUsesAllUnfilteredScans() = runTest(dispatcher) {
        val dao = FakeScanDao(
            listOf(
                entity(1, "https://example.com", ScanCategory.URL, timestamp = 1_000L),
                entity(2, "alpha", ScanCategory.TEXT, timestamp = 2_000L),
                entity(3, "beta", ScanCategory.TEXT, timestamp = 3_000L)
            )
        )
        val viewModel = HistoryViewModel(ScanHistoryRepository(dao))
        collectUiState(viewModel)
        runCurrent()
        advanceTimeBy(301)
        runCurrent()

        viewModel.onCategorySelected(ScanCategory.URL)
        runCurrent()
        assertEquals(listOf(1L), viewModel.uiState.value.scans.map { it.id })
        assertEquals(3, viewModel.uiState.value.allScans.size)

        viewModel.onCategorySelected(null)
        viewModel.onSearchQueryChanged("alpha")
        advanceTimeBy(301)
        runCurrent()
        assertEquals(listOf(2L), viewModel.uiState.value.scans.map { it.id })
        assertEquals(3, viewModel.uiState.value.allScans.size)
    }

    private class FakeScanDao(initial: List<ScanEntity> = emptyList()) : ScanDao {
        val entities = MutableStateFlow(initial)
        val searchQueries = mutableListOf<String>()
        private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getAllScans(): Flow<List<ScanEntity>> = entities

        override fun searchScans(query: String): Flow<List<ScanEntity>> {
            searchQueries += query
            return entities.map { list ->
                list.filter { it.rawValue.contains(query, ignoreCase = true) }
            }
        }

        override suspend fun insertScan(scan: ScanEntity): Long {
            val id = if (scan.id == 0L) nextId++ else scan.id
            val stored = scan.copy(id = id)
            entities.update { current -> current.filterNot { it.id == id } + stored }
            return id
        }

        override suspend fun deleteScan(scan: ScanEntity) {
            entities.update { current -> current.filterNot { it.id == scan.id } }
        }

        override suspend fun deleteScans(ids: List<Long>) {
            entities.update { current -> current.filterNot { it.id in ids } }
        }

        override suspend fun updateNote(id: Long, note: String?) {
            entities.update { current ->
                current.map { if (it.id == id) it.copy(note = note) else it }
            }
        }

        override suspend fun updateFavorite(id: Long, isFavorite: Boolean) {
            entities.update { current ->
                current.map { if (it.id == id) it.copy(isFavorite = isFavorite) else it }
            }
        }

        override suspend fun updateFavorites(ids: List<Long>, isFavorite: Boolean) {
            entities.update { current ->
                current.map { if (it.id in ids) it.copy(isFavorite = isFavorite) else it }
            }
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
