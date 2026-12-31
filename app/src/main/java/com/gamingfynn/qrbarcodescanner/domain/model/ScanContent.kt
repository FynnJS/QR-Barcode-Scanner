package com.gamingfynn.qrbarcodescanner.domain.model

sealed class ScanContent {
    data class Url(val url: String) : ScanContent()
    data class Wifi(val ssid: String, val password: String, val encryption: String) : ScanContent()
    data class Contact(
        val name: String,
        val phone: String?,
        val email: String?,
        val organization: String? = null
    ) : ScanContent()
    data class Email(val address: String, val subject: String?, val body: String?) : ScanContent()
    data class Phone(val number: String) : ScanContent()
    data class Text(val content: String) : ScanContent()
}

data class ScanResult(
    val id: Long = 0,
    val rawValue: String,
    val type: String,
    val timestamp: Long = System.currentTimeMillis(),
    val note: String? = null,
    val content: ScanContent,
    val category: ScanCategory = ScanCategory.OTHER,
    val isFavorite: Boolean = false
)
