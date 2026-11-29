package com.arin.godmode.ui.tools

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.data.FileStore
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import java.io.File

@Composable
fun AttachmentsScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    var files by remember { mutableStateOf(listOf<File>()) }

    fun refresh() {
        files = FileStore.list(FileStore.attachmentsDir(context))
    }

    LaunchedEffect(Unit) { refresh() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            FileStore.copyFromUri(context, uri, FileStore.attachmentsDir(context))
            refresh()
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
                                Text(FileStore.humanSize(file.length()), style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = {
                                file.delete()
                                refresh()
                            }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
}
