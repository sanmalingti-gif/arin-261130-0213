package com.arin.godmode.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class FileStore(private val context: Context) {

    fun folder(name: String): File = File(context.filesDir, name).apply { mkdirs() }

    suspend fun saveUri(uri: Uri, name: String, target: String = "attachments"): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val safe = name.substringAfterLast('/').ifBlank { "file" }
                val file = File(folder(target), "${System.currentTimeMillis()}-$safe")
                val stream = context.contentResolver.openInputStream(uri)
                    ?: error("Could not open the picked file")
                stream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
                file
            }
        }

    suspend fun saveText(name: String, text: String, target: String = "exports"): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(folder(target), name)
                file.writeText(text)
                file
            }
        }

    fun list(target: String): List<File> =
        folder(target).listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun delete(file: File) {
        runCatching { file.delete() }
    }

    fun share(file: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
