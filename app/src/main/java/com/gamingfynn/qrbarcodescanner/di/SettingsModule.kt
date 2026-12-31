package com.gamingfynn.qrbarcodescanner.di

import com.gamingfynn.qrbarcodescanner.data.datastore.PreferencesSettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.datastore.SettingsDataStore
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryCleaner
import com.gamingfynn.qrbarcodescanner.data.repository.ScanHistoryRepository
import com.gamingfynn.qrbarcodescanner.util.BackupGateway
import com.gamingfynn.qrbarcodescanner.util.BackupManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SettingsModule {
    @Binds
    @Singleton
    abstract fun bindSettingsDataStore(implementation: PreferencesSettingsDataStore): SettingsDataStore

    @Binds
    @Singleton
    abstract fun bindBackupGateway(implementation: BackupManager): BackupGateway

    @Binds
    @Singleton
    abstract fun bindScanHistoryCleaner(implementation: ScanHistoryRepository): ScanHistoryCleaner
}
