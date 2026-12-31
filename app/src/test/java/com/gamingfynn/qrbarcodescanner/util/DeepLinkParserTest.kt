package com.gamingfynn.qrbarcodescanner.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeepLinkParserTest {

    @Test
    fun parsesScanAndGenerateTargets() {
        assertEquals("scan", deepLinkTarget("qrscanner://scan"))
        assertEquals("generate", deepLinkTarget("qrscanner://generate"))
        assertEquals("generate", deepLinkTarget("QRSCANNER://Generate/"))
        assertEquals("scan", deepLinkTarget("qrscanner://scan?source=shortcut"))
        assertEquals("generate", deepLinkTarget("qrscanner://generate/extra"))
    }

    @Test
    fun rejectsUnknownAndMissingTargets() {
        assertNull(deepLinkTarget(null))
        assertNull(deepLinkTarget(""))
        assertNull(deepLinkTarget("qrscanner://"))
        assertNull(deepLinkTarget("qrscanner://settings"))
        assertNull(deepLinkTarget("https://scan"))
        assertNull(deepLinkTarget("qrscanner:/generate"))
    }
}
