package com.gamingfynn.qrbarcodescanner.domain.model

sealed class QrType {
    data class Text(val content: String) : QrType()
    data class Url(val url: String) : QrType()
    data class Wifi(
        val ssid: String,
        val password: String,
        val encryption: String = "WPA"
    ) : QrType()
}
