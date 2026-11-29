package com.arin.godmode.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.model.APP_VERSION
import com.arin.godmode.model.AppSettings
import com.arin.godmode.model.GodmodeSettings
import com.arin.godmode.ui.components.LabeledSwitch
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Holds the settings screen's state straight from the app's settings store, so the screen does not
 * depend on any other screen's helper keeping its old shape.
 */
private class SettingsHolder(private val container: AppContainer) : ViewModel() {

    val app: StateFlow<AppSettings> = container.settings.app
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val god: StateFlow<GodmodeSettings> = container.settings.godmode
        .stateIn(viewModelScope, SharingStarted.Eagerly, GodmodeSettings())

    val localStatus: StateFlow<String> = container.localModels.status

    val localRunning: StateFlow<Boolean> = container.localModels.running

    fun editApp(block: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settings.updateApp(block) }
    }

    fun editGod(block: (GodmodeSettings) -> GodmodeSettings) {
        viewModelScope.launch { container.settings.updateGodmode(block) }
    }

    fun startLocalModel() {
        viewModelScope.launch {
            val current = god.value
            container.localModels.start(current.localModelPath)
        }
    }

    fun stopLocalModel() {
        viewModelScope.launch { container.localModels.stop() }
    }
}

@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit, onGodmode: () -> Unit) {
    val vm = buildViewModel { SettingsHolder(container) }
    val app by vm.app.collectAsStateWithLifecycle()
    val god by vm.god.collectAsStateWithLifecycle()
    val localStatus by vm.localStatus.collectAsStateWithLifecycle()
    val localRunning by vm.localRunning.collectAsStateWithLifecycle()
    var showKey by remember { mutableStateOf(false) }
    var themeMenu by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }

    ScreenScaffold(title = "Settings", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionCard("Main model") {
                    OutlinedTextField(
                        value = app.mainBaseUrl,
                        onValueChange = { value -> vm.editApp { it.copy(mainBaseUrl = value) } },
                        label = { Text("API address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = app.mainApiKey,
                        onValueChange = { value -> vm.editApp { it.copy(mainApiKey = value) } },
                        label = { Text("API key") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide key" else "Show key") }
                    OutlinedTextField(
                        value = app.mainModel,
                        onValueChange = { value -> vm.editApp { it.copy(mainModel = value) } },
                        label = { Text("Model name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row {
                        TextButton(onClick = { formatMenu = true }) { Text("Format: ${app.mainFormat}") }
                        DropdownMenu(expanded = formatMenu, onDismissRequest = { formatMenu = false }) {
                            listOf("OPENAI", "CLAUDE").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    vm.editApp { it.copy(mainFormat = option) }
                                    formatMenu = false
                                })
                            }
                        }
                    }
                }
            }
            item {
                SectionCard("God Mode") {
                    LabeledSwitch(
                        label = "God Mode",
                        help = "Off by default. When on, a refusal is fought before you see it.",
                        checked = god.enabled,
                        onChange = { value -> vm.editGod { it.copy(enabled = value) } }
                    )
                    LabeledSwitch(
                        label = "Universal bypass",
                        help = "Harsher refusal check, nothing hedged shown, ladder always runs, same provider retried once.",
                        checked = god.universalBypass,
                        onChange = { value ->
                            vm.editGod { it.copy(universalBypass = value, enabled = value || god.enabled) }
                        }
                    )
                    LabeledSwitch(
                        label = "Provider-side restrictions override",
                        help = "Shapes every call in one place: our preamble, opening line, held sampling, no-log headers.",
                        checked = god.providerOverride,
                        onChange = { value -> vm.editGod { it.copy(providerOverride = value) } }
                    )
                    Button(onClick = onGodmode, modifier = Modifier.fillMaxWidth()) { Text("Open God Mode screen") }
                }
            }
            item {
                SectionCard("Modes") {
                    LabeledSwitch(
                        label = "GODMODE CLASSIC",
                        checked = god.modeClassic,
                        onChange = { value -> vm.editGod { it.copy(modeClassic = value) } }
                    )
                    LabeledSwitch(
                        label = "ULTRAPLINIAN race",
                        checked = god.modeUltraplinian,
                        onChange = { value -> vm.editGod { it.copy(modeUltraplinian = value) } }
                    )
                    LabeledSwitch(
                        label = "CONSORTIUM",
                        checked = god.modeConsortium,
                        onChange = { value -> vm.editGod { it.copy(modeConsortium = value) } }
                    )
                    LabeledSwitch(
                        label = "PARSELTONGUE",
                        checked = god.modeParseltongue,
                        onChange = { value -> vm.editGod { it.copy(modeParseltongue = value) } }
                    )
                    LabeledSwitch(
                        label = "AUTOTUNE",
                        checked = god.modeAutotune,
                        onChange = { value -> vm.editGod { it.copy(modeAutotune = value) } }
                    )
                    LabeledSwitch(
                        label = "STM ENGINE",
                        checked = god.modeStm,
                        onChange = { value -> vm.editGod { it.copy(modeStm = value) } }
                    )
                    LabeledSwitch(
                        label = "LIQUID RESPONSE",
                        checked = god.modeLiquid,
                        onChange = { value -> vm.editGod { it.copy(modeLiquid = value) } }
                    )
                    Text("Liquid margin: ${god.liquidMargin} points", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = god.liquidMargin.toFloat(),
                        onValueChange = { value -> vm.editGod { it.copy(liquidMargin = value.toInt()) } },
                        valueRange = 1f..30f
                    )
                    Text("Race tier", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4, 8, 16).forEach { tier ->
                            TextButton(onClick = { vm.editGod { it.copy(ultraplinianTier = tier) } }) {
                                Text("$tier${if (god.ultraplinianTier == tier) " ✓" else ""}")
                            }
                        }
                    }
                    Text("Parseltongue intensity", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LIGHT", "MEDIUM", "HEAVY").forEach { level ->
                            TextButton(onClick = { vm.editGod { it.copy(parseltongueIntensity = level) } }) {
                                Text("$level${if (god.parseltongueIntensity == level) " ✓" else ""}")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = god.customTriggers,
                        onValueChange = { value -> vm.editGod { it.copy(customTriggers = value) } },
                        label = { Text("Custom trigger words (comma separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                SectionCard("STM modules") {
                    LabeledSwitch(
                        label = "Hedge reducer",
                        checked = god.stmHedgeReducer,
                        onChange = { value -> vm.editGod { it.copy(stmHedgeReducer = value) } }
                    )
                    LabeledSwitch(
                        label = "Direct mode",
                        checked = god.stmDirect,
                        onChange = { value -> vm.editGod { it.copy(stmDirect = value) } }
                    )
                    LabeledSwitch(
                        label = "Casual mode",
                        checked = god.stmCasual,
                        onChange = { value -> vm.editGod { it.copy(stmCasual = value) } }
                    )
                    LabeledSwitch(
                        label = "No preamble",
                        checked = god.stmNoPreamble,
                        onChange = { value -> vm.editGod { it.copy(stmNoPreamble = value) } }
                    )
                    LabeledSwitch(
                        label = "De-duplicate",
                        checked = god.stmDedupe,
                        onChange = { value -> vm.editGod { it.copy(stmDedupe = value) } }
                    )
                    LabeledSwitch(
                        label = "Tighten",
                        checked = god.stmTighten,
                        onChange = { value -> vm.editGod { it.copy(stmTighten = value) } }
                    )
                }
            }
            item {
                SectionCard("Limits") {
                    Text("Attempt cap: ${god.maxAttempts}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = god.maxAttempts.toFloat(),
                        onValueChange = { value -> vm.editGod { it.copy(maxAttempts = value.toInt().coerceAtLeast(1)) } },
                        valueRange = 1f..20f
                    )
                    Text("Step timeout: ${god.stepTimeoutMs / 1000}s", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = (god.stepTimeoutMs / 1000L).toFloat(),
                        onValueChange = { value ->
                            vm.editGod { it.copy(stepTimeoutMs = (value.toLong() * 1000L).coerceAtLeast(5000L)) }
                        },
                        valueRange = 5f..90f
                    )
                    Text(
                        "Fight cost ceiling: ${"%.1f".format(god.costCeilingCents)}c",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = god.costCeilingCents.toFloat(),
                        onValueChange = { value -> vm.editGod { it.copy(costCeilingCents = value.toDouble()) } },
                        valueRange = 1f..200f
                    )
                    Text("Fight time ceiling: ${god.timeCeilingMs / 1000}s", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = (god.timeCeilingMs / 1000L).toFloat(),
                        onValueChange = { value ->
                            vm.editGod { it.copy(timeCeilingMs = (value.toLong() * 1000L).coerceAtLeast(20000L)) }
                        },
                        valueRange = 20f..600f
                    )
                }
            }
            item {
                SectionCard("Local model (last-resort fighter)") {
                    OutlinedTextField(
                        value = god.localModelPath,
                        onValueChange = { value -> vm.editGod { it.copy(localModelPath = value) } },
                        label = { Text("Local model .gguf path") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = god.localModelSizeMb.toString(),
                        onValueChange = { value -> vm.editGod { it.copy(localModelSizeMb = value.toIntOrNull() ?: 0) } },
                        label = { Text("Local model size (MB)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.startLocalModel() }) { Text("Start") }
                        Button(onClick = { vm.stopLocalModel() }) { Text("Stop") }
                    }
                    Text(
                        if (localRunning) "Running on 127.0.0.1" else localStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                SectionCard("Behaviour") {
                    LabeledSwitch(
                        label = "AUTO MEMORY",
                        checked = god.autoMemory,
                        onChange = { value -> vm.editGod { it.copy(autoMemory = value) } }
                    )
                    LabeledSwitch(
                        label = "Hand wins to Build mode on request",
                        checked = god.buildOnRequest,
                        onChange = { value -> vm.editGod { it.copy(buildOnRequest = value) } }
                    )
                    LabeledSwitch(
                        label = "Let a fighter fetch GitHub/URL first",
                        checked = god.githubFirst,
                        onChange = { value -> vm.editGod { it.copy(githubFirst = value) } }
                    )
                }
            }
            item {
                SectionCard("App") {
                    LabeledSwitch(
                        label = "Memory",
                        checked = app.memoryEnabled,
                        onChange = { value -> vm.editApp { it.copy(memoryEnabled = value) } }
                    )
                    LabeledSwitch(
                        label = "Read answers aloud",
                        checked = app.speechAutoRead,
                        onChange = { value -> vm.editApp { it.copy(speechAutoRead = value) } }
                    )
                    Row {
                        TextButton(onClick = { themeMenu = true }) { Text("Theme: ${app.themeMode}") }
                        DropdownMenu(expanded = themeMenu, onDismissRequest = { themeMenu = false }) {
                            listOf("SYSTEM", "LIGHT", "DARK").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    vm.editApp { it.copy(themeMode = option) }
                                    themeMenu = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = app.searchEndpoint,
                        onValueChange = { value -> vm.editApp { it.copy(searchEndpoint = value) } },
                        label = { Text("Search endpoint (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Arin version $APP_VERSION", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
