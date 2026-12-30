package com.drsprojects.monitoraggiocreditidebiti

import com.drsprojects.monitoraggiocreditidebiti.data.LedgerBackupAgent
import com.drsprojects.monitoraggiocreditidebiti.data.LedgerBackupAgent.Copy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudBackupTest {

    @Test
    fun theCloudCopyFollowsTheChoiceOfTheUser() {
        assertEquals(Copy.DATA, LedgerBackupAgent.copyFor(choice = true, deviceTransfer = false))
        assertEquals("never turned on", Copy.NONE, LedgerBackupAgent.copyFor(choice = null, deviceTransfer = false))
    }

    /** With nothing at all the data copied before would stay on the servers of Google. */
    @Test
    fun turningItOffPutsAnEmptyCopyInThePlaceOfTheData() {
        assertEquals(Copy.EMPTY, LedgerBackupAgent.copyFor(choice = false, deviceTransfer = false))
    }

    @Test
    fun movingToANewPhoneIsNeverBlocked() {
        listOf(null, false, true).forEach { choice ->
            assertEquals("choice $choice", Copy.DATA, LedgerBackupAgent.copyFor(choice, deviceTransfer = true))
        }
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
