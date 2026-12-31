package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanContent
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    private fun scan(
        rawValue: String,
        type: String,
        timestamp: Long,
        note: String? = null,
        category: ScanCategory = ScanCategory.TEXT,
        favorite: Boolean = false
    ): ScanResult = ScanResult(
        rawValue = rawValue,
        type = type,
        timestamp = timestamp,
        note = note,
        content = ScanContent.Text(rawValue),
        category = category,
        isFavorite = favorite
    )

    @Test
    fun roundTripPreservesAllFields() {
        val scans = listOf(
            scan(
                rawValue = "Hallo, \"Welt\"\nZeile – ÄÖÜ",
                type = "QR_CODE",
                timestamp = 123456789L,
                note = "Notiz\nmit \"Quote\"",
                category = ScanCategory.URL,
                favorite = true
            ),
            scan(
                rawValue = "plain",
                type = "TEXT",
                timestamp = 42L,
                note = null,
                category = ScanCategory.TEXT,
                favorite = false
            )
        )

        val parsed = BackupCodec.parse(BackupCodec.serialize(scans))
        assertTrue(parsed is BackupParseResult.Success)
        val entities = (parsed as BackupParseResult.Success).scans
        assertEquals(2, entities.size)
        entities.zip(scans).forEach { (entity, original) ->
            assertEquals(original.rawValue, entity.rawValue)
            assertEquals(original.type, entity.type)
            assertEquals(original.timestamp, entity.timestamp)
            assertEquals(original.note, entity.note)
            assertEquals(original.category.name, entity.category)
            assertEquals(original.isFavorite, entity.isFavorite)
            assertEquals(0L, entity.id)
        }
    }

    @Test
    fun parseTreatsBlankInputAndEmptyArrayAsEmpty() {
        assertEquals(BackupParseResult.Empty, BackupCodec.parse(""))
        assertEquals(BackupParseResult.Empty, BackupCodec.parse("   \n\t"))
        assertEquals(BackupParseResult.Empty, BackupCodec.parse("[]"))
    }

    @Test
    fun parseRejectsMalformedJson() {
        assertEquals(BackupParseResult.Invalid, BackupCodec.parse("not json"))
        assertEquals(BackupParseResult.Invalid, BackupCodec.parse("{\"rawValue\":\"x\"}"))
    }

    @Test
    fun parseRejectsEntriesWithMissingOrInvalidRequiredFields() {
        val invalidEntries = listOf(
            "[{\"type\":\"TEXT\",\"timestamp\":1}]",
            "[{\"rawValue\":\"x\",\"timestamp\":1}]",
            "[{\"rawValue\":\"x\",\"type\":\"TEXT\"}]",
            "[{\"rawValue\":\"\",\"type\":\"TEXT\",\"timestamp\":1}]",
            "[{\"rawValue\":\"x\",\"type\":\"TEXT\",\"timestamp\":\"not-a-number\"}]",
            "[\"text\"]"
        )
        invalidEntries.forEach { content ->
            assertEquals(content, BackupParseResult.Invalid, BackupCodec.parse(content))
        }
    }

    @Test
    fun parseFallsBackToOtherForMissingOrUnknownCategory() {
        val content = """
            [
              {"rawValue":"a","type":"TEXT","timestamp":1,"category":"NOT_A_CATEGORY"},
              {"rawValue":"b","type":"TEXT","timestamp":2}
            ]
        """.trimIndent()
        val parsed = BackupCodec.parse(content)
        assertTrue(parsed is BackupParseResult.Success)
        val entities = (parsed as BackupParseResult.Success).scans
        assertEquals(listOf("OTHER", "OTHER"), entities.map { it.category })
    }
}
