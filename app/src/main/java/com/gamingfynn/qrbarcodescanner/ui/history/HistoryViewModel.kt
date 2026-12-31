package com.gamingfynn.qrbarcodescanner.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val scans: List<ScanResult> = emptyList(),
    val allScans: List<ScanResult> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ScanCategory? = null,
    val selectedDateFilter: DateFilter = DateFilter.ALL,
    val sortMode: HistorySortMode = HistorySortMode.NEWEST,
    val showOnlyFavorites: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val selectedScans: List<ScanResult> = emptyList(),
    val isSelectionMode: Boolean = false
)

enum class DateFilter {
    ALL, TODAY, WEEK, MONTH
}

enum class HistorySortMode {
    NEWEST, OLDEST, FAVORITES, TYPE
}

private data class HistoryFilters(
    val category: ScanCategory?,
    val dateFilter: DateFilter,
    val sortMode: HistorySortMode,
    val onlyFavorites: Boolean
)

private data class SelectionFilters(
    val filters: HistoryFilters,
    val selectedIds: Set<Long>,
    val isSelectionMode: Boolean
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: ScanHistoryRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<ScanCategory?>(null)
    private val _selectedDateFilter = MutableStateFlow(DateFilter.ALL)
    private val _sortMode = MutableStateFlow(HistorySortMode.NEWEST)
    private val _showOnlyFavorites = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _isSelectionMode = MutableStateFlow(false)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val scansFlow = _searchQuery.debounce(SEARCH_DEBOUNCE_MS).flatMapLatest { query ->
        if (query.isBlank()) {
            repository.getAllScans()
        } else {
            repository.searchScans(query)
        }
    }

    private val filtersFlow: Flow<HistoryFilters> = combine(
        _selectedCategory,
        _selectedDateFilter,
        _sortMode,
        _showOnlyFavorites
    ) { category, dateFilter, sortMode, onlyFavorites ->
        HistoryFilters(
            category = category,
            dateFilter = dateFilter,
            sortMode = sortMode,
            onlyFavorites = onlyFavorites
        )
    }

    private val filteredScansFlow = combine(scansFlow, filtersFlow) { scans, filters ->
        filterAndSortScans(
            scans = scans,
            category = filters.category,
            dateFilter = filters.dateFilter,
            sortMode = filters.sortMode,
            onlyFavorites = filters.onlyFavorites
        )
    }

    private val allScansFlow = repository.getAllScans()

    private val selectionFlow = combine(
        filtersFlow,
        _selectedIds,
        _isSelectionMode
    ) { filters, selectedIds, isSelectionMode ->
        SelectionFilters(filters, selectedIds, isSelectionMode)
    }

    val uiState: StateFlow<HistoryUiState> = combine(
        filteredScansFlow,
        allScansFlow,
        _searchQuery,
        selectionFlow
    ) { filteredScans, allScans, searchQuery, selection ->
        val visibleIds = filteredScans.mapTo(mutableSetOf()) { it.id }
        val selectedIds = selection.selectedIds.intersect(visibleIds)
        val isSelectionMode = selection.isSelectionMode && selectedIds.isNotEmpty()
        if (selectedIds != selection.selectedIds) {
            _selectedIds.value = selectedIds
        }
        if (isSelectionMode != selection.isSelectionMode) {
            _isSelectionMode.value = isSelectionMode
        }
        HistoryUiState(
            scans = filteredScans,
            allScans = allScans,
            searchQuery = searchQuery,
            selectedCategory = selection.filters.category,
            selectedDateFilter = selection.filters.dateFilter,
            sortMode = selection.filters.sortMode,
            showOnlyFavorites = selection.filters.onlyFavorites,
            selectedIds = selectedIds,
            selectedScans = allScans.filter { it.id in selectedIds },
            isSelectionMode = isSelectionMode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: ScanCategory?) {
        _selectedCategory.value = category
    }

    fun onDateFilterSelected(filter: DateFilter) {
        _selectedDateFilter.value = filter
    }

    fun onSortModeSelected(sortMode: HistorySortMode) {
        _sortMode.value = sortMode
    }

    fun toggleFavoritesFilter() {
        _showOnlyFavorites.value = !_showOnlyFavorites.value
    }

    fun toggleFavorite(scan: ScanResult) {
        viewModelScope.launch {
            repository.updateFavorite(scan.id, !scan.isFavorite)
        }
    }

    fun updateNote(id: Long, note: String?) {
        viewModelScope.launch {
            repository.updateNote(id, note)
        }
    }

    fun deleteScan(scan: ScanResult) {
        viewModelScope.launch {
            repository.deleteScan(scan)
        }
    }

    fun restoreScan(scan: ScanResult) {
        viewModelScope.launch {
            repository.restoreScan(scan)
        }
    }

    fun restoreScans(scans: List<ScanResult>) {
        if (scans.isEmpty()) return
        viewModelScope.launch {
            repository.restoreScans(scans)
        }
    }

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        if (current.contains(id)) {
            val next = current - id
            _selectedIds.value = next
            if (next.isEmpty()) _isSelectionMode.value = false
        } else {
            _selectedIds.value = current + id
            _isSelectionMode.value = true
        }
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
        _isSelectionMode.value = false
    }

    fun deleteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) {
            clearSelection()
            return
        }
        viewModelScope.launch {
            repository.deleteScans(ids)
            clearSelection()
        }
    }

    fun favoriteSelected() {
        val ids = _selectedIds.value.toList()
        if (ids.isEmpty()) {
            clearSelection()
            return
        }
        viewModelScope.launch {
            repository.updateFavorites(ids, true)
            clearSelection()
        }
    }

    fun importScans(scans: List<ScanEntity>) {
        viewModelScope.launch {
            repository.insertScans(scans)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.deleteAllScans()
        }
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MS = 300L
    }
}
