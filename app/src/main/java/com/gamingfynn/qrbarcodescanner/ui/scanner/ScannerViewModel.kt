package com.gamingfynn.qrbarcodescanner.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.ContentParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val lastScanResult: ScanResult? = null,
    val isTorchEnabled: Boolean = false,
    val zoomRatio: Float = 1f,
    val isBatchMode: Boolean = false,
    val batchScanCount: Int = 0
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val scanDao: ScanDao,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var lastScanTime = 0L
    private var isProcessing = false

    init {
        viewModelScope.launch {
            settingsDataStore.batchModeFlow.collect { isBatch ->
                _uiState.update { it.copy(isBatchMode = isBatch) }
            }
        }
    }

    fun onBarcodeScanned(rawValue: String, type: String) {
        if (isProcessing) return
        
        viewModelScope.launch {
            val cooldown = settingsDataStore.scanCooldownFlow.first()
            val currentTime = System.currentTimeMillis()
            
            if (currentTime - lastScanTime < cooldown) return@launch
            
            isProcessing = true
            lastScanTime = currentTime
            
            val (content, category) = ContentParser.parse(rawValue)
            val result = ScanResult(
                rawValue = rawValue,
                type = type,
                content = content,
                category = category
            )
            
            if (_uiState.value.isBatchMode) {
                // In Batch Mode, we don't show the sheet, just save and update count
                _uiState.update { it.copy(batchScanCount = it.batchScanCount + 1) }
                isProcessing = false // Allow next scan immediately (or after cooldown)
            } else {
                _uiState.update { it.copy(lastScanResult = result) }
            }
            
            // Save to DB
            scanDao.insertScan(
                ScanEntity(
                    rawValue = rawValue,
                    type = type,
                    timestamp = result.timestamp,
                    category = category.name
                )
            )
        }
    }

    fun onDismissBottomSheet() {
        _uiState.update { it.copy(lastScanResult = null) }
        isProcessing = false
    }

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchEnabled = !it.isTorchEnabled) }
    }

    fun toggleBatchMode() {
        viewModelScope.launch {
            val next = !_uiState.value.isBatchMode
            settingsDataStore.setBatchMode(next)
            if (!next) {
                _uiState.update { it.copy(batchScanCount = 0) }
            }
        }
    }

    fun onZoomChanged(ratio: Float) {
        _uiState.update { it.copy(zoomRatio = ratio) }
    }
}
