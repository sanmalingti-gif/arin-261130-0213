package com.arin.godmode.ui.tools

import android.content.Context
import android.content.Intent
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
import androidx.core.content.FileProvider
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/** Folders the app saves into, read straight off the app's own files folder. */
private fun savedFolders(context: Context): List<File> = listOf("downloads", "images", "exports")
    .map { name -> File(context.filesDir, name) }

private fun listSavedFiles(context: Context): List<File> = savedFolders(context)
    .filter { it.isDirectory }
    .flatMap { folder -> folder.listFiles()?.toList().orEmpty() }
    .filter { it.isFile }
    .sortedByDescending { it.lastModified() }
    .take(300)

private fun readableSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> "$bytes B"
}

private fun shareSavedFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share ${file.name}"))
    }
}

@Composable
fun DownloadsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf(listOf<File>()) }

    suspend fun reload() {
        files = withContext(Dispatchers.IO) { listSavedFiles(context) }
    }

    LaunchedEffect(Unit) { reload() }

    ScreenScaffold(title = "Downloads", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (files.isEmpty()) {
                EmptyState("Nothing saved yet.")
            } else {
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(files) { file ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodySmall)
                                Text(readableSize(file.length()), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { shareSavedFile(context, file) }) { Text("Share") }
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
