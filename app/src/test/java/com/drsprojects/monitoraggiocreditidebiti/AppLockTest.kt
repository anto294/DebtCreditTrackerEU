package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {

    @Test
    fun locksOnlyAfterTheGracePeriod() {
        assertFalse(AppLock.shouldLock(enabled = true, leftAtMs = 1000, nowMs = 1000 + AppLock.GRACE_MS))
        assertTrue(AppLock.shouldLock(enabled = true, leftAtMs = 1000, nowMs = 1001 + AppLock.GRACE_MS))
    }

    @Test
    fun doesNotLockWhenDisabledOrNeverLeft() {
        assertFalse(AppLock.shouldLock(enabled = false, leftAtMs = 0, nowMs = 1_000_000))
        assertFalse(AppLock.shouldLock(enabled = true, leftAtMs = null, nowMs = 1_000_000))
    }
}
