package com.drsprojects.monitoraggiocreditidebiti.data

import android.app.backup.BackupAgentHelper
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.Build

/** Whether the app data may be copied to the Google account of the user (automatic Android backup). */
class CloudBackupPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Off until the user turns it on and confirms: nothing goes to the cloud without an explicit choice. */
    var enabled: Boolean
        get() = prefs.getBoolean(KEY, false)
        set(value) {
            prefs.edit().putBoolean(KEY, value).apply()
        }

    private companion object {
        const val KEY = "cloud_backup"
    }
}

/**
 * The files to back up and the ones to leave out are declared in `data_extraction_rules.xml`, which cannot
 * depend on a setting: this agent applies the choice of the user. With it off nothing is uploaded to the
 * cloud, while the transfer to a new phone (device to device) always works.
 */
class LedgerBackupAgent : BackupAgentHelper() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        if (allowed(CloudBackupPreferences(this).enabled, isDeviceTransfer(data))) super.onFullBackup(data)
    }

    private fun isDeviceTransfer(data: FullBackupDataOutput): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            data.transportFlags and FLAG_DEVICE_TO_DEVICE_TRANSFER != 0

    companion object {
        /** The phone-to-phone transfer never goes through the cloud, so the choice does not apply to it. */
        fun allowed(cloudEnabled: Boolean, deviceTransfer: Boolean): Boolean = cloudEnabled || deviceTransfer
    }
}
