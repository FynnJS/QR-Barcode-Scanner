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
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.ContentParser
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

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

private data class ScanSettings(
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = true,
    val scanCooldown: Long = 200L,
    val duplicateWindow: Long = 2_000L
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val repository: ScanHistoryRepository,
    private val settingsDataStore: SettingsDataStore,
    @param:ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var lastScanTime = 0L
    private var lastAcceptedValue: String? = null
    private var lastAcceptedTime = 0L
    private val isProcessing = AtomicBoolean(false)
    private val scanSettings = MutableStateFlow(ScanSettings())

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
        viewModelScope.launch {
            combine(
                settingsDataStore.hapticFeedbackFlow,
                settingsDataStore.soundFeedbackFlow,
                settingsDataStore.scanCooldownFlow,
                settingsDataStore.duplicateWindowFlow
            ) { haptic, sound, cooldown, duplicateWindow ->
                ScanSettings(
                    hapticFeedback = haptic,
                    soundFeedback = sound,
                    scanCooldown = cooldown,
                    duplicateWindow = duplicateWindow
                )
            }.collect { settings ->
                scanSettings.value = settings
            }
        }
    }

    fun onBarcodeScanned(rawValue: String, type: String) {
        val currentTime = System.currentTimeMillis()
        val currentSettings = scanSettings.value

        if (currentTime - lastScanTime < currentSettings.scanCooldown) return
        if (rawValue == lastAcceptedValue && currentTime - lastAcceptedTime < currentSettings.duplicateWindow) return
        if (!isProcessing.compareAndSet(false, true)) return

        viewModelScope.launch {
            var keepProcessingUntilDismissed = false

            try {
                val acceptedTime = System.currentTimeMillis()
                val acceptedSettings = scanSettings.value

                if (acceptedTime - lastScanTime < acceptedSettings.scanCooldown ||
                    rawValue == lastAcceptedValue && acceptedTime - lastAcceptedTime < acceptedSettings.duplicateWindow
                ) {
                    return@launch
                }

                lastScanTime = acceptedTime
                lastAcceptedValue = rawValue
                lastAcceptedTime = acceptedTime

                val (content, category) = withContext(Dispatchers.Default) {
                    ContentParser.parse(rawValue)
                }
                val result = ScanResult(
                    rawValue = rawValue,
                    type = readableBarcodeType(type),
                    content = content,
                    category = category
                )

                viewModelScope.launch(Dispatchers.Default) {
                    playFeedback(acceptedSettings)
                }

                if (!_uiState.value.isPrivateMode) {
                    withContext(Dispatchers.IO) {
                        repository.insertScan(result)
                    }
                }

                if (_uiState.value.isBatchMode) {
                    _uiState.update { it.copy(batchScanCount = it.batchScanCount + 1) }
                } else {
                    keepProcessingUntilDismissed = true
                    _uiState.update { it.copy(lastScanResult = result) }
                }
            } finally {
                if (!keepProcessingUntilDismissed) {
                    isProcessing.set(false)
                }
            }
        }
    }

    fun scanFromGallery(uri: Uri) {
        viewModelScope.launch {
            val noQrFoundLabel = appContext.getString(R.string.no_qr_found)
            val image = try {
                withContext(Dispatchers.IO) {
                    InputImage.fromFilePath(appContext, uri)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }

            if (image == null) {
                _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
                return@launch
            }

            try {
                val barcodes = processImage(image)
                val barcode = selectFirstBarcodeWithValue(barcodes) { it.rawValue }
                val rawValue = barcode?.rawValue
                if (rawValue != null) {
                    onBarcodeScanned(rawValue, barcode.format.toString())
                } else {
                    _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = noQrFoundLabel) }
            }
        }
    }

    private suspend fun processImage(image: InputImage): List<Barcode> =
        suspendCancellableCoroutine { continuation ->
            barcodeScanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (continuation.isActive) {
                        continuation.resume(barcodes)
                    }
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
        }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun onDismissBottomSheet() {
        _uiState.update { it.copy(lastScanResult = null) }
        isProcessing.set(false)
    }

    fun toggleTorch() {
        if (_uiState.value.isFrontCamera) {
            _uiState.update { it.copy(errorMessage = appContext.getString(R.string.torch_error_front_camera)) }
        } else {
            _uiState.update { it.copy(isTorchEnabled = !it.isTorchEnabled) }
        }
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

    override fun onCleared() {
        barcodeScanner.close()
        super.onCleared()
    }

    private fun playFeedback(settings: ScanSettings) {
        if (settings.hapticFeedback) {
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
        if (settings.soundFeedback) {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 40).apply {
                try {
                    startTone(ToneGenerator.TONE_PROP_BEEP, 80)
                } finally {
                    release()
                }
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
