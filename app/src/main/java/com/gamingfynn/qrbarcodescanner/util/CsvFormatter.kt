package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult

private const val UTF_8_BOM = '\uFEFF'
private const val CRLF = "\r\n"
private const val FORMULA_PREFIXES = "=+-@\t\r"

fun buildHistoryCsv(scans: List<ScanResult>): String = buildString {
    append(UTF_8_BOM)
    val header = listOf("ID", "Raw Value", "Type", "Category", "Timestamp", "Note", "Favorite")
    append(header.joinToString(",") { escapeCsvField(it) })
    append(CRLF)
    scans.forEach { scan ->
        val row = listOf(
            scan.id.toString(),
            scan.rawValue,
            scan.type,
            scan.category.name,
            scan.timestamp.toString(),
            scan.note.orEmpty(),
            scan.isFavorite.toString()
        )
        append(row.joinToString(",") { escapeCsvField(it) })
        append(CRLF)
    }
}

private fun escapeCsvField(value: String): String {
    val safeValue = if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES) "'$value" else value
    val needsQuotes = safeValue.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
    if (!needsQuotes) return safeValue
    return "\"${safeValue.replace("\"", "\"\"")}\""
}
