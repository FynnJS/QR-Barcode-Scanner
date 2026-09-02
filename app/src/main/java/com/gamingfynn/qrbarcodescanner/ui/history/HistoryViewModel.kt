package com.gamingfynn.qrbarcodescanner.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import javax.inject.Inject

data class HistoryUiState(
    val scans: List<ScanResult> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ScanCategory? = null,
    val selectedDateFilter: DateFilter = DateFilter.ALL,
    val sortMode: HistorySortMode = HistorySortMode.NEWEST,
    val showOnlyFavorites: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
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
    val onlyFavorites: Boolean,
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
    private val scansFlow = _searchQuery.debounce(300L).flatMapLatest { query ->
            if (query.isBlank()) {
                repository.getAllScans()
            } else {
                repository.searchScans(query)
            }
        }

    private val filtersFlow = combine(
        _selectedCategory,
        _selectedDateFilter,
        _sortMode,
        _showOnlyFavorites,
        _selectedIds,
        _isSelectionMode
    ) { values ->
        HistoryFilters(
            category = values[0] as ScanCategory?,
            dateFilter = values[1] as DateFilter,
            sortMode = values[2] as HistorySortMode,
            onlyFavorites = values[3] as Boolean,
            selectedIds = values[4] as Set<Long>,
            isSelectionMode = values[5] as Boolean
        )
    }

    val uiState: StateFlow<HistoryUiState> = combine(scansFlow, filtersFlow) { scans, filters ->
        withContext(Dispatchers.Default) {
            val cutoff = cutoffFor(filters.dateFilter)
            val filteredScans = scans.filter { scan ->
                (filters.category == null || scan.category == filters.category) &&
                        (cutoff == null || scan.timestamp >= cutoff) &&
                        (!filters.onlyFavorites || scan.isFavorite)
            }.sortedWith(comparatorFor(filters.sortMode))
            HistoryUiState(
                scans = filteredScans,
                searchQuery = _searchQuery.value,
                selectedCategory = filters.category,
                selectedDateFilter = filters.dateFilter,
                sortMode = filters.sortMode,
                showOnlyFavorites = filters.onlyFavorites,
                selectedIds = filters.selectedIds,
                isSelectionMode = filters.isSelectionMode
            )
        }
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
        viewModelScope.launch {
            repository.deleteScans(_selectedIds.value.toList())
            clearSelection()
        }
    }

    fun favoriteSelected() {
        viewModelScope.launch {
            repository.updateFavorites(_selectedIds.value.toList(), true)
            clearSelection()
        }
    }

    fun importScans(scans: List<com.gamingfynn.qrbarcodescanner.data.db.ScanEntity>) {
        viewModelScope.launch {
            repository.insertScans(scans)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.deleteAllScans()
        }
    }

    private fun cutoffFor(filter: DateFilter): Long? {
        if (filter == DateFilter.ALL) return null
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            when (filter) {
                DateFilter.TODAY -> Unit
                DateFilter.WEEK -> add(Calendar.DAY_OF_YEAR, -6)
                DateFilter.MONTH -> add(Calendar.DAY_OF_YEAR, -29)
                DateFilter.ALL -> Unit
            }
        }
        return calendar.timeInMillis
    }

    private fun comparatorFor(sortMode: HistorySortMode): Comparator<ScanResult> {
        return when (sortMode) {
            HistorySortMode.NEWEST -> compareByDescending { it.timestamp }
            HistorySortMode.OLDEST -> compareBy { it.timestamp }
            HistorySortMode.FAVORITES -> compareByDescending<ScanResult> { it.isFavorite }.thenByDescending { it.timestamp }
            HistorySortMode.TYPE -> compareBy<ScanResult> { it.category.name }.thenByDescending { it.timestamp }
        }
    }
}
