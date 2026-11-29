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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.OutputBox
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun LinuxScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf(listOf<String>()) }
    var name by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var command by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }

    suspend fun refresh() {
        files = container.terminal.listFolder()
    }

    LaunchedEffect(Unit) { refresh() }

    ScreenScaffold(title = "Linux folder", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(container.terminal.workingDir().absolutePath, style = MaterialTheme.typography.labelSmall)
            }
            item {
                SectionCard("Create a file") {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("File name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Contents") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            File(container.terminal.workingDir(), name).writeText(content)
                            name = ""
                            content = ""
                            scope.launch { refresh() }
                        }
                    }) { Text("Write file") }
                }
            }
            item {
                SectionCard("Run in this folder") {
                    OutlinedTextField(value = command, onValueChange = { command = it }, label = { Text("Command") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        scope.launch {
                            val result = container.terminal.run(command)
                            output = result.output
                            refresh()
                        }
                    }) { Text("Run") }
                    if (output.isNotBlank()) OutputBox(output)
                }
            }
            item { Text("Files", style = MaterialTheme.typography.titleSmall) }
            items(files) { line ->
                Row(Modifier.fillMaxWidth()) {
                    Text(line, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = {
                        val fileName = line.substringAfter(' ').substringBefore("  ")
                        File(container.terminal.workingDir(), fileName).delete()
                        scope.launch { refresh() }
                    }) { Text("Delete") }
                }
            }
            if (files.isEmpty()) item { Text("Empty folder", style = MaterialTheme.typography.labelSmall) }
        }
    }
}
