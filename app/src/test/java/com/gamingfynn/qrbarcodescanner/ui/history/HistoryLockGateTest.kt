package com.gamingfynn.qrbarcodescanner.ui.history

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryLockGateTest {

    @Test
    fun enabledLockStartsLockedUntilUnlocked() {
        val gate = HistoryLockGate()

        assertTrue(gate.isLocked(lockEnabled = true))
        assertFalse(gate.isLocked(lockEnabled = false))

        gate.unlock()

        assertFalse(gate.isLocked(lockEnabled = true))
        assertTrue(gate.unlocked.value)
    }

    @Test
    fun lockRelocksAfterUnlock() {
        val gate = HistoryLockGate()
        gate.unlock()
        assertFalse(gate.isLocked(lockEnabled = true))

        gate.lock()

        assertTrue(gate.isLocked(lockEnabled = true))
        assertFalse(gate.unlocked.value)
    }

    @Test
    fun initialUnlockedStateCanBeProvided() {
        val gate = HistoryLockGate(initialUnlocked = true)

        assertFalse(gate.isLocked(lockEnabled = true))
    }
}
