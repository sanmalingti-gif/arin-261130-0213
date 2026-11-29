package com.arin.godmode.ui.tools

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private fun attachmentsFolder(context: Context): File {
    val folder = File(context.filesDir, "attachments")
    if (!folder.exists()) folder.mkdirs()
    return folder
}

private fun listAttachedFiles(context: Context): List<File> = attachmentsFolder(context)
    .listFiles()
    ?.toList()
    .orEmpty()
    .filter { it.isFile }
    .sortedByDescending { it.lastModified() }

private fun readableAttachmentSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun displayNameOf(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (!cursor.moveToFirst()) return@use null
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0) cursor.getString(index) else null
    }
}.getOrNull()

private fun importAttachment(context: Context, uri: Uri): File? = runCatching {
    val folder = attachmentsFolder(context)
    val stamp = System.currentTimeMillis()
    val rawName = displayNameOf(context, uri) ?: "file-$stamp"
    val safeName = rawName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "file-$stamp" }
    val target = File(folder, "$stamp-$safeName")
    val stream = context.contentResolver.openInputStream(uri) ?: return@runCatching null
    stream.use { input -> target.outputStream().use { output -> input.copyTo(output) } }
    target
}.getOrNull()

@Composable
fun AttachmentsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf(listOf<File>()) }

    suspend fun reload() {
        files = withContext(Dispatchers.IO) { listAttachedFiles(context) }
    }

    LaunchedEffect(Unit) { reload() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                withContext(Dispatchers.IO) { importAttachment(context, uri) }
                reload()
            }
        }
    }

    ScreenScaffold(
        title = "Attachments",
        onBack = onBack,
        actions = { OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Add") } }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (files.isEmpty()) {
                EmptyState("No files attached yet.")
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(files) { file ->
                        Row(Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodySmall)
                                Text(readableAttachmentSize(file.length()), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { runCatching { file.delete() } }
                                    reload()
                                }
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}
