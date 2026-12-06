package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.security.AppLock
import androidx.biometric.BiometricManager
import org.junit.Assert.assertEquals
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
    fun aTemporaryFailureOfTheAuthenticationNeverOpensTheApp() {
        val temporary = listOf(
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED,
            BiometricManager.BIOMETRIC_STATUS_UNKNOWN,
        )
        temporary.forEach { assertEquals(AppLock.Availability.TEMPORARILY_UNAVAILABLE, AppLock.availability(it)) }
    }

    @Test
    fun withoutAScreenLockOrHardwareTheUserIsNotLockedOut() {
        listOf(
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED,
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED,
        ).forEach { assertEquals(AppLock.Availability.NOT_SET_UP, AppLock.availability(it)) }
        assertEquals(AppLock.Availability.READY, AppLock.availability(BiometricManager.BIOMETRIC_SUCCESS))
    }

    @Test
    fun doesNotLockWhenDisabledOrNeverLeft() {
        assertFalse(AppLock.shouldLock(enabled = false, leftAtMs = 0, nowMs = 1_000_000))
        assertFalse(AppLock.shouldLock(enabled = true, leftAtMs = null, nowMs = 1_000_000))
    }
}
