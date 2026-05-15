package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.ContentParser
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val lastScanResult: ScanResult? = null,
    val isTorchEnabled: Boolean = false,
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val isBatchMode: Boolean = false,
    val batchScanCount: Int = 0,
    val errorMessage: String? = null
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

    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_ALL_FORMATS)
            .build()
    )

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

    fun scanFromGallery(context: Context, uri: Uri, noQrFoundLabel: String) {
        viewModelScope.launch {
            try {
                val image = InputImage.fromFilePath(context, uri)
                barcodeScanner.process(image)
                    .addOnSuccessListener { barcodes ->
                        if (barcodes.isNotEmpty()) {
                            val barcode = barcodes[0]
                            barcode.rawValue?.let { onBarcodeScanned(it, barcode.format.toString()) }
                        } else {
                            _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
                        }
                    }
                    .addOnFailureListener {
                        _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
                    }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onDismissBottomSheet() {
        _uiState.update { it.copy(lastScanResult = null) }
        isProcessing = false
    }

    fun toggleTorch() {
        _uiState.update { it.copy(isTorchEnabled = !it.isTorchEnabled) }
    }

    fun toggleCamera() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera, isTorchEnabled = false) }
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
