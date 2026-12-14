// SPDX-FileCopyrightText: 2026 Romit Raj Sahu
// SPDX-License-Identifier: GPL-3.0-or-later

package app.brixdorf.beenawhile.data.backup

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.IOException

/** Files in places the user picked. Every one of these can fail with an [IOException]. */
interface BackupFiles {
    fun write(file: Uri, text: String)

    /** Null when the file is too big to be a backup. */
    fun read(file: Uri): String?

    /** The file's or folder's name, or null when it can't be read. */
    fun name(uri: Uri): String?

    /** Keeps the app's access to [folder] after a restart. */
    fun keepAccess(folder: Uri)

    /** The files in [folder], by name. */
    fun list(folder: Uri): Map<String, Uri>

    fun create(folder: Uri, name: String): Uri

    fun delete(file: Uri)
}

/** Through Android's document providers: the phone's storage, an SD card, or a cloud app. */
class AndroidBackupFiles(private val resolver: ContentResolver) : BackupFiles {
    override fun write(file: Uri, text: String) = provider {
        // "wt" also cuts off what a longer file had past the new end.
        val stream = resolver.openOutputStream(file, "wt") ?: throw IOException("No stream")
        stream.use { it.write(text.encodeToByteArray()) }
    }

    override fun read(file: Uri): String? = provider {
        val stream = resolver.openInputStream(file) ?: throw IOException("No stream")
        stream.use { it.readNBytes(MAX_BYTES + 1) }.takeIf { it.size <= MAX_BYTES }
            ?.decodeToString()
    }

    override fun name(uri: Uri): String? = try {
        val document = if (DocumentsContract.isTreeUri(uri)) uri.root() else uri
        provider {
            resolver.query(document, arrayOf(Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
        }
    } catch (_: IOException) {
        null
    }

    override fun keepAccess(folder: Uri) = provider {
        resolver.takePersistableUriPermission(
            folder,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
    }

    override fun list(folder: Uri): Map<String, Uri> = provider {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(
            folder,
            DocumentsContract.getTreeDocumentId(folder)
        )
        val columns = arrayOf(Document.COLUMN_DISPLAY_NAME, Document.COLUMN_DOCUMENT_ID)
        val cursor = resolver.query(children, columns, null, null, null)
            ?: throw IOException("No cursor")
        cursor.use {
            buildMap {
                while (it.moveToNext()) {
                    put(
                        it.getString(0),
                        DocumentsContract.buildDocumentUriUsingTree(folder, it.getString(1))
                    )
                }
            }
        }
    }

    override fun create(folder: Uri, name: String): Uri = provider {
        DocumentsContract.createDocument(resolver, folder.root(), BACKUP_MIME, name)
            ?: throw IOException("Not created")
    }

    override fun delete(file: Uri) {
        provider { DocumentsContract.deleteDocument(resolver, file) }
    }

    private fun Uri.root() =
        DocumentsContract.buildDocumentUriUsingTree(this, DocumentsContract.getTreeDocumentId(this))

    /** Another app's provider can throw anything, such as when its folder is gone. */
    private fun <T> provider(block: () -> T): T = try {
        block()
    } catch (e: RuntimeException) {
        throw IOException(e)
    }

    private companion object {
        /** Far past any real backup: 100,000 reach-outs take about 10 MB. */
        const val MAX_BYTES = 30 * 1024 * 1024
    }
}

const val BACKUP_MIME = "application/json"
