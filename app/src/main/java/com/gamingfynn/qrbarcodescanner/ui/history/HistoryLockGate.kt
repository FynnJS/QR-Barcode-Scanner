package com.gamingfynn.qrbarcodescanner.ui.history

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class HistoryLockGate(initialUnlocked: Boolean = false) {
    private val _unlocked = MutableStateFlow(initialUnlocked)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }

    fun isLocked(lockEnabled: Boolean): Boolean = lockEnabled && !_unlocked.value
}
