package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.LedgerBackupAgent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudBackupTest {

    @Test
    fun theCloudCopyFollowsTheChoiceOfTheUser() {
        assertTrue(LedgerBackupAgent.allowed(cloudEnabled = true, deviceTransfer = false))
        assertFalse(LedgerBackupAgent.allowed(cloudEnabled = false, deviceTransfer = false))
    }

    @Test
    fun movingToANewPhoneIsNeverBlocked() {
        assertTrue(LedgerBackupAgent.allowed(cloudEnabled = false, deviceTransfer = true))
        assertTrue(LedgerBackupAgent.allowed(cloudEnabled = true, deviceTransfer = true))
    }

    @Test
    fun tooManyDocumentsAreLeftOutInsteadOfLosingTheWholeCopy() {
        val megabyte = 1024L * 1024
        val quota = 25 * megabyte
        assertTrue(LedgerBackupAgent.fits(listOf(200_000L, 20 * megabyte), quota))
        assertFalse(LedgerBackupAgent.fits(listOf(200_000L, 13 * megabyte, 13 * megabyte), quota))
        // Each file also costs its header: a copy that fits only by its contents would be refused.
        assertFalse(LedgerBackupAgent.fits(listOf(quota), quota))
        assertTrue(LedgerBackupAgent.fits(emptyList(), quota))
    }
}
