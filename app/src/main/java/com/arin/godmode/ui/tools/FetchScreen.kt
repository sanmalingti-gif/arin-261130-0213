package com.arin.godmode.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.arin.godmode.AppContainer
import com.arin.godmode.data.ToolFiles
import com.arin.godmode.ui.components.ScreenScaffold
import kotlinx.coroutines.launch

@Composable
fun FetchScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var url by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    ScreenScaffold(title = "Fetch", onBack = onBack) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Address") },
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    scope.launch {
                        val result = container.web.fetch(url)
                        text = result.getOrElse { "Failed: ${it.message}" }
                        note = ""
                    }
                }) { Text("Fetch") }
            }
            OutlinedButton(onClick = {
                scope.launch {
                    if (text.isNotBlank()) {
                        val file = ToolFiles.writeText(
                            ToolFiles.downloadsDir(context),
                            "fetch-${ToolFiles.stamp()}.txt",
                            text
                        )
                        note = "Saved ${file.name}"
                    }
                }
            }) { Text("Save to downloads") }
            if (note.isNotBlank()) Text(note, style = MaterialTheme.typography.labelSmall)
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            )
        }
    }
}
