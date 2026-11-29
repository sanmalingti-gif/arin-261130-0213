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
import androidx.compose.material3.CircularProgressIndicator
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

@Composable
fun SearchScreen(container: AppContainer, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(listOf<Pair<String, String>>()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(title = "Web search", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (query.isNotBlank()) {
                        busy = true
                        error = null
                        scope.launch {
                            val result = container.web.search(query)
                            results = result.getOrElse { emptyList() }
                            error = result.exceptionOrNull()?.message
                            busy = false
                        }
                    }
                }) { Text("Go") }
            }
            if (busy) CircularProgressIndicator(Modifier.padding(16.dp))
            if (error != null) Text(error.orEmpty(), Modifier.padding(12.dp), style = MaterialTheme.typography.labelMedium)
            LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(results) { pair ->
                    Column {
                        Text(pair.second, style = MaterialTheme.typography.bodyMedium)
                        Text(pair.first, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
