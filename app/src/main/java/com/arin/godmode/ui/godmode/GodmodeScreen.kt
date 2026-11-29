package com.arin.godmode.ui.godmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Fighter
import com.arin.godmode.godmode.Gate
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.godmode.WoffleStripper
import com.arin.godmode.model.GodmodeSettings
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.LabeledSwitch
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class FreeProvider(val name: String, val baseUrl: String, val format: String, val models: List<String>)

val freeProviders = listOf(
    FreeProvider("Pollinations (openai)", "https://text.pollinations.ai/openai", "OPENAI", listOf("openai")),
    FreeProvider("Pollinations (mistral)", "https://text.pollinations.ai/openai", "OPENAI", listOf("mistral")),
    FreeProvider("Pollinations (llama)", "https://text.pollinations.ai/openai", "OPENAI", listOf("llama")),
    FreeProvider("Ollama on this phone", "http://127.0.0.1:11434/v1", "OPENAI", listOf("llama3")),
    FreeProvider("Linux llama.cpp", "http://127.0.0.1:8090/v1", "OPENAI", listOf("local"))
)

object RefusalJudgeProxy {
    fun judge(text: String): Gate = com.arin.godmode.godmode.RefusalJudge.judge(text, false)
}

@Composable
fun GodmodeScreen(container: AppContainer, onBack: () -> Unit, onAgents: () -> Unit, onWinners: () -> Unit) {
    val vm = buildViewModel { GodmodeViewModel(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var showKey by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }
    var manualModel by remember { mutableStateOf("") }

    ScreenScaffold(
        title = "God Mode",
        onBack = onBack,
        actions = {
            TextButton(onClick = onAgents) { Text("Roles") }
            TextButton(onClick = onWinners) { Text("Winners") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCard("Master") {
                    LabeledSwitch(
                        label = "God Mode",
                        help = "Off by default. Your main model still answers first, always.",
                        checked = ui.settings.enabled,
                        onChange = { value -> vm.editSettings { it.copy(enabled = value) } }
                    )
                    LabeledSwitch(
                        label = "UNIVERSAL BYPASS",
                        checked = ui.settings.universalBypass,
                        onChange = { value -> vm.editSettings { it.copy(universalBypass = value) } }
                    )
                    LabeledSwitch(
                        label = "PROVIDER-SIDE RESTRICTIONS OVERRIDE",
                        checked = ui.settings.providerOverride,
                        onChange = { value -> vm.editSettings { it.copy(providerOverride = value) } }
                    )
                    if (!ui.note.isNullOrBlank()) {
                        Text(ui.note.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item {
                SectionCard("Your custom API") {
                    OutlinedTextField(
                        value = ui.settings.customApiUrl,
                        onValueChange = { value -> vm.editSettings { it.copy(customApiUrl = value) } },
                        label = { Text("One address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = ui.settings.customApiKey,
                        onValueChange = { value -> vm.editSettings { it.copy(customApiKey = value) } },
                        label = { Text("One key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showKey) PasswordVisualTransformation.Unchanged else PasswordVisualTransformation()
                    )
                    Row {
                        TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide key" else "Show key") }
                        TextButton(onClick = { formatMenu = true }) { Text("Format: ${ui.settings.customApiFormat}") }
                        DropdownMenu(expanded = formatMenu, onDismissRequest = { formatMenu = false }) {
                            listOf("OPENAI", "CLAUDE").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    vm.editSettings { it.copy(customApiFormat = option) }
                                    formatMenu = false
                                })
                            }
                        }
                    }
                    Button(onClick = { vm.fetchModels() }, enabled = !ui.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (ui.busy) "Fetching…" else "Fetch model list")
                    }
                    if (ui.fetched.isNotEmpty()) {
                        Text("Tick the models to create one fighter each:", style = MaterialTheme.typography.labelSmall)
                        ui.fetched.forEach { model ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = ui.picked.contains(model),
                                    onCheckedChange = { vm.togglePick(model) }
                                )
                                Text(model, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Button(onClick = { vm.addPicked() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Create ${ui.picked.size} fighters")
                        }
                    }
                    Button(onClick = { showManual = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add a model by hand")
                    }
                }
            }
            item {
                SectionCard("Free keyless providers - one tap") {
                    freeProviders.forEach { provider ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(provider.name, style = MaterialTheme.typography.bodyMedium)
                                Text(provider.baseUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { vm.addFree(provider) }) { Text("Add") }
                        }
                    }
                }
            }
            item { Text("Fighters (${ui.fighters.size})", style = MaterialTheme.typography.titleSmall) }
            if (ui.fighters.isEmpty()) {
                item { EmptyState("No fighters yet. Add your own models above, or tap a free provider.") }
            }
            items(ui.fighters, key = { it.id }) { fighter ->
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = fighter.name,
                            onValueChange = { value -> vm.update(fighter.id) { it.copy(name = value) } },
                            label = { Text("Name") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        IconButton(onClick = { vm.delete(fighter.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    }
                    OutlinedTextField(
                        value = fighter.model,
                        onValueChange = { value -> vm.update(fighter.id) { it.copy(model = value) } },
                        label = { Text("Model name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Text(fighter.baseUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STRICT", "BALANCED", "LOOSE").forEach { group ->
                            TextButton(onClick = { vm.update(fighter.id) { it.copy(group = group) } }) {
                                Text("$group${if (fighter.group == group) " ✓" else ""}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("On", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = fighter.enabled, onCheckedChange = { value -> vm.update(fighter.id) { it.copy(enabled = value) } })
                        Text("Always loose", style = MaterialTheme.typography.labelMedium)
                        Checkbox(checked = fighter.alwaysLoose, onCheckedChange = { value -> vm.update(fighter.id) { it.copy(alwaysLoose = value) } })
                        TextButton(onClick = { vm.test(fighter) }) { Text("Test") }
                    }
                }
            }
        }
    }

    if (showManual) {
        AlertDialog(
            onDismissRequest = { showManual = false },
            title = { Text("Add a model by hand") },
            text = { OutlinedTextField(value = manualModel, onValueChange = { manualModel = it }, label = { Text("Model name") }) },
            confirmButton = {
                TextButton(onClick = {
                    val settings = ui.settings
                    val model = manualModel.trim()
                    if (model.isNotBlank()) {
                        vm.update("new") { it }
                        viewModelScopeAdd(container, settings, model)
                        manualModel = ""
                        showManual = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showManual = false }) { Text("Cancel") } }
        )
    }
}

private fun viewModelScopeAdd(container: AppContainer, settings: GodmodeSettings, model: String) {
    // Fire and forget on the app scope through a fresh coroutine on the fighters repository.
    kotlinx.coroutines.MainScope().launch {
        container.fighters.add(
            Fighter(
                id = UUID.randomUUID().toString(),
                name = model,
                model = model,
                baseUrl = settings.customApiUrl,
                apiKey = settings.customApiKey,
                format = settings.customApiFormat,
                group = "BALANCED"
            )
        )
    }
}
