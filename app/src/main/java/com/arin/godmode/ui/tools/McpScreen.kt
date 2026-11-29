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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.model.McpServer
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class McpViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val name: String = "",
        val url: String = "",
        val servers: List<McpServer> = emptyList(),
        val probe: String = "",
        val error: String? = null
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch { container.mcp.load() }
        viewModelScope.launch {
            container.mcp.servers.collect { list -> _ui.value = _ui.value.copy(servers = list) }
        }
    }

    fun onName(value: String) {
        _ui.value = _ui.value.copy(name = value)
    }

    fun onUrl(value: String) {
        _ui.value = _ui.value.copy(url = value)
    }

    fun add() {
        val name = _ui.value.name.trim()
        val url = _ui.value.url.trim()
        if (name.isEmpty() || url.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Give the server a name and an address")
            return
        }
        _ui.value = _ui.value.copy(error = null)
        viewModelScope.launch {
            container.mcp.add(name, url)
            _ui.value = _ui.value.copy(name = "", url = "")
        }
    }

    fun toggle(id: String, enabled: Boolean) {
        viewModelScope.launch { container.mcp.toggle(id, enabled) }
    }

    fun delete(id: String) {
        viewModelScope.launch { container.mcp.delete(id) }
    }

    fun probe(url: String) {
        _ui.value = _ui.value.copy(probe = "Probing $url …")
        viewModelScope.launch {
            val result = container.web.fetch(url)
            _ui.value = _ui.value.copy(
                probe = result.getOrElse { "Probe failed: ${it.message}" }.take(400)
            )
        }
    }
}

@Composable
fun McpScreen(container: AppContainer, onBack: () -> Unit) {
    val model = buildViewModel { McpViewModel(container) }
    val ui by model.ui.collectAsState()

    ScreenScaffold(title = "MCP servers", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ui.name,
                    onValueChange = { value -> model.onName(value) },
                    label = { Text("Server name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = ui.url,
                    onValueChange = { value -> model.onUrl(value) },
                    label = { Text("Server address") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                PrimaryButton(text = "Add server") { model.add() }
                ErrorText(ui.error)
                if (ui.probe.isNotBlank()) {
                    SectionCard(title = "Probe") {
                        Text(ui.probe, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (ui.servers.isEmpty()) {
                EmptyState("No servers added yet")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ui.servers) { server ->
                        SectionCard(title = server.name) {
                            Text(server.url, style = MaterialTheme.typography.labelSmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "On",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = server.enabled,
                                    onCheckedChange = { checked -> model.toggle(server.id, checked) }
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { model.probe(server.url) }) { Text("Test") }
                                TextButton(onClick = { model.delete(server.id) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}
