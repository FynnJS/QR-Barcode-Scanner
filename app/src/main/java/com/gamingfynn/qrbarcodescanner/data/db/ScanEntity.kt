package com.gamingfynn.qrbarcodescanner.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scan_history")
data class ScanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawValue: String,
    val type: String,
    val timestamp: Long,
    val note: String? = null,
    val category: String = "OTHER",
    val isFavorite: Boolean = false
)
