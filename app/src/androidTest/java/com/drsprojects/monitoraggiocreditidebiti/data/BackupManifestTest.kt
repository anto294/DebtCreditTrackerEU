package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** What the system reads from the manifest to decide whether and how to back the app up. */
@RunWith(AndroidJUnit4::class)
class BackupManifestTest {

    private val info: ApplicationInfo = ApplicationProvider.getApplicationContext<Context>().applicationInfo

    @Test
    fun theAgentIsAskedForTheFiles() {
        assertTrue(info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
        assertEquals(LedgerBackupAgent::class.java.name, info.backupAgentName)
        // Without this flag an app with an agent gets key/value backups: up to 1.6.0 nothing was ever copied.
        assertTrue(info.flags and ApplicationInfo.FLAG_FULL_BACKUP_ONLY != 0)
    }
}
