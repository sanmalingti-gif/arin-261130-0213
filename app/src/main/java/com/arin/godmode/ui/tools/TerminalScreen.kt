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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.launch

private data class Entry(val command: String, val output: String)

@Composable
fun TerminalScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var command by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(listOf<Entry>()) }

    ScreenScaffold(title = "Terminal", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(12.dp)) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries) { entry ->
                    Column {
                        Text("$ ${entry.command}", style = MaterialTheme.typography.labelMedium)
                        Text(entry.output.ifBlank { "(no output)" }, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Command") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    val line = command
                    if (line.isNotBlank()) {
                        scope.launch {
                            val result = container.terminal.run(line)
                            entries = entries + Entry(line, "${result.output}\nexit ${result.code} · ${result.elapsedMs}ms")
                        }
                        command = ""
                    }
                }) { Text("Run") }
            }
            Text("Working folder: ${container.terminal.workingDir().absolutePath}", style = MaterialTheme.typography.labelSmall)
        }
    }
}
