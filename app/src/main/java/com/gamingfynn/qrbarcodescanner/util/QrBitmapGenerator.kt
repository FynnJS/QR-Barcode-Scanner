package com.gamingfynn.qrbarcodescanner.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.gamingfynn.qrbarcodescanner.domain.model.QrType
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.EnumMap
import javax.inject.Inject
import javax.inject.Singleton

interface QrCodeGenerator {
    suspend fun generate(qrType: QrType): Bitmap?
}

@Singleton
class QrBitmapGenerator @Inject constructor() : QrCodeGenerator {

    override suspend fun generate(qrType: QrType): Bitmap? = withContext(Dispatchers.Default) {
        generateBitmap(
            qrType = qrType,
            size = 768,
            foregroundColor = Color.BLACK,
            backgroundColor = Color.WHITE,
            isDots = false,
            errorCorrectionLevel = ErrorCorrectionLevel.M
        )
    }

    private fun generateBitmap(
        qrType: QrType,
        size: Int,
        foregroundColor: Int,
        backgroundColor: Int,
        isDots: Boolean,
        errorCorrectionLevel: ErrorCorrectionLevel
    ): Bitmap? {
        val format = if (qrType is QrType.Barcode) qrType.format else BarcodeFormat.QR_CODE
        val content = QrPayloadBuilder.build(qrType)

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
                writer.encode(content, format, size, size / 2, hints)
            }

            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

            val canvas = Canvas(bitmap)
            val paint = Paint().apply {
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
            null
        }
    }
}
