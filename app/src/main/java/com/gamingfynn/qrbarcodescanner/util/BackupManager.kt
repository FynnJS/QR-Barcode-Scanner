package com.gamingfynn.qrbarcodescanner.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object BackupManager {
    fun exportBackup(context: Context, scans: List<ScanResult>) {
        val fileName = "qr_scanner_backup_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())}.json"
        val file = File(context.cacheDir, fileName)
        
        val jsonArray = JSONArray()
        scans.forEach { scan ->
            val jsonObj = JSONObject().apply {
                put("rawValue", scan.rawValue)
                put("type", scan.type)
                put("timestamp", scan.timestamp)
                put("note", scan.note ?: "")
                put("category", scan.category.name)
                put("isFavorite", scan.isFavorite)
            }
            jsonArray.put(jsonObj)
        }
        
        file.writeText(jsonArray.toString(4))
        
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, context.getString(com.gamingfynn.qrbarcodescanner.R.string.backup_export))) }
            .onFailure { Toast.makeText(context, context.getString(com.gamingfynn.qrbarcodescanner.R.string.action_unavailable), Toast.LENGTH_SHORT).show() }
    }

    fun importBackup(context: Context, uri: Uri): List<ScanEntity>? {
        return try {
            val content = context.contentResolver.openInputStream(uri)?.use { 
                it.bufferedReader().readText() 
            } ?: return null
            
            val jsonArray = JSONArray(content)
            val list = mutableListOf<ScanEntity>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    ScanEntity(
                        rawValue = obj.getString("rawValue"),
                        type = obj.getString("type"),
                        timestamp = obj.getLong("timestamp"),
                        note = obj.optString("note").ifEmpty { null },
                        category = obj.optString("category", "OTHER"),
                        isFavorite = obj.optBoolean("isFavorite", false)
                    )
                )
            }
            list
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
