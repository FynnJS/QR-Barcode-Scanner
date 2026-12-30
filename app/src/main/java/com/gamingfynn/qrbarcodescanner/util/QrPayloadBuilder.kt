package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import java.nio.charset.StandardCharsets

object QrPayloadBuilder {

    private val URI_SCHEME_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

    fun build(qrType: QrType): String = when (qrType) {
        is QrType.Text -> qrType.content
        is QrType.Url -> buildUrl(qrType.url)
        is QrType.Wifi -> buildWifi(qrType.ssid, qrType.password, qrType.encryption)
        is QrType.Contact -> buildContact(
            firstName = qrType.firstName,
            lastName = qrType.lastName,
            phone = qrType.phone,
            email = qrType.email,
            organization = qrType.organization
        )
        is QrType.Email -> buildEmail(qrType.recipient, qrType.subject, qrType.body)
        is QrType.Phone -> "tel:${qrType.number.trim()}"
        is QrType.Barcode -> qrType.content
    }

    internal fun hasUriScheme(value: String): Boolean = URI_SCHEME_REGEX.containsMatchIn(value)

    private fun buildUrl(rawValue: String): String {
        val trimmed = rawValue.trim()
        return if (hasUriScheme(trimmed)) trimmed else "https://$trimmed"
    }

    private fun buildWifi(ssid: String, password: String, encryption: String): String {
        val type = when (encryption.trim().lowercase()) {
            "wpa", "wpa2", "wpa/wpa2" -> "WPA"
            "wep" -> "WEP"
            "nopass", "none", "open", "" -> "nopass"
            else -> encryption.trim().ifEmpty { "WPA" }
        }
        return buildString {
            append("WIFI:T:").append(type)
            append(";S:").append(escapeWifiField(ssid))
            if (type != "nopass") {
                append(";P:").append(escapeWifiField(password))
            }
            append(";;")
        }
    }

    private fun buildContact(
        firstName: String,
        lastName: String,
        phone: String,
        email: String,
        organization: String
    ): String {
        val first = firstName.trim()
        val last = lastName.trim()
        val displayName = listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
        val lines = mutableListOf(
            "BEGIN:VCARD",
            "VERSION:3.0",
            "N:${escapeVCard(last)};${escapeVCard(first)};;;",
            "FN:${escapeVCard(displayName)}"
        )
        if (organization.isNotBlank()) lines += "ORG:${escapeVCard(organization.trim())}"
        if (phone.isNotBlank()) lines += "TEL:${escapeVCard(phone.trim())}"
        if (email.isNotBlank()) lines += "EMAIL:${escapeVCard(email.trim())}"
        lines += "END:VCARD"
        return lines.joinToString("\r\n")
    }

    private fun buildEmail(recipient: String, subject: String, body: String): String {
        val address = recipient.trim()
        val parameters = mutableListOf<String>()
        if (subject.isNotBlank()) parameters += "subject=${encodeUriComponent(subject)}"
        if (body.isNotBlank()) parameters += "body=${encodeUriComponent(body)}"
        return if (parameters.isEmpty()) {
            "mailto:$address"
        } else {
            "mailto:$address?${parameters.joinToString("&")}"
        }
    }

    private fun escapeWifiField(value: String): String {
        val normalized = value.replace("\r\n", "\n").replace('\r', '\n')
        return buildString {
            for (character in normalized) {
                when (character) {
                    '\\', ';', ',', ':', '"', '\n' -> append('\\').append(character)
                    else -> append(character)
                }
            }
        }
    }

    private fun escapeVCard(value: String): String {
        val normalized = value.replace("\r\n", "\n").replace('\r', '\n')
        return buildString {
            for (character in normalized) {
                when (character) {
                    '\\' -> append("\\\\")
                    ';' -> append("\\;")
                    ',' -> append("\\,")
                    '\n' -> append("\\n")
                    else -> append(character)
                }
            }
        }
    }

    private fun encodeUriComponent(value: String): String {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        return buildString(bytes.size) {
            for (byte in bytes) {
                val unsigned = byte.toInt() and 0xFF
                val character = unsigned.toChar()
                if (character.isAsciiUnreserved()) {
                    append(character)
                } else {
                    append('%')
                    append(HEX_DIGITS[unsigned shr 4])
                    append(HEX_DIGITS[unsigned and 0x0F])
                }
            }
        }
    }

    private fun Char.isAsciiUnreserved(): Boolean =
        this in 'A'..'Z' ||
            this in 'a'..'z' ||
            this in '0'..'9' ||
            this == '-' ||
            this == '.' ||
            this == '_' ||
            this == '~'

    private const val HEX_DIGITS = "0123456789ABCDEF"
}
