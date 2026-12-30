package com.drsprojects.monitoraggiocreditidebiti.data

import android.app.backup.BackupAgentHelper
import android.app.backup.FullBackupDataOutput
import android.content.Context
import android.os.Build
import java.io.File

/** Whether the app data may be copied to the Google account of the user (automatic Android backup). */
class CloudBackupPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Off until the user turns it on and confirms: nothing goes to the cloud without an explicit choice. */
    var enabled: Boolean
        get() = choice == true
        set(value) {
            prefs.edit().putBoolean(KEY, value).apply()
        }

    /** Null until the user touches the setting. False means turned on and off again: Google may hold a copy. */
    val choice: Boolean?
        get() = if (prefs.contains(KEY)) prefs.getBoolean(KEY, false) else null

    private companion object {
        const val KEY = "cloud_backup"
    }
}

/**
 * The files to back up and the ones to leave out are declared in `data_extraction_rules.xml`, which cannot
 * depend on a setting: this agent applies the choice of the user. Until the setting is turned on nothing is
 * uploaded to the cloud, while the transfer to a new phone (device to device) always works. Before Android 9
 * the system does not say which of the two it is doing: there the choice applies to both.
 *
 * It only works with `android:fullBackupOnly` in the manifest: an app with an agent and without that flag gets
 * key/value backups, and this agent would never be asked for its files.
 */
class LedgerBackupAgent : BackupAgentHelper() {

    /** What a backup gets from the app. */
    enum class Copy {
        /** The files declared in `data_extraction_rules.xml`. */
        DATA,

        /** A file with nothing in it. */
        EMPTY,
        NONE,
    }

    override fun onFullBackup(data: FullBackupDataOutput) {
        when (copyFor(CloudBackupPreferences(this).choice, isDeviceTransfer(data))) {
            Copy.DATA -> copyData(data)
            Copy.EMPTY -> copyAnEmptyFile(data)
            Copy.NONE -> Unit
        }
    }

    private fun copyData(data: FullBackupDataOutput) {
        val documents = File(filesDir, AttachmentFiles.FOLDER).listFiles().orEmpty()
        val quota = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) data.quota else DEFAULT_QUOTA
        if (fits(essentials().map(File::length) + documents.map(File::length), quota)) {
            super.onFullBackup(data)
        } else {
            essentials().forEach { fullBackupFile(it, data) }
        }
    }

    /**
     * Takes the place of the data copied while the setting was on. Handing over nothing would leave that data on
     * the servers of Google; besides, the backup service of Google fails on it (seen in December 2026), and
     * Android then gives up the whole backup, with the apps of the phone that were still to be copied.
     */
    private fun copyAnEmptyFile(data: FullBackupDataOutput) {
        val empty = File(filesDir, "empty_backup")
        empty.createNewFile()
        fullBackupFile(empty, data)
        empty.delete()
    }

    /** The database and the settings: what `data_extraction_rules.xml` includes, without the documents. */
    private fun essentials(): List<File> =
        listOfNotNull(getDatabasePath("ledger.db").parentFile, File(dataDir, "shared_prefs"))
            .flatMap { it.listFiles().orEmpty().toList() }
            .filter { it.isFile && it.name != "security.xml" }

    private fun isDeviceTransfer(data: FullBackupDataOutput): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (data.transportFlags and FLAG_DEVICE_TO_DEVICE_TRANSFER) != 0

    companion object {
        /** What Google accepts for one app; the system tells the real value from Android 8. */
        private const val DEFAULT_QUOTA = 25L * 1024 * 1024

        /** Headers and padding that the backup adds to each file, rounded up. */
        private const val OVERHEAD_PER_FILE = 4L * 1024

        /**
         * [choice] is null when the user never touched the setting. The phone-to-phone transfer never goes
         * through the cloud, so the choice does not apply to it.
         */
        fun copyFor(choice: Boolean?, deviceTransfer: Boolean): Copy = when {
            deviceTransfer || choice == true -> Copy.DATA
            choice == null -> Copy.NONE
            else -> Copy.EMPTY
        }

        /**
         * Above the quota Android refuses the whole copy and tells nobody: with many documents not even the
         * debts and the payments would be saved, so the documents are left out.
         */
        fun fits(fileSizes: List<Long>, quota: Long): Boolean = fileSizes.sumOf { it + OVERHEAD_PER_FILE } <= quota
    }
}
