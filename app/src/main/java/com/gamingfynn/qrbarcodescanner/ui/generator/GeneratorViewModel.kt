package com.gamingfynn.qrbarcodescanner.ui.generator

import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.util.QrBitmapGenerator
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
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
    val contactFirstName: String = "",
    val contactLastName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactOrg: String = "",
    val emailRecipient: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val phoneNumber: String = "",
    val selectedType: QrTypeEnum = QrTypeEnum.TEXT,
    val size: Int = 768,
    val qrBitmap: Bitmap? = null,
    val foregroundColor: Int = Color.BLACK,
    val backgroundColor: Int = Color.WHITE,
    val isDots: Boolean = false,
    val errorCorrectionLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M,
    val isGenerating: Boolean = false
)

enum class QrTypeEnum {
    TEXT, URL, WIFI, CONTACT, EMAIL, PHONE
}

@HiltViewModel
class GeneratorViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    init {
        @OptIn(FlowPreview::class)
        _uiState
            .map { state ->
                // generationKey includes all parameters that affect the QR code
                listOf(
                    state.inputText, state.wifiSsid, state.wifiPassword, state.wifiEncryption,
                    state.contactFirstName, state.contactLastName, state.contactPhone,
                    state.contactEmail, state.contactOrg, state.emailRecipient,
                    state.emailSubject, state.emailBody, state.phoneNumber,
                    state.selectedType, state.size, state.foregroundColor,
                    state.backgroundColor, state.isDots, state.errorCorrectionLevel
                )
            }
            .distinctUntilChanged()
            .debounce(400L)
            .onEach { 
                val state = _uiState.value
                val hasContent = when (state.selectedType) {
                    QrTypeEnum.TEXT, QrTypeEnum.URL -> state.inputText.isNotBlank()
                    QrTypeEnum.WIFI -> state.wifiSsid.isNotBlank()
                    QrTypeEnum.CONTACT -> state.contactFirstName.isNotBlank()
                    QrTypeEnum.EMAIL -> state.emailRecipient.isNotBlank()
                    QrTypeEnum.PHONE -> state.phoneNumber.isNotBlank()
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

    fun onContactFirstNameChanged(name: String) {
        _uiState.update { it.copy(contactFirstName = name) }
    }

    fun onContactLastNameChanged(name: String) {
        _uiState.update { it.copy(contactLastName = name) }
    }

    fun onContactPhoneChanged(phone: String) {
        _uiState.update { it.copy(contactPhone = phone) }
    }

    fun onContactEmailChanged(email: String) {
        _uiState.update { it.copy(contactEmail = email) }
    }

    fun onContactOrgChanged(org: String) {
        _uiState.update { it.copy(contactOrg = org) }
    }

    fun onEmailRecipientChanged(recipient: String) {
        _uiState.update { it.copy(emailRecipient = recipient) }
    }

    fun onEmailSubjectChanged(subject: String) {
        _uiState.update { it.copy(emailSubject = subject) }
    }

    fun onEmailBodyChanged(body: String) {
        _uiState.update { it.copy(emailBody = body) }
    }

    fun onPhoneNumberChanged(phone: String) {
        _uiState.update { it.copy(phoneNumber = phone) }
    }

    fun onSizeChanged(size: Int) {
        _uiState.update { it.copy(size = size) }
    }

    fun onTypeChanged(type: QrTypeEnum) {
        _uiState.update { it.copy(selectedType = type) }
    }

    fun onColorChanged(foreground: Int, background: Int) {
        _uiState.update { it.copy(foregroundColor = foreground, backgroundColor = background) }
    }

    fun toggleDots() {
        _uiState.update { it.copy(isDots = !it.isDots) }
    }

    fun onErrorCorrectionChanged(level: ErrorCorrectionLevel) {
        _uiState.update { it.copy(errorCorrectionLevel = level) }
    }

    private fun generateQr(state: GeneratorUiState) {
        viewModelScope.launch(Dispatchers.Default) {
            val qrType = when (state.selectedType) {
                QrTypeEnum.TEXT -> QrType.Text(state.inputText)
                QrTypeEnum.URL -> QrType.Url(state.inputText)
                QrTypeEnum.WIFI -> QrType.Wifi(state.wifiSsid, state.wifiPassword, state.wifiEncryption)
                QrTypeEnum.CONTACT -> QrType.Contact(
                    state.contactFirstName, state.contactLastName,
                    state.contactPhone, state.contactEmail, state.contactOrg
                )
                QrTypeEnum.EMAIL -> QrType.Email(state.emailRecipient, state.emailSubject, state.emailBody)
                QrTypeEnum.PHONE -> QrType.Phone(state.phoneNumber)
            }
            val bitmap = QrBitmapGenerator.generate(
                qrType = qrType,
                size = state.size,
                foregroundColor = state.foregroundColor,
                backgroundColor = state.backgroundColor,
                isDots = state.isDots,
                errorCorrectionLevel = state.errorCorrectionLevel
            )
            _uiState.update { it.copy(qrBitmap = bitmap) }
        }
    }
}
