package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

sealed interface BackupParseResult {
    data class Success(val scans: List<ScanEntity>) : BackupParseResult
    data object Empty : BackupParseResult
    data object Invalid : BackupParseResult
}

object BackupCodec {
    fun serialize(scans: List<ScanResult>): String {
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
        return jsonArray.toString(4)
    }

    fun parse(content: String): BackupParseResult {
        if (content.isBlank()) return BackupParseResult.Empty
        val jsonArray = try {
            JSONArray(content)
        } catch (e: Exception) {
            return BackupParseResult.Invalid
        }
        if (jsonArray.length() == 0) return BackupParseResult.Empty

        val list = mutableListOf<ScanEntity>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i) ?: return BackupParseResult.Invalid
            val entity = parseEntity(obj) ?: return BackupParseResult.Invalid
            list.add(entity)
        }
        return BackupParseResult.Success(list)
    }

    private fun parseEntity(obj: JSONObject): ScanEntity? {
        val rawValue = obj.opt("rawValue") as? String ?: return null
        val type = obj.opt("type") as? String ?: return null
        if (rawValue.isBlank() || type.isBlank()) return null
        val timestamp = (obj.opt("timestamp") as? Number)?.toLong() ?: return null

        val note = (obj.opt("note") as? String)?.takeIf { it.isNotEmpty() }
        val category = parseCategory(obj.opt("category") as? String)
        val isFavorite = obj.opt("isFavorite") as? Boolean ?: false

        return ScanEntity(
            rawValue = rawValue,
            type = type,
            timestamp = timestamp,
            note = note,
            category = category,
            isFavorite = isFavorite
        )
    }

    private fun parseCategory(value: String?): String {
        if (value.isNullOrBlank()) return ScanCategory.OTHER.name
        return runCatching {
            ScanCategory.valueOf(value.trim().uppercase(Locale.ROOT))
        }.getOrDefault(ScanCategory.OTHER).name
    }
}
