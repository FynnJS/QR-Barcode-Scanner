package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object ExportManager {
    fun exportToCsv(context: Context, scans: List<ScanResult>) {
        val fileName = "scans_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.csv"
        val file = File(context.cacheDir, fileName)
        
        file.writeText("ID,Raw Value,Type,Category,Timestamp,Note,Favorite\n")
        scans.forEach { scan ->
            val row = "${scan.id},\"${scan.rawValue.replace("\"", "\"\"")}\",${scan.type},${scan.category},${scan.timestamp},\"${scan.note ?: ""}\",${scan.isFavorite}\n"
            file.appendText(row)
        }
        
        shareFile(context, file, "text/csv")
    }

    private fun shareFile(context: Context, file: File, mimeType: String) {
        // Use the correct authority as defined in AndroidManifest.xml
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, context.getString(com.gamingfynn.qrbarcodescanner.R.string.export_scans))) }
            .onFailure { Toast.makeText(context, context.getString(com.gamingfynn.qrbarcodescanner.R.string.action_unavailable), Toast.LENGTH_SHORT).show() }
    }
}
