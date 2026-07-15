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
    val qrBitmap: Bitmap? = null,
    val errors: Map<String, Int?> = emptyMap(),
    val isGenerating: Boolean = false
)

enum class QrTypeEnum {
    TEXT, URL, WIFI, CONTACT, EMAIL, PHONE
}

@HiltViewModel
class GeneratorViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    private val urlRegex = "^(https?://)?([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$".toRegex()
    private val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$".toRegex()
    private val phoneRegex = "^\\+?[0-9\\s\\-\\(\\)]{6,20}$".toRegex()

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
                    state.selectedType
                )
            }
            .distinctUntilChanged()
            .debounce(400L)
            .onEach { 
                validateAndGenerate()
            }
            .launchIn(viewModelScope)
    }

    private fun validateAndGenerate() {
        val state = _uiState.value
        val errors = mutableMapOf<String, Int?>()
        
        val hasContent = when (state.selectedType) {
            QrTypeEnum.TEXT -> state.inputText.isNotBlank()
            QrTypeEnum.URL -> {
                if (state.inputText.isBlank()) {
                    false
                } else if (!urlRegex.matches(state.inputText)) {
                    errors["url"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_url
                    false
                } else true
            }
            QrTypeEnum.WIFI -> {
                if (state.wifiSsid.isBlank()) {
                    false
                } else true
            }
            QrTypeEnum.CONTACT -> {
                var valid = state.contactFirstName.isNotBlank()
                if (state.contactPhone.isNotBlank() && !phoneRegex.matches(state.contactPhone)) {
                    errors["contactPhone"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_phone
                    valid = false
                }
                if (state.contactEmail.isNotBlank() && !emailRegex.matches(state.contactEmail)) {
                    errors["contactEmail"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_email
                    valid = false
                }
                valid
            }
            QrTypeEnum.EMAIL -> {
                if (state.emailRecipient.isBlank()) {
                    false
                } else if (!emailRegex.matches(state.emailRecipient)) {
                    errors["email"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_email
                    false
                } else true
            }
            QrTypeEnum.PHONE -> {
                if (state.phoneNumber.isBlank()) {
                    false
                } else if (!phoneRegex.matches(state.phoneNumber)) {
                    errors["phone"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_phone
                    false
                } else true
            }
        }

        _uiState.update { it.copy(errors = errors) }

        if (hasContent && errors.isEmpty()) {
            generateQr(state)
        } else {
            _uiState.update { it.copy(qrBitmap = null) }
        }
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

    fun onTypeChanged(type: QrTypeEnum) {
        _uiState.update { it.copy(selectedType = type, errors = emptyMap()) }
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
                size = 768,
                foregroundColor = Color.BLACK,
                backgroundColor = Color.WHITE,
                isDots = false,
                errorCorrectionLevel = ErrorCorrectionLevel.M
            )
            _uiState.update { it.copy(qrBitmap = bitmap) }
        }
    }
}
