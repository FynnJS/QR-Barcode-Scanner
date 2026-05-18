package com.gamingfynn.qrbarcodescanner.domain.model

sealed class QrType {
    data class Text(val content: String) : QrType()
    data class Url(val url: String) : QrType()
    data class Wifi(
        val ssid: String,
        val password: String,
        val encryption: String = "WPA"
    ) : QrType()

    data class Contact(
        val firstName: String,
        val lastName: String = "",
        val phone: String = "",
        val email: String = "",
        val organization: String = ""
    ) : QrType()

    data class Email(
        val recipient: String,
        val subject: String = "",
        val body: String = ""
    ) : QrType()

    data class Phone(
        val number: String
    ) : QrType()
}
