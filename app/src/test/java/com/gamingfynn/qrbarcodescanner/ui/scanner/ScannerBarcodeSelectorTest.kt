package com.gamingfynn.qrbarcodescanner.ui.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScannerBarcodeSelectorTest {
    private data class BarcodeStub(val rawValue: String?)

    @Test
    fun selectsFirstBarcodeWithValue() {
        val barcodes = listOf(
            BarcodeStub(null),
            BarcodeStub("first-value"),
            BarcodeStub("second-value")
        )

        val selected = selectFirstBarcodeWithValue(barcodes) { it.rawValue }

        assertEquals(BarcodeStub("first-value"), selected)
    }

    @Test
    fun returnsNullWhenNoBarcodeHasValue() {
        val barcodes = listOf(BarcodeStub(null), BarcodeStub(null))

        val selected = selectFirstBarcodeWithValue(barcodes) { it.rawValue }

        assertNull(selected)
    }

    @Test
    fun returnsNullForEmptyList() {
        val selected = selectFirstBarcodeWithValue(emptyList<BarcodeStub>()) { it.rawValue }

        assertNull(selected)
    }
}
