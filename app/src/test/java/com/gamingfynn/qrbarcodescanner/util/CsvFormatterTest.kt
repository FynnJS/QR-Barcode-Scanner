package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvFormatterTest {

    private fun scan(
        id: Long = 5L,
        rawValue: String = "plain",
        type: String = "TEXT",
        category: ScanCategory = ScanCategory.TEXT,
        timestamp: Long = 123456789L,
        note: String? = null,
        favorite: Boolean = false
    ): ScanResult = ScanResult(
        id = id,
        rawValue = rawValue,
        type = type,
        timestamp = timestamp,
        note = note,
        content = ScanContent.Text(rawValue),
        category = category,
        isFavorite = favorite
    )

    @Test
    fun csvStartsWithUtf8BomAndUsesCrlfLineEndings() {
        val csv = buildHistoryCsv(listOf(scan()))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.endsWith("\r\n"))
        val expected = "\uFEFF" +
            "ID,Raw Value,Type,Category,Timestamp,Note,Favorite\r\n" +
            "5,plain,TEXT,TEXT,123456789,,false\r\n"
        assertEquals(expected, csv)
    }

    @Test
    fun csvEscapesCommasQuotesAndNewlinesInAllFields() {
        val scan = scan(
            id = 7L,
            rawValue = "Ada, \"Lovelace\"\nLine 2",
            type = "QR,CODE",
            category = ScanCategory.URL,
            timestamp = 42L,
            note = "Notiz mit \"Quote\", Komma\r\nund Umbruch – ÜÖÄ",
            favorite = true
        )
        val expected = "\uFEFF" +
            "ID,Raw Value,Type,Category,Timestamp,Note,Favorite\r\n" +
            "7,\"Ada, \"\"Lovelace\"\"\nLine 2\",\"QR,CODE\",URL,42,\"Notiz mit \"\"Quote\"\", Komma\r\nund Umbruch – ÜÖÄ\",true\r\n"
        assertEquals(expected, buildHistoryCsv(listOf(scan)))
    }

    @Test
    fun csvNeutralizesSpreadsheetFormulaPrefixes() {
        val csv = buildHistoryCsv(
            listOf(
                scan(
                    id = 1L,
                    rawValue = "=SUM(A1:A2)",
                    type = "-TEXT",
                    category = ScanCategory.OTHER,
                    note = "+1-2"
                ),
                scan(id = 2L, rawValue = "@cmd", note = "\t=1+1")
            )
        )
        assertTrue(csv.contains("'=SUM(A1:A2)"))
        assertTrue(csv.contains("'-TEXT"))
        assertTrue(csv.contains("'+1-2"))
        assertTrue(csv.contains("'@cmd"))
        assertTrue(csv.contains("'\t=1+1"))
    }

    @Test
    fun csvKeepsUmlautsUnchanged() {
        val csv = buildHistoryCsv(
            listOf(scan(rawValue = "Straße – ÄÖÜäöüß", note = "Größe, Prüfung"))
        )
        assertTrue(csv.contains("Straße – ÄÖÜäöüß"))
        assertTrue(csv.contains("\"Größe, Prüfung\""))
    }
}
