package com.gamingfynn.qrbarcodescanner.ui.scanner

internal fun <T> selectFirstBarcodeWithValue(
    barcodes: List<T>,
    rawValue: (T) -> String?
): T? = barcodes.firstOrNull { rawValue(it) != null }
