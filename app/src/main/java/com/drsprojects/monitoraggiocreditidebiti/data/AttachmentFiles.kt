package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/** Copies the files chosen by the user into the app's private storage and opens them again. */
class AttachmentFiles(context: Context) {

    private val context = context.applicationContext
    private val folder = File(this.context.filesDir, FOLDER)

    /** What was copied: the display name, the mime type and the stored file name. */
    data class Copied(val name: String, val mimeType: String, val fileName: String)

    /** Copies [source] into private storage. Blocking: call it off the main thread. */
    fun copy(source: Uri): Copied {
        val resolver = context.contentResolver
        val name = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: "attachment"
        // The type declared by the provider is not trusted: the extension wins, as the file is later opened
        // by whatever app the user picks for that type.
        val byExtension = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(name.substringAfterLast('.', "").lowercase())
        val mime = byExtension ?: resolver.getType(source) ?: "application/octet-stream"
        folder.mkdirs()
        // The stored name is random, so a user-chosen name can never point outside the folder.
        val fileName = UUID.randomUUID().toString()
        val target = File(folder, fileName)
        try {
            checkNotNull(resolver.openInputStream(source)).use { input ->
                target.outputStream().use { output -> copyLimited(input, output) }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return Copied(name, mime, fileName)
    }

    /** Copies at most [MAX_BYTES]: a huge file must not fill the storage of the phone. */
    private fun copyLimited(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            if (total > MAX_BYTES) throw IOException("Attachment too large")
            output.write(buffer, 0, count)
        }
    }

    fun delete(attachment: Attachment) = delete(attachment.fileName)

    fun delete(fileName: String) {
        File(folder, fileName).takeIf { it.parentFile == folder }?.delete()
    }

    /** Deletes the stored files that no attachment refers to. */
    fun purgeExcept(keep: Set<String>) {
        folder.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    /**
     * Intent that shows the file with an app chosen by the user; null when the file is not here: a copy to the
     * Google account leaves the documents out when they are too big (see [LedgerBackupAgent]).
     */
    fun viewIntent(attachment: Attachment): Intent? {
        val file = File(folder, attachment.fileName).takeIf { it.exists() } ?: return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, attachment.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    companion object {
        /** Folder of the copies, inside the files of the app. Also named in the backup rules. */
        internal const val FOLDER = "attachments"

        /** Largest attachment accepted (contracts and receipts are far smaller). */
        const val MAX_BYTES = 25L * 1024 * 1024
    }
}
