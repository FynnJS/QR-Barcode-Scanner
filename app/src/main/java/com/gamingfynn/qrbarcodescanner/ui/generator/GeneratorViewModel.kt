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

import com.google.zxing.BarcodeFormat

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
    val selectedCategory: GeneratorCategory = GeneratorCategory.QR,
    val barcodeFormat: BarcodeFormat = BarcodeFormat.CODE_128,
    val qrBitmap: Bitmap? = null,
    val errors: Map<String, Int?> = emptyMap(),
    val isGenerating: Boolean = false
)

enum class QrTypeEnum {
    TEXT, URL, WIFI, CONTACT, EMAIL, PHONE, BARCODE
}

enum class GeneratorCategory {
    QR, BARCODE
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
                    state.selectedType, state.selectedCategory, state.barcodeFormat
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
            QrTypeEnum.BARCODE -> {
                if (state.inputText.isBlank()) {
                    false
                } else {
                    val isValid = validateBarcode(state.inputText, state.barcodeFormat)
                    if (!isValid) {
                        errors["barcode"] = com.gamingfynn.qrbarcodescanner.R.string.error_invalid_barcode
                    }
                    isValid
                }
            }
        }

        _uiState.update { it.copy(errors = errors) }

        if (hasContent && errors.isEmpty()) {
            generateQr(state)
        } else {
            _uiState.update { it.copy(qrBitmap = null) }
        }
    }

    private fun validateBarcode(content: String, format: BarcodeFormat): Boolean {
        return when (format) {
            BarcodeFormat.EAN_13 -> content.length == 13 && content.all { it.isDigit() }
            BarcodeFormat.EAN_8 -> content.length == 8 && content.all { it.isDigit() }
            BarcodeFormat.UPC_A -> content.length == 12 && content.all { it.isDigit() }
            BarcodeFormat.CODE_39, BarcodeFormat.CODE_128, BarcodeFormat.ITF, BarcodeFormat.CODABAR -> content.isNotBlank()
            else -> content.isNotBlank()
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

    fun onCategoryChanged(category: GeneratorCategory) {
        _uiState.update { 
            it.copy(
                selectedCategory = category,
                selectedType = if (category == GeneratorCategory.BARCODE) QrTypeEnum.BARCODE else QrTypeEnum.TEXT,
                inputText = "",
                wifiSsid = "",
                wifiPassword = "",
                contactFirstName = "",
                contactLastName = "",
                contactPhone = "",
                contactEmail = "",
                contactOrg = "",
                emailRecipient = "",
                emailSubject = "",
                emailBody = "",
                phoneNumber = "",
                errors = emptyMap(),
                qrBitmap = null
            )
        }
    }

    fun onBarcodeFormatChanged(format: BarcodeFormat) {
        _uiState.update { it.copy(barcodeFormat = format, errors = emptyMap()) }
    }

    private var generationToken = 0L

    private fun generateQr(state: GeneratorUiState) {
        val token = ++generationToken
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
                QrTypeEnum.BARCODE -> QrType.Barcode(state.inputText, state.barcodeFormat)
            }
            val bitmap = QrBitmapGenerator.generate(
                qrType = qrType,
                size = 768,
                foregroundColor = Color.BLACK,
                backgroundColor = Color.WHITE,
                isDots = false,
                errorCorrectionLevel = ErrorCorrectionLevel.M
            )
            if (token == generationToken) {
                _uiState.update { it.copy(qrBitmap = bitmap) }
            }
        }
    }
}
