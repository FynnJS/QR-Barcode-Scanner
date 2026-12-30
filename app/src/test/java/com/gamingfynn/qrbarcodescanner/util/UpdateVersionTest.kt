package com.gamingfynn.qrbarcodescanner.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {

    @Test
    fun newerPatchVersionIsDetected() {
        assertTrue(isNewerVersion("1.2.1", "1.2.2"))
    }

    @Test
    fun sameVersionIsNotNewer() {
        assertFalse(isNewerVersion("1.2.1", "1.2.1"))
    }

    @Test
    fun olderVersionIsNotNewer() {
        assertFalse(isNewerVersion("1.2.2", "1.2.1"))
    }

    @Test
    fun missingSegmentsCountAsZero() {
        assertFalse(isNewerVersion("1.2", "1.2.0"))
        assertTrue(isNewerVersion("1.2.0", "1.3"))
    }

    @Test
    fun leadingVIsIgnored() {
        assertTrue(isNewerVersion("1.2.1", "v1.3.0"))
        assertFalse(isNewerVersion("v1.2.1", "V1.2.1"))
    }

    @Test
    fun multiDigitSegmentsCompareNumerically() {
        assertTrue(isNewerVersion("1.2.9", "1.2.10"))
        assertFalse(isNewerVersion("1.2.10", "1.2.9"))
    }

    @Test
    fun buildMetadataIsIgnored() {
        assertFalse(isNewerVersion("1.2.1", "1.2.1+build.5"))
        assertTrue(isNewerVersion("1.2.1", "1.2.2+build.5"))
    }

    @Test
    fun prereleaseOfNewerCoreIsNewer() {
        assertTrue(isNewerVersion("1.2.1", "1.2.2-beta.1"))
    }

    @Test
    fun prereleaseOfSameCoreIsNotNewerThanStable() {
        assertFalse(isNewerVersion("1.2.1", "1.2.1-beta"))
    }

    @Test
    fun stableIsNewerThanPrereleaseOfSameCore() {
        assertTrue(isNewerVersion("1.2.1-beta", "1.2.1"))
    }

    @Test
    fun prereleaseIdentifiersFollowSemverOrder() {
        assertTrue(isNewerVersion("1.2.2-alpha", "1.2.2-beta"))
        assertTrue(isNewerVersion("1.2.2-alpha", "1.2.2-beta.2"))
        assertTrue(isNewerVersion("1.2.2-beta", "1.2.2-beta.2"))
        assertTrue(isNewerVersion("1.2.2-beta.1", "1.2.2-beta.2"))
        assertTrue(isNewerVersion("1.2.2-1", "1.2.2-alpha"))
        assertFalse(isNewerVersion("1.2.2-beta.2", "1.2.2-beta"))
        assertFalse(isNewerVersion("1.2.2-beta", "1.2.2-alpha"))
    }

    @Test
    fun numericPrereleaseIdentifiersCompareNumerically() {
        assertTrue(isNewerVersion("1.2.2-beta.9", "1.2.2-beta.10"))
        assertFalse(isNewerVersion("1.2.2-beta.10", "1.2.2-beta.9"))
    }

    @Test
    fun invalidVersionsNeverTriggerAnUpdate() {
        assertFalse(isNewerVersion("1.2.1", ""))
        assertFalse(isNewerVersion("1.2.1", "banana"))
        assertFalse(isNewerVersion("1.2.1", "v"))
        assertFalse(isNewerVersion("", "1.2.2"))
        assertFalse(isNewerVersion("1.2.1", "1.2.2-"))
        assertFalse(isNewerVersion("1.2.1", "1.2.x"))
    }
}
