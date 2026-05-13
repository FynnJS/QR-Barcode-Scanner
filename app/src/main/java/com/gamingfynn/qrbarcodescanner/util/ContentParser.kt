package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent

object ContentParser {
    fun parse(rawValue: String): Pair<ScanContent, ScanCategory> {
        return when {
            rawValue.startsWith("http://", true) || rawValue.startsWith("https://", true) -> {
                ScanContent.Url(rawValue) to ScanCategory.URL
            }
            rawValue.startsWith("WIFI:", true) -> {
                parseWifi(rawValue) to ScanCategory.WIFI
            }
            rawValue.startsWith("MATMSG:", true) || rawValue.startsWith("mailto:", true) -> {
                parseEmail(rawValue) to ScanCategory.EMAIL
            }
            rawValue.startsWith("tel:", true) -> {
                ScanContent.Phone(rawValue.substringAfter("tel:")) to ScanCategory.PHONE
            }
            rawValue.startsWith("BEGIN:VCARD", true) -> {
                parseVCard(rawValue) to ScanCategory.CONTACT
            }
            else -> {
                // Check if it's a numeric barcode (potentially a product)
                if (rawValue.all { it.isDigit() } && (rawValue.length == 8 || rawValue.length == 12 || rawValue.length == 13)) {
                    ScanContent.Text(rawValue) to ScanCategory.PRODUCT
                } else {
                    ScanContent.Text(rawValue) to ScanCategory.TEXT
                }
            }
        }
    }

    private fun parseWifi(rawValue: String): ScanContent.Wifi {
        val ssid = rawValue.substringAfter("S:", "").substringBefore(";")
        val password = rawValue.substringAfter("P:", "").substringBefore(";")
        val encryption = rawValue.substringAfter("T:", "").substringBefore(";")
        return ScanContent.Wifi(ssid, password, encryption)
    }

    private fun parseEmail(rawValue: String): ScanContent.Email {
        return if (rawValue.startsWith("mailto:", true)) {
            val address = rawValue.substringAfter("mailto:").substringBefore("?")
            val subject = rawValue.substringAfter("subject=", "").substringBefore("&")
            val body = rawValue.substringAfter("body=", "").substringBefore("&")
            ScanContent.Email(address, subject.ifEmpty { null }, body.ifEmpty { null })
        } else {
            val address = rawValue.substringAfter("TO:", "").substringBefore(";")
            val subject = rawValue.substringAfter("SUB:", "").substringBefore(";")
            val body = rawValue.substringAfter("BODY:", "").substringBefore(";")
            ScanContent.Email(address, subject.ifEmpty { null }, body.ifEmpty { null })
        }
    }

    private fun parseVCard(rawValue: String): ScanContent.Contact {
        val name = rawValue.lines().find { it.startsWith("FN:", true) }?.substringAfter("FN:") ?: "Unknown"
        val phone = rawValue.lines().find { it.startsWith("TEL", true) }?.substringAfter(":")
        val email = rawValue.lines().find { it.startsWith("EMAIL", true) }?.substringAfter(":")
        return ScanContent.Contact(name, phone, email)
    }
}
