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
}
