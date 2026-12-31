package com.gamingfynn.qrbarcodescanner.util

import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryCleaner
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class AutoDeleteUseCase @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val cleaner: ScanHistoryCleaner
) {
    suspend fun run(now: Long = System.currentTimeMillis()) {
        runForDays(settingsDataStore.autoDeleteDaysFlow.first(), now)
    }

    suspend fun runForDays(days: Int, now: Long = System.currentTimeMillis()) {
        if (days <= 0) return
        cleaner.deleteOlderThan(now - days * DAY_MS)
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
