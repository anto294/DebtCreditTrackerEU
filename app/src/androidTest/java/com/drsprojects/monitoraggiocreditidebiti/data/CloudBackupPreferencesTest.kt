package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CloudBackupPreferencesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    @After
    fun forgetTheChoice() {
        context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().remove("cloud_backup").commit()
    }

    /** The backup agent replaces the copy on Google only in the last case. */
    @Test
    fun turnedOffIsNotTheSameAsNeverTurnedOn() {
        assertNull(CloudBackupPreferences(context).choice)
        assertFalse(CloudBackupPreferences(context).enabled)

        CloudBackupPreferences(context).enabled = true
        assertTrue(CloudBackupPreferences(context).enabled)

        CloudBackupPreferences(context).enabled = false
        assertEquals(false, CloudBackupPreferences(context).choice)
        assertFalse(CloudBackupPreferences(context).enabled)
    }
}
