package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.R
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

sealed interface BackupExportResult {
    data class Success(val count: Int) : BackupExportResult
    data object Empty : BackupExportResult
    data class Error(@param:StringRes val messageRes: Int) : BackupExportResult
}

sealed interface BackupReadResult {
    data class Success(val scans: List<ScanEntity>) : BackupReadResult
    data object Empty : BackupReadResult
    data object Invalid : BackupReadResult
    data class Error(@param:StringRes val messageRes: Int) : BackupReadResult
}

interface BackupGateway {
    suspend fun exportBackup(scans: List<ScanResult>): BackupExportResult
    suspend fun readBackup(uri: Uri): BackupReadResult
}

@Singleton
class BackupManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) : BackupGateway {
    override suspend fun exportBackup(scans: List<ScanResult>): BackupExportResult =
        withContext(Dispatchers.IO) {
            if (scans.isEmpty()) return@withContext BackupExportResult.Empty

            val file = try {
                val fileName = "qr_scanner_backup_${
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                }.json"
                File(context.cacheDir, fileName).also {
                    it.writeText(BackupCodec.serialize(scans), Charsets.UTF_8)
                }
            } catch (e: Exception) {
                return@withContext BackupExportResult.Error(R.string.backup_export_failed)
            }

            val uri = try {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            } catch (e: Exception) {
                return@withContext BackupExportResult.Error(R.string.action_unavailable)
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val shared = try {
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, context.getString(R.string.backup_export)))
                }
                true
            } catch (e: Exception) {
                false
            }
            if (shared) {
                BackupExportResult.Success(scans.size)
            } else {
                BackupExportResult.Error(R.string.action_unavailable)
            }
        }

    override suspend fun readBackup(uri: Uri): BackupReadResult = withContext(Dispatchers.IO) {
        val content = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        } catch (e: Exception) {
            return@withContext BackupReadResult.Error(R.string.backup_import_failed)
        } ?: return@withContext BackupReadResult.Error(R.string.backup_import_failed)

        if (content.isBlank()) return@withContext BackupReadResult.Empty

        when (val parsed = BackupCodec.parse(content)) {
            BackupParseResult.Empty -> BackupReadResult.Empty
            BackupParseResult.Invalid -> BackupReadResult.Invalid
            is BackupParseResult.Success -> BackupReadResult.Success(parsed.scans)
        }
    }
}
