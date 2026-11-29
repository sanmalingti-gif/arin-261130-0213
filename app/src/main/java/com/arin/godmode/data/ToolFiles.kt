package com.arin.godmode.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * File helpers used by the Fetch, Images and Export screens.
 *
 * These live in their own object so the screens never depend on the internals of FileStore:
 * the folders, the time stamp, the safe file name, the writes and the share sheet all come
 * from here, which is why nothing on the screens can be "unresolved" any more.
 */
object ToolFiles {

    fun folder(context: Context, name: String): File {
        val dir = File(context.filesDir, name)
        dir.mkdirs()
        return dir
    }

    fun downloadsDir(context: Context): File = folder(context, "downloads")

    fun imagesDir(context: Context): File = folder(context, "images")

    fun exportsDir(context: Context): File = folder(context, "exports")

    fun stamp(): String = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    fun safeName(raw: String): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
        return cleaned.take(40).ifBlank { "file" }
    }

    suspend fun writeText(dir: File, name: String, text: String): File = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val file = File(dir, name)
        file.writeText(text)
        file
    }

    suspend fun writeBytes(dir: File, name: String, bytes: ByteArray): File = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val file = File(dir, name)
        file.writeBytes(bytes)
        file
    }

    fun share(context: Context, file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                clipData = ClipData.newRawUri(file.name, uri)
            }
            val chooser = Intent.createChooser(intent, "Share file")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }
}
