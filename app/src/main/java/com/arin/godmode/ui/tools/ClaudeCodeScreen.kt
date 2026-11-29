package com.arin.godmode.ui.tools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.OutputBox
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClaudeCodeViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val task: String = "",
        val language: String = "Kotlin",
        val output: String = "",
        val busy: Boolean = false,
        val error: String? = null,
        val saved: String = ""
    )

    val languages = listOf("Kotlin", "Python", "JavaScript", "Shell", "HTML")

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    fun onTask(value: String) {
        _ui.value = _ui.value.copy(task = value)
    }

    fun onLanguage(value: String) {
        _ui.value = _ui.value.copy(language = value)
    }

    fun run() {
        val task = _ui.value.task.trim()
        if (task.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Describe what the code should do")
            return
        }
        if (_ui.value.busy) return
        _ui.value = _ui.value.copy(busy = true, error = null, output = "", saved = "")
        val language = _ui.value.language
        viewModelScope.launch {
            runCatching {
                val app = container.settings.currentApp()
                if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
                    error("Set your model and its address in Settings first")
                }
                val builder = StringBuilder()
                container.api.stream(
                    baseUrl = app.mainBaseUrl,
                    apiKey = app.mainApiKey,
                    format = app.mainFormat,
                    model = app.mainModel,
                    preamble = "You are a coding agent. Reply with one complete $language file inside a fenced block, " +
                        "then three short lines: how to run it, what it needs, what to change first. No preamble.",
                    messages = listOf("user" to task),
                    opening = null,
                    sampling = Sampling(temperature = 0.2),
                    shape = false,
                    providerOrder = emptyList()
                ).collect { piece ->
                    builder.append(piece)
                    _ui.value = _ui.value.copy(output = builder.toString())
                }
            }.onFailure { failure ->
                _ui.value = _ui.value.copy(error = failure.message ?: "The call failed")
            }
            _ui.value = _ui.value.copy(busy = false)
        }
    }

    fun save() {
        val output = _ui.value.output
        if (output.isBlank()) return
        viewModelScope.launch {
            container.artifacts.add(_ui.value.task.take(48).ifBlank { "Code" }, _ui.value.language.uppercase(), output)
            _ui.value = _ui.value.copy(saved = "Saved to artifacts")
        }
    }
}

@Composable
fun ClaudeCodeScreen(container: AppContainer, onBack: () -> Unit) {
    val model = buildViewModel<ClaudeCodeViewModel> { ClaudeCodeViewModel(container) }
    val ui by model.ui.collectAsState()

    ScreenScaffold(title = "Claude Code", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "A coding agent: it writes one file, then tells you how to run it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = ui.task,
                onValueChange = model::onTask,
                label = { Text("What should the code do?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                model.languages.forEach { language ->
                    FilterChip(
                        selected = ui.language == language,
                        onClick = { model.onLanguage(language) },
                        label = { Text(language) }
                    )
                }
            }
            if (ui.busy) CircularProgressIndicator()
            PrimaryButton(text = if (ui.busy) "Writing…" else "Write the code", enabled = !ui.busy) { model.run() }
            ErrorText(ui.error)

            if (ui.output.isBlank() && !ui.busy) {
                EmptyState("No code yet")
            } else if (ui.output.isNotBlank()) {
                SectionCard(title = ui.language) { OutputBox(ui.output) }
                PrimaryButton(text = "Save to artifacts") { model.save() }
                if (ui.saved.isNotBlank()) {
                    Text(ui.saved, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
