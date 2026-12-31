package com.gamingfynn.qrbarcodescanner.util

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface QrImageExportResult {
    data object Success : QrImageExportResult
    data class Error(@param:StringRes val messageRes: Int) : QrImageExportResult
}

object QrImageExporter {
    suspend fun share(context: Context, bitmap: Bitmap): QrImageExportResult {
        val uri = try {
            withContext(Dispatchers.IO) {
                val file = File(context.cacheDir, fileName())
                val compressed = file.outputStream().use {
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                if (!compressed) {
                    file.delete()
                    return@withContext null
                }
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }
        } catch (e: Exception) {
            null
        } ?: return QrImageExportResult.Error(R.string.qr_share_failed)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.qr_share_chooser_title))
        val started = withContext(Dispatchers.Main) {
            runCatching { context.startActivity(chooser) }.isSuccess
        }
        return if (started) {
            QrImageExportResult.Success
        } else {
            QrImageExportResult.Error(R.string.qr_share_failed)
        }
    }

    suspend fun saveToGallery(context: Context, bitmap: Bitmap): QrImageExportResult =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            var uri: Uri? = null
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName())
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/QRBarcodeScanner")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext QrImageExportResult.Error(R.string.qr_save_failed)
                val saved = resolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                } ?: false
                if (!saved) {
                    deleteEntry(resolver, uri)
                    return@withContext QrImageExportResult.Error(R.string.qr_save_failed)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val updateValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    val updated = resolver.update(uri, updateValues, null, null)
                    if (updated <= 0) {
                        deleteEntry(resolver, uri)
                        return@withContext QrImageExportResult.Error(R.string.qr_save_failed)
                    }
                }
                QrImageExportResult.Success
            } catch (e: Exception) {
                uri?.let { deleteEntry(resolver, it) }
                QrImageExportResult.Error(R.string.qr_save_failed)
            }
        }

    private fun deleteEntry(resolver: ContentResolver, uri: Uri) {
        runCatching { resolver.delete(uri, null, null) }
    }

    private fun fileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "qr_code_$stamp.png"
    }
}
