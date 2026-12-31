package com.gamingfynn.qrbarcodescanner.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [ScanEntity::class], version = 2, exportSchema = true)
abstract class ScanDatabase : RoomDatabase() {
    abstract fun scanDao(): ScanDao
}
