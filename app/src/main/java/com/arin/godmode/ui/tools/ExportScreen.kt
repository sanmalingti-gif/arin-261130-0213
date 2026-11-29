package com.arin.godmode.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arin.godmode.AppContainer
import com.arin.godmode.data.ToolFiles
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.launch

@Composable
fun ExportScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chats by container.chats.conversations.collectAsStateWithLifecycle(initialValue = emptyList())
    var note by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { container.chats.load() }

    ScreenScaffold(title = "Export", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (note.isNotBlank()) Text(note, Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium)
            if (chats.isEmpty()) {
                EmptyState("No chats to export.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chats) { conversation ->
                        Column(Modifier.fillMaxWidth()) {
                            Text(conversation.title, style = MaterialTheme.typography.bodyMedium)
                            OutlinedButton(onClick = {
                                scope.launch {
                                    val full = container.chats.get(conversation.id) ?: return@launch
                                    val body = buildString {
                                        appendLine("Chat: ${full.title}")
                                        appendLine("Exported: ${java.util.Date()}")
                                        full.messages.forEach { message ->
                                            appendLine()
                                            appendLine("${message.role.uppercase()}:")
                                            appendLine(message.text)
                                        }
                                    }
                                    val file = ToolFiles.writeText(
                                        ToolFiles.exportsDir(context),
                                        "chat-${ToolFiles.safeName(full.title)}-${ToolFiles.stamp()}.txt",
                                        body
                                    )
                                    note = "Saved ${file.name}"
                                    ToolFiles.share(context, file)
                                }
                            }) { Text("Export as text") }
                        }
                    }
                }
            }
        }
    }
}
