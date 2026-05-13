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
    val showOnlyFavorites: Boolean = false
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: ScanHistoryRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<ScanCategory?>(null)
    private val _showOnlyFavorites = MutableStateFlow(false)

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState> = combine(
        _searchQuery.debounce(300L),
        _selectedCategory,
        _showOnlyFavorites
    ) { query, category, onlyFavorites ->
        Triple(query, category, onlyFavorites)
    }.flatMapLatest { (query, category, onlyFavorites) ->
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
        }.map { 
            HistoryUiState(
                scans = it,
                searchQuery = query,
                selectedCategory = category,
                showOnlyFavorites = onlyFavorites
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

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
            repository.updateScan(scan.copy(isFavorite = !scan.isFavorite))
        }
    }

    fun deleteScan(scan: ScanResult) {
        viewModelScope.launch {
            repository.deleteScan(scan)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.deleteAllScans()
        }
    }
}
