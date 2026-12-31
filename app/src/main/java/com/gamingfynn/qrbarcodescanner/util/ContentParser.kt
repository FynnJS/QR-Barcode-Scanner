package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import java.io.ByteArrayOutputStream
import java.util.Locale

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
                val number = rawValue.removePrefixIgnoreCase("tel:").trim()
                ScanContent.Phone(number) to ScanCategory.PHONE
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
        val fields = parseEscapedFields(rawValue.removePrefixIgnoreCase("WIFI:"))
        val ssid = fields["S"].orEmpty()
        val password = fields["P"].orEmpty()
        val encryption = normalizeWifiEncryption(fields["T"].orEmpty())
        return ScanContent.Wifi(ssid, password, encryption)
    }

    private fun normalizeWifiEncryption(value: String): String {
        val trimmed = value.trim()
        return when (trimmed.lowercase(Locale.ROOT)) {
            "", "nopass", "none", "open" -> "nopass"
            else -> trimmed
        }
    }

    private fun parseEmail(rawValue: String): ScanContent.Email {
        return if (rawValue.startsWith("mailto:", true)) {
            parseMailto(rawValue)
        } else {
            parseMatmsg(rawValue)
        }
    }

    private fun parseMailto(rawValue: String): ScanContent.Email {
        val content = rawValue.removePrefixIgnoreCase("mailto:")
        val queryIndex = content.indexOf('?')
        val addressPart = if (queryIndex >= 0) content.substring(0, queryIndex) else content
        val queryPart = if (queryIndex >= 0) content.substring(queryIndex + 1) else ""
        val address = decodePercent(addressPart, plusAsSpace = false).trim()

        var subject: String? = null
        var body: String? = null
        for (parameter in queryPart.split('&')) {
            if (parameter.isEmpty()) continue
            val separator = parameter.indexOf('=')
            val rawKey = if (separator >= 0) parameter.substring(0, separator) else parameter
            val rawValuePart = if (separator >= 0) parameter.substring(separator + 1) else ""
            val key = decodePercent(rawKey, plusAsSpace = true).lowercase(Locale.ROOT)
            val value = decodePercent(rawValuePart, plusAsSpace = true)
            when (key) {
                "subject" -> subject = value.ifEmpty { null }
                "body" -> body = value.ifEmpty { null }
            }
        }
        return ScanContent.Email(address, subject, body)
    }

    private fun parseMatmsg(rawValue: String): ScanContent.Email {
        val fields = parseEscapedFields(rawValue.removePrefixIgnoreCase("MATMSG:"))
        val address = fields["TO"].orEmpty().trim()
        val subject = fields["SUB"]?.takeIf { it.isNotEmpty() }
        val body = fields["BODY"]?.takeIf { it.isNotEmpty() }
        return ScanContent.Email(address, subject, body)
    }

    private fun parseVCard(rawValue: String): ScanContent.Contact {
        val lines = unfoldVCardLines(rawValue)
        var formattedName: String? = null
        var structuredName: String? = null
        var organization: String? = null
        var phone: String? = null
        var email: String? = null

        for (line in lines) {
            val separator = line.indexOf(':')
            if (separator <= 0) continue
            val property = line.substring(0, separator)
            val propertyName = property
                .substringBefore(';')
                .substringAfterLast('.')
                .trim()
                .uppercase(Locale.ROOT)
            val rawValuePart = line.substring(separator + 1)
            val value = unescapeEscapedText(rawValuePart)
            when (propertyName) {
                "FN" -> if (formattedName.isNullOrBlank() && value.isNotBlank()) {
                    formattedName = value.trim()
                }
                "N" -> if (structuredName.isNullOrBlank()) {
                    structuredName = parseStructuredName(rawValuePart)
                }
                "ORG" -> if (organization.isNullOrBlank() && value.isNotBlank()) {
                    organization = value.trim()
                }
                "TEL" -> if (phone.isNullOrBlank() && value.isNotBlank()) {
                    phone = value.trim()
                }
                "EMAIL" -> if (email.isNullOrBlank() && value.isNotBlank()) {
                    email = value.trim()
                }
            }
        }

        val name = formattedName?.takeIf { it.isNotBlank() }
            ?: structuredName?.takeIf { it.isNotBlank() }
            ?: "Unknown"
        return ScanContent.Contact(name, phone, email, organization)
    }

    private fun unfoldVCardLines(rawValue: String): List<String> {
        val normalized = rawValue.replace("\r\n", "\n").replace('\r', '\n')
        val unfolded = mutableListOf<String>()
        for (line in normalized.split('\n')) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && unfolded.isNotEmpty()) {
                unfolded[unfolded.lastIndex] = unfolded.last() + line.substring(1)
            } else {
                unfolded += line
            }
        }
        return unfolded
    }

    private fun parseStructuredName(rawValue: String): String? {
        val parts = splitEscaped(rawValue, ';').map { unescapeEscapedText(it).trim() }
        val family = parts.getOrNull(0).orEmpty()
        val given = parts.getOrNull(1).orEmpty()
        val additional = parts.getOrNull(2).orEmpty()
        val prefix = parts.getOrNull(3).orEmpty()
        val suffix = parts.getOrNull(4).orEmpty()
        val displayName = listOf(prefix, given, additional, family, suffix)
            .filter { it.isNotEmpty() }
            .joinToString(" ")
        return displayName.ifBlank { null }
    }

    private fun parseEscapedFields(body: String): Map<String, String> {
        val fields = linkedMapOf<String, String>()
        for (part in splitEscaped(body, ';')) {
            val separator = part.indexOf(':')
            if (separator <= 0) continue
            val key = part.substring(0, separator).trim().uppercase(Locale.ROOT)
            if (key.isNotEmpty()) {
                fields[key] = unescapeEscapedText(part.substring(separator + 1))
            }
        }
        return fields
    }

    private fun splitEscaped(input: String, delimiter: Char): List<String> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (character in input) {
            if (escaped) {
                current.append('\\').append(character)
                escaped = false
            } else {
                when (character) {
                    '\\' -> escaped = true
                    delimiter -> {
                        parts += current.toString()
                        current.setLength(0)
                    }
                    else -> current.append(character)
                }
            }
        }
        if (escaped) current.append('\\')
        parts += current.toString()
        return parts
    }

    private fun unescapeEscapedText(value: String): String {
        val result = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val character = value[index]
            if (character != '\\' || index == value.lastIndex) {
                result.append(character)
                index++
                continue
            }
            val next = value[index + 1]
            when (next) {
                'n', 'N', '\n' -> {
                    result.append('\n')
                    index += 2
                }
                '\r' -> {
                    result.append('\n')
                    index += if (index + 2 < value.length && value[index + 2] == '\n') 3 else 2
                }
                else -> {
                    result.append(next)
                    index += 2
                }
            }
        }
        return result.toString()
    }

    private fun decodePercent(input: String, plusAsSpace: Boolean): String {
        if (input.isEmpty()) return ""
        val bytes = ByteArrayOutputStream()
        val result = StringBuilder(input.length)
        var index = 0

        fun flushBytes() {
            if (bytes.size() > 0) {
                result.append(String(bytes.toByteArray(), Charsets.UTF_8))
                bytes.reset()
            }
        }

        while (index < input.length) {
            val character = input[index]
            if (character == '%' && index + 2 < input.length) {
                val high = Character.digit(input[index + 1], 16)
                val low = Character.digit(input[index + 2], 16)
                if (high >= 0 && low >= 0) {
                    bytes.write((high shl 4) or low)
                    index += 3
                    continue
                }
            }
            flushBytes()
            if (character == '+' && plusAsSpace) {
                result.append(' ')
            } else {
                result.append(character)
            }
            index++
        }
        flushBytes()
        return result.toString()
    }

    private fun String.startsWithIgnoreCase(prefix: String): Boolean =
        startsWith(prefix, ignoreCase = true)

    private fun String.removePrefixIgnoreCase(prefix: String): String =
        if (startsWithIgnoreCase(prefix)) substring(prefix.length) else this
}
