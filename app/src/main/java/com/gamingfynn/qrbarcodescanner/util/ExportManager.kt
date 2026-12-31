package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface CsvExportResult {
    data class Success(val count: Int) : CsvExportResult
    data object Empty : CsvExportResult
    data class Error(@param:StringRes val messageRes: Int) : CsvExportResult
}

object ExportManager {
    suspend fun exportToCsv(context: Context, scans: List<ScanResult>): CsvExportResult =
        withContext(Dispatchers.IO) {
            if (scans.isEmpty()) return@withContext CsvExportResult.Empty

            val file = try {
                val fileName = "scans_${
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                }.csv"
                File(context.cacheDir, fileName).also {
                    it.writeText(buildHistoryCsv(scans), Charsets.UTF_8)
                }
            } catch (e: Exception) {
                return@withContext CsvExportResult.Error(R.string.export_failed)
            }

            val uri = try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) {
                return@withContext CsvExportResult.Error(R.string.action_unavailable)
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shared = try {
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.export_scans)))
                }
                true
            } catch (e: Exception) {
                false
            }
            if (shared) {
                CsvExportResult.Success(scans.size)
            } else {
                CsvExportResult.Error(R.string.action_unavailable)
            }
        }
}
