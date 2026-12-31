package com.gamingfynn.qrbarcodescanner

import android.app.Application
import com.gamingfynn.qrbarcodescanner.util.AutoDeleteUseCase
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class ScannerApp : Application() {

    @Inject
    lateinit var autoDeleteUseCase: AutoDeleteUseCase

    private val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startupScope.launch {
            runCatching { autoDeleteUseCase.run() }
        }
    }
}
