package com.gamingfynn.qrbarcodescanner.ui.generator

import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.util.QrBitmapGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.gamingfynn.qrbarcodescanner.domain.model.QrType

data class GeneratorUiState(
    val inputText: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiEncryption: String = "WPA",
    val selectedType: QrTypeEnum = QrTypeEnum.TEXT,
    val qrBitmap: Bitmap? = null,
    val foregroundColor: Int = Color.BLACK,
    val backgroundColor: Int = Color.WHITE,
    val size: Int = 512,
    val isGenerating: Boolean = false
)

enum class QrTypeEnum {
    TEXT, WIFI, URL
}

@HiltViewModel
class GeneratorViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    init {
        @OptIn(FlowPreview::class)
        _uiState
            .debounce(300L)
            .onEach { state ->
                val hasContent = when (state.selectedType) {
                    QrTypeEnum.TEXT, QrTypeEnum.URL -> state.inputText.isNotBlank()
                    QrTypeEnum.WIFI -> state.wifiSsid.isNotBlank()
                }
                if (hasContent) {
                    generateQr(state)
                } else {
                    _uiState.update { it.copy(qrBitmap = null) }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onTextChanged(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onWifiSsidChanged(ssid: String) {
        _uiState.update { it.copy(wifiSsid = ssid) }
    }

    fun onWifiPasswordChanged(password: String) {
        _uiState.update { it.copy(wifiPassword = password) }
    }

    fun onWifiEncryptionChanged(encryption: String) {
        _uiState.update { it.copy(wifiEncryption = encryption) }
    }

    fun onTypeChanged(type: QrTypeEnum) {
        _uiState.update { it.copy(selectedType = type) }
    }

    fun onColorChanged(foreground: Int, background: Int) {
        _uiState.update { it.copy(foregroundColor = foreground, backgroundColor = background) }
    }

    fun onSizeChanged(size: Int) {
        _uiState.update { it.copy(size = size) }
    }

    private fun generateQr(state: GeneratorUiState) {
        viewModelScope.launch {
            val qrType = when (state.selectedType) {
                QrTypeEnum.TEXT -> QrType.Text(state.inputText)
                QrTypeEnum.URL -> QrType.Url(state.inputText)
                QrTypeEnum.WIFI -> QrType.Wifi(state.wifiSsid, state.wifiPassword, state.wifiEncryption)
            }
            val bitmap = QrBitmapGenerator.generate(
                qrType = qrType,
                size = state.size,
                foregroundColor = state.foregroundColor,
                backgroundColor = state.backgroundColor
            )
            _uiState.update { it.copy(qrBitmap = bitmap) }
        }
    }
}
