package com.gamingfynn.qrbarcodescanner.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
    val scans: List<ScanResult> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: ScanCategory? = null,
    val showOnlyFavorites: Boolean = false,
    val selectedIds: Set<Long> = emptySet(),
    val isSelectionMode: Boolean = false
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: ScanHistoryRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<ScanCategory?>(null)
    private val _showOnlyFavorites = MutableStateFlow(false)
    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _isSelectionMode = MutableStateFlow(false)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState> = combine(
        _searchQuery.debounce(300L),
        _selectedCategory,
        _showOnlyFavorites,
        _selectedIds,
        _isSelectionMode
    ) { query, category, onlyFavorites, selectedIds, isSelectionMode ->
        val baseFlow = if (query.isBlank()) {
            repository.getAllScans()
        } else {
            repository.searchScans(query)
        }
        
        baseFlow.map { list ->
            list.filter { scan ->
                (category == null || scan.category == category) &&
                (!onlyFavorites || scan.isFavorite)
            }
        }.map { filteredList ->
            HistoryUiState(
                scans = filteredList,
                searchQuery = query,
                selectedCategory = category,
                showOnlyFavorites = onlyFavorites,
                selectedIds = selectedIds,
                isSelectionMode = isSelectionMode
            )
        }
    }.flatMapLatest { it }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: ScanCategory?) {
        _selectedCategory.value = category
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
}
