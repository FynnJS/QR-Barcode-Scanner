package com.gamingfynn.qrbarcodescanner.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.ContentParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val lastScanResult: ScanResult? = null,
    val isTorchEnabled: Boolean = false,
    val zoomRatio: Float = 1f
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

    fun onBarcodeScanned(rawValue: String, type: String) {
        if (isProcessing) return
        
        viewModelScope.launch {
            val cooldown = settingsDataStore.scanCooldownFlow.first()
            val currentTime = System.currentTimeMillis()
            
            if (currentTime - lastScanTime < cooldown) return@launch
            
            isProcessing = true
            lastScanTime = currentTime
            val content = ContentParser.parse(rawValue)
            val result = ScanResult(rawValue = rawValue, type = type, content = content)
            
            _uiState.value = _uiState.value.copy(lastScanResult = result)
            
            // Save to DB in background
            launch {
                scanDao.insertScan(
                    ScanEntity(
                        rawValue = rawValue,
                        type = type,
                        timestamp = result.timestamp
                    )
                )
            }
        }
    }

    fun onDismissBottomSheet() {
        _uiState.value = _uiState.value.copy(lastScanResult = null)
        isProcessing = false
    }

    fun toggleTorch() {
        _uiState.value = _uiState.value.copy(isTorchEnabled = !_uiState.value.isTorchEnabled)
    }

    fun onZoomChanged(ratio: Float) {
        _uiState.value = _uiState.value.copy(zoomRatio = ratio)
    }
}
