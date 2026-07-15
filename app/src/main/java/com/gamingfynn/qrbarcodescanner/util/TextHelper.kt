package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import com.gamingfynn.qrbarcodescanner.R
import com.google.zxing.BarcodeFormat

object TextHelper {
    fun getBarcodeHint(context: Context, format: BarcodeFormat): String {
        val resId = when (format) {
            BarcodeFormat.EAN_13 -> R.string.field_help_ean13
            BarcodeFormat.EAN_8 -> R.string.field_help_ean8
            BarcodeFormat.UPC_A -> R.string.field_help_upca
            BarcodeFormat.CODE_39, BarcodeFormat.CODE_128, BarcodeFormat.ITF, BarcodeFormat.CODABAR -> R.string.field_help_alphanumeric
            else -> R.string.field_help_barcode_default
        }
        return context.getString(resId)
    }
}
