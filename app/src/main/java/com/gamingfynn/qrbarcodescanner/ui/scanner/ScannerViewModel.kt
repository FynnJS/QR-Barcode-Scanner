package com.gamingfynn.qrbarcodescanner.ui.scanner

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val lastScanResult: ScanResult? = null,
    val isTorchEnabled: Boolean = false,
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val isBatchMode: Boolean = false,
    val isPrivateMode: Boolean = false,
    val batchScanCount: Int = 0,
    val errorMessage: String? = null
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val scanDao: ScanDao,
    private val settingsDataStore: SettingsDataStore,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var lastScanTime = 0L
    private var lastAcceptedValue: String? = null
    private var lastAcceptedTime = 0L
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
        viewModelScope.launch {
            settingsDataStore.privateModeFlow.collect { privateMode ->
                _uiState.update { it.copy(isPrivateMode = privateMode) }
            }
        }
    }

    fun onBarcodeScanned(rawValue: String, type: String) {
        if (isProcessing) return
        
        viewModelScope.launch {
            val cooldown = settingsDataStore.scanCooldownFlow.first()
            val duplicateWindow = settingsDataStore.duplicateWindowFlow.first()
            val currentTime = System.currentTimeMillis()
            
            if (currentTime - lastScanTime < cooldown) return@launch
            if (rawValue == lastAcceptedValue && currentTime - lastAcceptedTime < duplicateWindow) return@launch
            
            isProcessing = true
            lastScanTime = currentTime
            lastAcceptedValue = rawValue
            lastAcceptedTime = currentTime
            
            val (content, category) = ContentParser.parse(rawValue)
            val result = ScanResult(
                rawValue = rawValue,
                type = readableBarcodeType(type),
                content = content,
                category = category
            )

            playFeedback()
            
            if (_uiState.value.isBatchMode) {
                // In Batch Mode, we don't show the sheet, just save and update count
                _uiState.update { it.copy(batchScanCount = it.batchScanCount + 1) }
                isProcessing = false // Allow next scan immediately (or after cooldown)
            } else {
                _uiState.update { it.copy(lastScanResult = result) }
            }
            
            if (!_uiState.value.isPrivateMode) {
                scanDao.insertScan(
                    ScanEntity(
                        rawValue = rawValue,
                        type = result.type,
                        timestamp = result.timestamp,
                        category = category.name
                    )
                )
            }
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

    private suspend fun playFeedback() {
        if (settingsDataStore.hapticFeedbackFlow.first()) {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(45L)
            }
        }
        if (settingsDataStore.soundFeedbackFlow.first()) {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 40).apply {
                startTone(ToneGenerator.TONE_PROP_BEEP, 80)
                release()
            }
        }
    }

    private fun readableBarcodeType(type: String): String {
        return when (type) {
            Barcode.FORMAT_QR_CODE.toString() -> "QR_CODE"
            Barcode.FORMAT_AZTEC.toString() -> "AZTEC"
            Barcode.FORMAT_CODABAR.toString() -> "CODABAR"
            Barcode.FORMAT_CODE_39.toString() -> "CODE_39"
            Barcode.FORMAT_CODE_93.toString() -> "CODE_93"
            Barcode.FORMAT_CODE_128.toString() -> "CODE_128"
            Barcode.FORMAT_DATA_MATRIX.toString() -> "DATA_MATRIX"
            Barcode.FORMAT_EAN_8.toString() -> "EAN_8"
            Barcode.FORMAT_EAN_13.toString() -> "EAN_13"
            Barcode.FORMAT_ITF.toString() -> "ITF"
            Barcode.FORMAT_PDF417.toString() -> "PDF417"
            Barcode.FORMAT_UPC_A.toString() -> "UPC_A"
            Barcode.FORMAT_UPC_E.toString() -> "UPC_E"
            else -> type
        }
    }
}
