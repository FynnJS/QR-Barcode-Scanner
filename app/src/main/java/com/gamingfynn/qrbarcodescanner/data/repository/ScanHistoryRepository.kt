package com.gamingfynn.qrbarcodescanner.data.repository

import com.gamingfynn.qrbarcodescanner.data.db.ScanDao
import com.gamingfynn.qrbarcodescanner.data.db.ScanEntity
import com.gamingfynn.qrbarcodescanner.domain.model.ScanCategory
import com.gamingfynn.qrbarcodescanner.domain.model.ScanResult
import com.gamingfynn.qrbarcodescanner.util.ContentParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface ScanHistoryCleaner {
    suspend fun deleteOlderThan(cutoff: Long)
}

@Singleton
class ScanHistoryRepository @Inject constructor(
    private val scanDao: ScanDao
) : ScanHistoryCleaner {
    fun getAllScans(): Flow<List<ScanResult>> {
        return scanDao.getAllScans().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun searchScans(query: String): Flow<List<ScanResult>> {
        return scanDao.searchScans(query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun updateScan(result: ScanResult) {
        scanDao.insertScan(result.toEntity())
    }

    suspend fun deleteScan(result: ScanResult) {
        scanDao.deleteScan(result.toEntity())
    }

    suspend fun deleteScans(ids: List<Long>) {
        scanDao.deleteScans(ids)
    }

    suspend fun updateNote(id: Long, note: String?) {
        scanDao.updateNote(id, note)
    }

    suspend fun updateFavorite(id: Long, isFavorite: Boolean) {
        scanDao.updateFavorite(id, isFavorite)
    }

    suspend fun updateFavorites(ids: List<Long>, isFavorite: Boolean) {
        scanDao.updateFavorites(ids, isFavorite)
    }

    suspend fun insertScans(entities: List<ScanEntity>) {
        scanDao.insertScans(entities)
    }

    override suspend fun deleteOlderThan(cutoff: Long) {
        scanDao.deleteOlderThan(cutoff)
    }

    suspend fun deleteAllScans() {
        scanDao.deleteAllScans()
    }

    suspend fun insertScan(result: ScanResult) {
        scanDao.insertScan(result.toEntity())
    }

    suspend fun restoreScan(result: ScanResult) {
        scanDao.insertScan(result.toEntity())
    }

    suspend fun restoreScans(results: List<ScanResult>) {
        scanDao.insertScans(results.map { it.toEntity() })
    }

    private fun ScanEntity.toDomain(): ScanResult {
        val (content, _) = ContentParser.parse(rawValue)
        return ScanResult(
            id = id,
            rawValue = rawValue,
            type = type,
            timestamp = timestamp,
            note = note,
            content = content,
            category = try { ScanCategory.valueOf(category) } catch(e: Exception) { ScanCategory.OTHER },
            isFavorite = isFavorite
        )
    }

    private fun ScanResult.toEntity(): ScanEntity {
        return ScanEntity(
            id = id,
            rawValue = rawValue,
            type = type,
            timestamp = timestamp,
            note = note,
            category = category.name,
            isFavorite = isFavorite
        )
    }
}
