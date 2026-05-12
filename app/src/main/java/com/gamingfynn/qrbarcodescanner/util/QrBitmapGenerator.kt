package com.gamingfynn.qrbarcodescanner.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.util.EnumMap

import com.gamingfynn.qrbarcodescanner.domain.model.QrType

object QrBitmapGenerator {
    fun generate(
        qrType: QrType,
        size: Int,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE
    ): Bitmap? {
        val content = when (qrType) {
            is QrType.Text -> qrType.content
            is QrType.Url -> {
                if (qrType.url.startsWith("http://") || qrType.url.startsWith("https://")) {
                    qrType.url
                } else {
                    "https://${qrType.url}"
                }
            }
            is QrType.Wifi -> {
                "WIFI:S:${qrType.ssid};T:${qrType.encryption};P:${qrType.password};;"
            }
        }

        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java)
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.MARGIN] = 1

            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)

            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) foregroundColor else backgroundColor)
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
