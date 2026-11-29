package com.arin.godmode.ui.tools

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
import com.arin.godmode.data.FileStore
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DownloadsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf(listOf<File>()) }

    LaunchedEffect(Unit) {
        files = FileStore.list(FileStore.downloadsDir(context)) + FileStore.list(FileStore.imagesDir(context)) +
            FileStore.list(FileStore.exportsDir(context))
    }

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
                                Text(FileStore.humanSize(file.length()), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { FileStore.share(context, file) }) { Text("Share") }
                            OutlinedButton(onClick = {
                                file.delete()
                                scope.launch {
                                    files = FileStore.list(FileStore.downloadsDir(context)) +
                                        FileStore.list(FileStore.imagesDir(context)) +
                                        FileStore.list(FileStore.exportsDir(context))
                                }
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}
