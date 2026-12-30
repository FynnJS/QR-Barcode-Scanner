package com.gamingfynn.qrbarcodescanner.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateReleaseNotesTest {

    @Test
    fun blankBodyProducesNoSections() {
        assertTrue(parseLocalizedReleaseNotes("").isEmpty())
        assertTrue(parseLocalizedReleaseNotes("  \n\t ").isEmpty())
    }

    @Test
    fun germanAndEnglishSectionsAreParsed() {
        val body = """
            Intro that is ignored
            ## Deutsch
            - Neues Update
            - Fehler behoben

            ## English
            - New update
            - Bug fixes
        """.trimIndent()

        val notes = parseLocalizedReleaseNotes(body)

        assertEquals("- Neues Update\n- Fehler behoben", notes["de"])
        assertEquals("- New update\n- Bug fixes", notes["en"])
    }

    @Test
    fun alternateLanguageHeadingsAreParsed() {
        val notes = parseLocalizedReleaseNotes(
            """
            ## Änderungen
            Deutsch text
            ## Changes
            English text
            """.trimIndent()
        )

        assertEquals("Deutsch text", notes["de"])
        assertEquals("English text", notes["en"])

        val prefixed = parseLocalizedReleaseNotes("[de]\nDeutscher Text\n[en]\nEnglish text")
        assertEquals("Deutscher Text", prefixed["de"])
        assertEquals("English text", prefixed["en"])
    }

    @Test
    fun missingLanguageSectionIsAbsentSoFallbackCanBeUsed() {
        val notes = parseLocalizedReleaseNotes("## English\nOnly English notes")

        assertNull(notes["de"])
        assertEquals("Only English notes", notes["en"])
    }

    @Test
    fun localizedNotesUseMatchingSection() {
        val info = UpdateInfo(
            versionName = "1.2.2",
            downloadUrl = "https://example.test/app.apk",
            releaseNotes = "Full notes",
            releaseNotesDe = "Deutsche Notizen",
            releaseNotesEn = "English notes"
        )

        assertEquals("Deutsche Notizen", info.localizedReleaseNotes("de"))
        assertEquals("English notes", info.localizedReleaseNotes("en"))
        assertEquals("English notes", info.localizedReleaseNotes("fr"))
    }

    @Test
    fun localizedNotesFallBackToFullBody() {
        val info = UpdateInfo(
            versionName = "1.2.2",
            downloadUrl = "https://example.test/app.apk",
            releaseNotes = "Full notes"
        )

        assertEquals("Full notes", info.localizedReleaseNotes("de"))
        assertEquals("Full notes", info.localizedReleaseNotes("en"))
    }
}
