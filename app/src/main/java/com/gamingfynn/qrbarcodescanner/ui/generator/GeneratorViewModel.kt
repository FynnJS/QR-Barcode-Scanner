package com.gamingfynn.qrbarcodescanner.ui.generator

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.gamingfynn.qrbarcodescanner.util.QrCodeGenerator
import com.gamingfynn.qrbarcodescanner.util.QrPayloadBuilder
import com.google.zxing.BarcodeFormat
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import javax.inject.Inject

const val WIFI_ENCRYPTION_WPA = "WPA"
const val WIFI_ENCRYPTION_WEP = "WEP"
const val WIFI_ENCRYPTION_OPEN = "NOPASS"

data class GeneratorUiState(
    val inputText: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiEncryption: String = WIFI_ENCRYPTION_WPA,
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
    val isGenerating: Boolean = false,
    val generationError: Int? = null
)

enum class QrTypeEnum {
    TEXT, URL, WIFI, CONTACT, EMAIL, PHONE, BARCODE
}

enum class GeneratorCategory {
    QR, BARCODE
}

private data class GenerationRequest(
    val inputText: String,
    val wifiSsid: String,
    val wifiPassword: String,
    val wifiEncryption: String,
    val contactFirstName: String,
    val contactLastName: String,
    val contactPhone: String,
    val contactEmail: String,
    val contactOrg: String,
    val emailRecipient: String,
    val emailSubject: String,
    val emailBody: String,
    val phoneNumber: String,
    val selectedType: QrTypeEnum,
    val selectedCategory: GeneratorCategory,
    val barcodeFormat: BarcodeFormat
)

private fun GeneratorUiState.toGenerationRequest() = GenerationRequest(
    inputText = inputText,
    wifiSsid = wifiSsid,
    wifiPassword = wifiPassword,
    wifiEncryption = wifiEncryption,
    contactFirstName = contactFirstName,
    contactLastName = contactLastName,
    contactPhone = contactPhone,
    contactEmail = contactEmail,
    contactOrg = contactOrg,
    emailRecipient = emailRecipient,
    emailSubject = emailSubject,
    emailBody = emailBody,
    phoneNumber = phoneNumber,
    selectedType = selectedType,
    selectedCategory = selectedCategory,
    barcodeFormat = barcodeFormat
)

@HiltViewModel
class GeneratorViewModel @Inject constructor(
    private val qrGenerator: QrCodeGenerator
) : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    private val generationRequests = Channel<GenerationRequest>(Channel.CONFLATED)

    private val bareDomainRegex = Regex("^([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(/.*)?$")
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")
    private val phoneRegex = Regex("^\\+?[0-9\\s\\-()]{6,20}$")

    init {
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            generationRequests
                .receiveAsFlow()
                .debounce(GENERATION_DEBOUNCE_MS)
                .collectLatest { request ->
                    validateAndGenerate(request)
                }
        }
    }

    private suspend fun validateAndGenerate(request: GenerationRequest) {
        val errors = mutableMapOf<String, Int?>()
        val qrType = when (request.selectedType) {
            QrTypeEnum.TEXT -> request.inputText.takeIf { it.isNotBlank() }?.let { QrType.Text(it) }
            QrTypeEnum.URL -> validateUrl(request, errors)
            QrTypeEnum.WIFI -> request.wifiSsid.takeIf { it.isNotBlank() }?.let {
                QrType.Wifi(request.wifiSsid, request.wifiPassword, request.wifiEncryption)
            }
            QrTypeEnum.CONTACT -> validateContact(request, errors)
            QrTypeEnum.EMAIL -> validateEmail(request, errors)
            QrTypeEnum.PHONE -> validatePhone(request, errors)
            QrTypeEnum.BARCODE -> validateBarcodeRequest(request, errors)
        }?.takeIf { errors.isEmpty() }

        if (qrType == null) {
            _uiState.update {
                it.copy(
                    errors = errors,
                    qrBitmap = null,
                    isGenerating = false,
                    generationError = null
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                errors = emptyMap(),
                isGenerating = true,
                generationError = null
            )
        }

        val bitmap = qrGenerator.generate(qrType)
        _uiState.update { state ->
            if (state.toGenerationRequest() != request) {
                state
            } else if (bitmap == null) {
                state.copy(
                    qrBitmap = null,
                    isGenerating = false,
                    generationError = R.string.error_content_too_long
                )
            } else {
                state.copy(
                    qrBitmap = bitmap,
                    isGenerating = false,
                    generationError = null
                )
            }
        }
    }

    private fun validateUrl(request: GenerationRequest, errors: MutableMap<String, Int?>): QrType? {
        val input = request.inputText.trim()
        if (input.isEmpty()) return null
        val hasWhitespace = input.any { it.isWhitespace() }
        val isValid = if (QrPayloadBuilder.hasUriScheme(input)) {
            !hasWhitespace && input.substringAfter(':').trimStart('/').isNotBlank()
        } else {
            !hasWhitespace && bareDomainRegex.matches(input)
        }
        if (!isValid) {
            errors["url"] = R.string.error_invalid_url
            return null
        }
        return QrType.Url(input)
    }

    private fun validateContact(request: GenerationRequest, errors: MutableMap<String, Int?>): QrType? {
        var valid = request.contactFirstName.isNotBlank()
        if (request.contactPhone.isNotBlank() && !phoneRegex.matches(request.contactPhone.trim())) {
            errors["contactPhone"] = R.string.error_invalid_phone
            valid = false
        }
        if (request.contactEmail.isNotBlank() && !emailRegex.matches(request.contactEmail.trim())) {
            errors["contactEmail"] = R.string.error_invalid_email
            valid = false
        }
        return if (valid) {
            QrType.Contact(
                firstName = request.contactFirstName,
                lastName = request.contactLastName,
                phone = request.contactPhone,
                email = request.contactEmail,
                organization = request.contactOrg
            )
        } else {
            null
        }
    }

    private fun validateEmail(request: GenerationRequest, errors: MutableMap<String, Int?>): QrType? {
        val recipient = request.emailRecipient.trim()
        if (recipient.isEmpty()) return null
        if (!emailRegex.matches(recipient)) {
            errors["email"] = R.string.error_invalid_email
            return null
        }
        return QrType.Email(recipient, request.emailSubject, request.emailBody)
    }

    private fun validatePhone(request: GenerationRequest, errors: MutableMap<String, Int?>): QrType? {
        val number = request.phoneNumber.trim()
        if (number.isEmpty()) return null
        if (!phoneRegex.matches(number)) {
            errors["phone"] = R.string.error_invalid_phone
            return null
        }
        return QrType.Phone(number)
    }

    private fun validateBarcodeRequest(request: GenerationRequest, errors: MutableMap<String, Int?>): QrType? {
        val content = request.inputText
        if (content.isBlank()) return null
        if (!validateBarcode(content, request.barcodeFormat)) {
            errors["barcode"] = R.string.error_invalid_barcode
            return null
        }
        return QrType.Barcode(content, request.barcodeFormat)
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

    fun onTextChanged(text: String) = updateStateAndRequest { it.copy(inputText = text) }

    fun onWifiSsidChanged(ssid: String) = updateStateAndRequest { it.copy(wifiSsid = ssid) }

    fun onWifiPasswordChanged(password: String) = updateStateAndRequest { it.copy(wifiPassword = password) }

    fun onWifiEncryptionChanged(encryption: String) = updateStateAndRequest {
        it.copy(wifiEncryption = encryption, errors = emptyMap(), generationError = null)
    }

    fun onContactFirstNameChanged(name: String) = updateStateAndRequest { it.copy(contactFirstName = name) }

    fun onContactLastNameChanged(name: String) = updateStateAndRequest { it.copy(contactLastName = name) }

    fun onContactPhoneChanged(phone: String) = updateStateAndRequest { it.copy(contactPhone = phone) }

    fun onContactEmailChanged(email: String) = updateStateAndRequest { it.copy(contactEmail = email) }

    fun onContactOrgChanged(org: String) = updateStateAndRequest { it.copy(contactOrg = org) }

    fun onEmailRecipientChanged(recipient: String) = updateStateAndRequest { it.copy(emailRecipient = recipient) }

    fun onEmailSubjectChanged(subject: String) = updateStateAndRequest { it.copy(emailSubject = subject) }

    fun onEmailBodyChanged(body: String) = updateStateAndRequest { it.copy(emailBody = body) }

    fun onPhoneNumberChanged(phone: String) = updateStateAndRequest { it.copy(phoneNumber = phone) }

    fun onTypeChanged(type: QrTypeEnum) = updateStateAndRequest {
        it.copy(selectedType = type, errors = emptyMap(), generationError = null)
    }

    fun onCategoryChanged(category: GeneratorCategory) = updateStateAndRequest {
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
            qrBitmap = null,
            generationError = null
        )
    }

    fun onBarcodeFormatChanged(format: BarcodeFormat) = updateStateAndRequest {
        it.copy(barcodeFormat = format, errors = emptyMap(), generationError = null)
    }

    private inline fun updateStateAndRequest(transform: (GeneratorUiState) -> GeneratorUiState) {
        val updated = _uiState.updateAndGet(transform)
        generationRequests.trySend(updated.toGenerationRequest())
    }

    private companion object {
        const val GENERATION_DEBOUNCE_MS = 400L
    }
}
