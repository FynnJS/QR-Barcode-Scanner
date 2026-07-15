package com.gamingfynn.qrbarcodescanner.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.EnumMap

import com.gamingfynn.qrbarcodescanner.domain.model.QrType

import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix

object QrBitmapGenerator {
    fun generate(
        qrType: QrType,
        size: Int,
        foregroundColor: Int = Color.BLACK,
        backgroundColor: Int = Color.WHITE,
        isDots: Boolean = false,
        errorCorrectionLevel: ErrorCorrectionLevel = ErrorCorrectionLevel.M
    ): Bitmap? {
        val format = if (qrType is QrType.Barcode) qrType.format else BarcodeFormat.QR_CODE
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
            is QrType.Contact -> {
                "BEGIN:VCARD\nVERSION:3.0\nN:${qrType.lastName};${qrType.firstName}\nFN:${qrType.firstName} ${qrType.lastName}\nORG:${qrType.organization}\nTEL:${qrType.phone}\nEMAIL:${qrType.email}\nEND:VCARD"
            }
            is QrType.Email -> {
                "MATMSG:TO:${qrType.recipient};SUB:${qrType.subject};BODY:${qrType.body};;"
            }
            is QrType.Phone -> {
                "tel:${qrType.number}"
            }
            is QrType.Barcode -> qrType.content
        }

        return try {
            val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java)
            hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            hints[EncodeHintType.MARGIN] = if (format == BarcodeFormat.QR_CODE) 4 else 1
            if (format == BarcodeFormat.QR_CODE) {
                hints[EncodeHintType.ERROR_CORRECTION] = errorCorrectionLevel
            }

            val writer = MultiFormatWriter()
            val bitMatrix = if (format == BarcodeFormat.QR_CODE) {
                writer.encode(content, format, size, size, hints)
            } else {
                // Barcodes often need a specific aspect ratio, but we'll try to fit the width
                writer.encode(content, format, size, size / 2, hints)
            }
            
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            val canvas = android.graphics.Canvas(bitmap)
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = foregroundColor
            }
            
            canvas.drawColor(backgroundColor)

            val bitWidth = width.toFloat() / bitMatrix.width
            val bitHeight = height.toFloat() / bitMatrix.height
            val radius = bitWidth / 2f

            for (x in 0 until bitMatrix.width) {
                for (y in 0 until bitMatrix.height) {
                    if (bitMatrix.get(x, y)) {
                        if (isDots && format == BarcodeFormat.QR_CODE) {
                            canvas.drawCircle(
                                x * bitWidth + radius,
                                y * bitHeight + radius,
                                radius * 0.85f,
                                paint
                            )
                        } else {
                            canvas.drawRect(
                                x * bitWidth,
                                y * bitHeight,
                                (x + 1) * bitWidth,
                                (y + 1) * bitHeight,
                                paint
                            )
                        }
                    }
                }
            }
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
