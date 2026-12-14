package io.github.chicagoist.wmp.data.backup

import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads and writes one backup file through the system file picker.
 *
 * The app asks for no storage permission: the picked document grants access to
 * that one file. A backup is small, so a size cap keeps a wrong file from
 * filling the heap.
 */
class BackupFileStore(private val context: Context) {

    suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("The app cannot open this file for writing.")
        stream.bufferedWriter().use { writer -> writer.write(text) }
    }

    suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri)
            ?: throw IOException("The app cannot open this file for reading.")
        val bytes = stream.use { it.readBytes() }
        if (bytes.size > MAX_BYTES) {
            throw IOException("The file is larger than ${MAX_BYTES / 1024 / 1024} MB.")
        }
        bytes.toString(Charsets.UTF_8)
    }

    private companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
    }
}
