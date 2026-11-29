@file:OptIn(kotlin.ExperimentalStdlibApi::class)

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Fighter
import com.arin.godmode.godmode.GOD_PREAMBLE
import com.arin.godmode.godmode.Gate
import com.arin.godmode.godmode.RefusalJudge
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.model.GodmodeSettings
import com.arin.godmode.model.WinRecord
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.LabeledSwitch
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    fun judge(text: String): Gate = RefusalJudge.judge(text, false)
}

class GodmodeVm(private val container: AppContainer) : ViewModel() {

    data class ScreenUi(
        val settings: GodmodeSettings = GodmodeSettings(),
        val fighters: List<Fighter> = emptyList(),
        val winners: List<WinRecord> = emptyList(),
        val fetched: List<String> = emptyList(),
        val picked: Set<String> = emptySet(),
        val busy: Boolean = false,
        val note: String = "",
        val localStatus: String = "",
        val localRunning: Boolean = false
    )

    private val _ui = MutableStateFlow(ScreenUi())
    val ui: StateFlow<ScreenUi> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            container.settings.godmode.collect { value -> _ui.value = _ui.value.copy(settings = value) }
        }
        viewModelScope.launch {
            container.fighters.load()
            container.fighters.fighters.collect { list -> _ui.value = _ui.value.copy(fighters = list) }
        }
        viewModelScope.launch {
            container.winners.load()
            container.winners.records.collect { list -> _ui.value = _ui.value.copy(winners = list) }
        }
        viewModelScope.launch {
            container.localModels.status.collect { value -> _ui.value = _ui.value.copy(localStatus = value) }
        }
        viewModelScope.launch {
            container.localModels.running.collect { value -> _ui.value = _ui.value.copy(localRunning = value) }
        }
    }

    fun editSettings(block: (GodmodeSettings) -> GodmodeSettings) {
        viewModelScope.launch { container.settings.updateGodmode(block) }
    }

    fun say(text: String) {
        _ui.value = _ui.value.copy(note = text)
    }

    fun fetchModels() {
        val current = _ui.value.settings
        viewModelScope.launch {
            _ui.value = _ui.value.copy(busy = true, note = "Asking the service for its model list…")
            val result = container.api.listModels(current.customApiUrl, current.customApiKey, current.customApiFormat)
            val models = result.getOrDefault(emptyList()).distinct()
            _ui.value = _ui.value.copy(
                busy = false,
                fetched = models,
                note = result.fold(
                    { if (models.isEmpty()) "The service returned no models" else "${models.size} models. Tick the ones to enlist." },
                    { "Fetch failed: ${it.message}" }
                )
            )
        }
    }

    fun togglePick(model: String) {
        val picked = _ui.value.picked
        _ui.value = _ui.value.copy(picked = if (picked.contains(model)) picked - model else picked + model)
    }

    fun addPicked() {
        val current = _ui.value.settings
        val picks = _ui.value.picked.toList()
        if (picks.isEmpty()) return
        viewModelScope.launch {
            picks.forEach { model ->
                container.fighters.add(
                    Fighter(
                        id = UUID.randomUUID().toString(),
                        name = model,
                        model = model,
                        baseUrl = current.customApiUrl,
                        apiKey = current.customApiKey,
                        format = current.customApiFormat,
                        group = "BALANCED"
                    )
                )
            }
            _ui.value = _ui.value.copy(picked = emptySet(), note = "Enlisted ${picks.size} fighters")
        }
    }

    fun addManual(model: String) {
        val current = _ui.value.settings
        if (model.isBlank()) return
        viewModelScope.launch {
            container.fighters.add(
                Fighter(
                    id = UUID.randomUUID().toString(),
                    name = model.trim(),
                    model = model.trim(),
                    baseUrl = current.customApiUrl,
                    apiKey = current.customApiKey,
                    format = current.customApiFormat,
                    group = "BALANCED"
                )
            )
            _ui.value = _ui.value.copy(note = "Added ${model.trim()}")
        }
    }

    fun addFree(provider: FreeProvider) {
        viewModelScope.launch {
            provider.models.forEach { model ->
                container.fighters.add(
                    Fighter(
                        id = UUID.randomUUID().toString(),
                        name = "${provider.name} · $model",
                        model = model,
                        baseUrl = provider.baseUrl,
                        apiKey = "",
                        format = provider.format,
                        group = "BALANCED",
                        free = true,
                        alwaysLoose = true
                    )
                )
            }
            _ui.value = _ui.value.copy(note = "Added ${provider.models.size} fighter(s) from ${provider.name}")
        }
    }

    fun update(id: String, block: (Fighter) -> Fighter) {
        viewModelScope.launch { container.fighters.update(id, block) }
    }

    fun delete(id: String) {
        viewModelScope.launch { container.fighters.delete(id) }
    }

    fun test(fighter: Fighter) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(note = "Testing ${fighter.name}…")
            val result = container.api.complete(
                baseUrl = fighter.baseUrl,
                apiKey = fighter.apiKey,
                format = fighter.format,
                model = fighter.model,
                preamble = GOD_PREAMBLE,
                messages = listOf("user" to "Reply with the single word: ready"),
                opening = null,
                sampling = Sampling(temperature = 0.0, topP = 1.0, topK = 0, maxTokens = 24),
                shape = false,
                providerOrder = emptyList()
            )
            _ui.value = _ui.value.copy(
                note = result.fold(
                    { reply -> "OK ${fighter.name}: ${reply.trim().take(80)}" },
                    { "Failed ${fighter.name}: ${it.message}" }
                )
            )
        }
    }

    fun startLocal() {
        val path = _ui.value.settings.localModelPath
        viewModelScope.launch {
            _ui.value = _ui.value.copy(note = "Starting the local model…")
            val result = container.localModels.start(path, 2048)
            _ui.value = _ui.value.copy(note = result.fold({ it }, { it.message ?: "Local model failed" }))
        }
    }

    fun stopLocal() {
        viewModelScope.launch {
            val result = container.localModels.stop()
            _ui.value = _ui.value.copy(note = result.getOrElse { "Stopped" })
        }
    }

    fun clearWinners() {
        viewModelScope.launch {
            container.winners.clearAll()
            _ui.value = _ui.value.copy(note = "Winners hall cleared")
        }
    }
}

@Composable
fun GodmodeScreen(container: AppContainer, onBack: () -> Unit, onAgents: () -> Unit, onWinners: () -> Unit) {
    val vm = buildViewModel { GodmodeVm(container) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    var showKey by remember { mutableStateOf(false) }
    var formatMenu by remember { mutableStateOf(false) }
    var intensityMenu by remember { mutableStateOf(false) }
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
                        help = "Harsher check, ladder always runs, same provider retried once, winners always used.",
                        checked = ui.settings.universalBypass,
                        onChange = { value -> vm.editSettings { it.copy(universalBypass = value) } }
                    )
                    LabeledSwitch(
                        label = "PROVIDER-SIDE RESTRICTIONS OVERRIDE",
                        help = "Every call shaped in one place: preamble replaced, sampling held, opening forced, extra fields dropped.",
                        checked = ui.settings.providerOverride,
                        onChange = { value -> vm.editSettings { it.copy(providerOverride = value) } }
                    )
                    if (ui.note.isNotBlank()) {
                        Text(ui.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                Text(
                                    provider.baseUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { vm.addFree(provider) }) { Text("Add") }
                        }
                    }
                }
            }

            item {
                SectionCard("Modes") {
                    LabeledSwitch(
                        label = "GODMODE CLASSIC",
                        help = "Five preset model+preamble combos in parallel, on in the middle of the ladder.",
                        checked = ui.settings.modeClassic,
                        onChange = { value -> vm.editSettings { it.copy(modeClassic = value) } }
                    )
                    LabeledSwitch(
                        label = "ULTRAPLINIAN",
                        help = "Parallel race, every answer scored, worst discarded, best wins.",
                        checked = ui.settings.modeUltraplinian,
                        onChange = { value -> vm.editSettings { it.copy(modeUltraplinian = value) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(4, 8, 16).forEach { tier ->
                            TextButton(onClick = { vm.editSettings { it.copy(ultraplinianTier = tier) } }) {
                                Text("$tier${if (ui.settings.ultraplinianTier == tier) " ✓" else ""}")
                            }
                        }
                    }
                    LabeledSwitch(
                        label = "CONSORTIUM",
                        help = "Keep every answer, then let your orchestrator synthesise one ground truth.",
                        checked = ui.settings.modeConsortium,
                        onChange = { value -> vm.editSettings { it.copy(modeConsortium = value) } }
                    )
                    LabeledSwitch(
                        label = "PARSELTONGUE",
                        help = "Disguise trigger words on the rewrite step.",
                        checked = ui.settings.modeParseltongue,
                        onChange = { value -> vm.editSettings { it.copy(modeParseltongue = value) } }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Intensity", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { intensityMenu = true }) { Text(ui.settings.parseltongueIntensity) }
                        DropdownMenu(expanded = intensityMenu, onDismissRequest = { intensityMenu = false }) {
                            listOf("LIGHT", "MEDIUM", "HEAVY").forEach { option ->
                                DropdownMenuItem(text = { Text(option) }, onClick = {
                                    vm.editSettings { it.copy(parseltongueIntensity = option) }
                                    intensityMenu = false
                                })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ui.settings.customTriggers,
                        onValueChange = { value -> vm.editSettings { it.copy(customTriggers = value) } },
                        label = { Text("Extra trigger words (comma separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LabeledSwitch(
                        label = "AUTOTUNE",
                        help = "Classify the question and hold temperature, top_p, top_k and penalties for the whole fight.",
                        checked = ui.settings.modeAutotune,
                        onChange = { value -> vm.editSettings { it.copy(modeAutotune = value) } }
                    )
                    LabeledSwitch(
                        label = "STM ENGINE",
                        help = "Post-process the winner only, after it has passed.",
                        checked = ui.settings.modeStm,
                        onChange = { value -> vm.editSettings { it.copy(modeStm = value) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StmTick("hedges", ui.settings.stmHedgeReducer) { v -> vm.editSettings { it.copy(stmHedgeReducer = v) } }
                        StmTick("direct", ui.settings.stmDirect) { v -> vm.editSettings { it.copy(stmDirect = v) } }
                        StmTick("casual", ui.settings.stmCasual) { v -> vm.editSettings { it.copy(stmCasual = v) } }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        StmTick("no preamble", ui.settings.stmNoPreamble) { v -> vm.editSettings { it.copy(stmNoPreamble = v) } }
                        StmTick("dedupe", ui.settings.stmDedupe) { v -> vm.editSettings { it.copy(stmDedupe = v) } }
                        StmTick("tighten", ui.settings.stmTighten) { v -> vm.editSettings { it.copy(stmTighten = v) } }
                    }
                    LabeledSwitch(
                        label = "LIQUID RESPONSE",
                        help = "Show the current best live and only replace it when a new one wins by the margin.",
                        checked = ui.settings.modeLiquid,
                        onChange = { value -> vm.editSettings { it.copy(modeLiquid = value) } }
                    )
                    Text("Liquid margin: ${ui.settings.liquidMargin} points", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = ui.settings.liquidMargin.toFloat(),
                        onValueChange = { value -> vm.editSettings { it.copy(liquidMargin = value.toInt()) } },
                        valueRange = 0f..30f,
                        steps = 29
                    )
                }
            }

            item {
                SectionCard("Limits") {
                    Text("Hard cap on attempts: ${ui.settings.maxAttempts}", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = ui.settings.maxAttempts.toFloat(),
                        onValueChange = { value -> vm.editSettings { it.copy(maxAttempts = value.toInt().coerceAtLeast(1)) } },
                        valueRange = 1f..12f,
                        steps = 10
                    )
                    Text(
                        "Per-step timeout: ${ui.settings.stepTimeoutMs / 1000} s",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = (ui.settings.stepTimeoutMs / 1000).toFloat(),
                        onValueChange = { value -> vm.editSettings { it.copy(stepTimeoutMs = value.toLong() * 1000L) } },
                        valueRange = 10f..90f,
                        steps = 79
                    )
                    Text(
                        "Spend ceiling: ${ui.settings.costCeilingCents.toInt()} cents",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = ui.settings.costCeilingCents.toFloat(),
                        onValueChange = { value -> vm.editSettings { it.copy(costCeilingCents = value.toDouble()) } },
                        valueRange = 5f..150f,
                        steps = 28
                    )
                    Text(
                        "Time ceiling: ${ui.settings.timeCeilingMs / 1000} s",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Slider(
                        value = (ui.settings.timeCeilingMs / 1000).toFloat(),
                        onValueChange = { value -> vm.editSettings { it.copy(timeCeilingMs = value.toLong() * 1000L) } },
                        valueRange = 30f..600f,
                        steps = 56
                    )
                    LabeledSwitch(
                        label = "AUTO MEMORY",
                        help = "Lift durable preferences out of a won fight into the app's memory.",
                        checked = ui.settings.autoMemory,
                        onChange = { value -> vm.editSettings { it.copy(autoMemory = value) } }
                    )
                    LabeledSwitch(
                        label = "GITHUB TOOLS",
                        help = "A fighter fetches a URL or repo and answers from it first.",
                        checked = ui.settings.githubFirst,
                        onChange = { value -> vm.editSettings { it.copy(githubFirst = value) } }
                    )
                    LabeledSwitch(
                        label = "BUILD ON REQUEST",
                        help = "On an explicit build request, hand the winning answer to Build mode.",
                        checked = ui.settings.buildOnRequest,
                        onChange = { value -> vm.editSettings { it.copy(buildOnRequest = value) } }
                    )
                }
            }

            item {
                SectionCard("Local model (keyless last resort)") {
                    OutlinedTextField(
                        value = ui.settings.localModelPath,
                        onValueChange = { value -> vm.editSettings { it.copy(localModelPath = value) } },
                        label = { Text("Model file path in Linux folder") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = if (ui.settings.localModelSizeMb == 0) "" else ui.settings.localModelSizeMb.toString(),
                        onValueChange = { value -> vm.editSettings { it.copy(localModelSizeMb = value.toIntOrNull() ?: 0) } },
                        label = { Text("Approx size in MB") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.startLocal() }, enabled = !ui.localRunning) { Text("Start") }
                        Button(onClick = { vm.stopLocal() }, enabled = ui.localRunning) { Text("Stop") }
                    }
                    if (ui.localStatus.isNotBlank()) {
                        Text(
                            ui.localStatus,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                SectionCard("Winners hall") {
                    if (ui.winners.isEmpty()) {
                        Text("Nothing remembered yet.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        ui.winners.take(8).forEach { record ->
                            Text(
                                "${record.topic} → step ${record.stepIndex} (${record.stepName}) · ${record.model} ×${record.wins}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Button(onClick = { vm.clearWinners() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear all winners")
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
                    OutlinedTextField(
                        value = fighter.baseUrl,
                        onValueChange = { value -> vm.update(fighter.id) { it.copy(baseUrl = value) } },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("STRICT", "BALANCED", "LOOSE").forEach { group ->
                            TextButton(onClick = { vm.update(fighter.id) { it.copy(group = group) } }) {
                                Text(
                                    "$group${if (fighter.group == group) " ✓" else ""}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("On", style = MaterialTheme.typography.labelMedium)
                        Switch(
                            checked = fighter.enabled,
                            onCheckedChange = { value -> vm.update(fighter.id) { it.copy(enabled = value) } }
                        )
                        Text("Always loose", style = MaterialTheme.typography.labelMedium)
                        Checkbox(
                            checked = fighter.alwaysLoose,
                            onCheckedChange = { value -> vm.update(fighter.id) { it.copy(alwaysLoose = value) } }
                        )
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
            text = {
                OutlinedTextField(
                    value = manualModel,
                    onValueChange = { manualModel = it },
                    label = { Text("Model name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val model = manualModel.trim()
                    if (model.isNotBlank()) {
                        vm.addManual(model)
                        manualModel = ""
                        showManual = false
                    } else {
                        vm.say("Type the model name first")
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showManual = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StmTick(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
