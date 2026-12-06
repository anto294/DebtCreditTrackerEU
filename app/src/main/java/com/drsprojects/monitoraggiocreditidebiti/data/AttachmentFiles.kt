package com.drsprojects.monitoraggiocreditidebiti.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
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
        val mime = resolver.getType(source) ?: "application/octet-stream"
        folder.mkdirs()
        // The stored name is random, so a user-chosen name can never point outside the folder.
        val fileName = UUID.randomUUID().toString()
        val target = File(folder, fileName)
        try {
            checkNotNull(resolver.openInputStream(source)).use { input ->
                target.outputStream().use { input.copyTo(it) }
            }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return Copied(name, mime, fileName)
    }

    fun delete(attachment: Attachment) = delete(attachment.fileName)

    fun delete(fileName: String) {
        File(folder, fileName).takeIf { it.parentFile == folder }?.delete()
    }

    /** Deletes the stored files that no attachment refers to. */
    fun purgeExcept(keep: Set<String>) {
        folder.listFiles()?.filter { it.name !in keep }?.forEach { it.delete() }
    }

    /** Intent that shows the file with an app chosen by the user. */
    fun viewIntent(attachment: Attachment): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", File(folder, attachment.fileName))
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, attachment.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private companion object {
        const val FOLDER = "attachments"
    }
}
