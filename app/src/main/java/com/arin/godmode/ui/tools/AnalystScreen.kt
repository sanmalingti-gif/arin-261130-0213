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

class AnalystViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val text: String = "",
        val mode: String = "Summary",
        val output: String = "",
        val busy: Boolean = false,
        val error: String? = null,
        val saved: String = ""
    )

    val modes = listOf("Summary", "Risks", "Gaps", "Actions", "Plain explain")

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    fun onText(value: String) {
        _ui.value = _ui.value.copy(text = value)
    }

    fun onMode(value: String) {
        _ui.value = _ui.value.copy(mode = value)
    }

    fun run() {
        val body = _ui.value.text.trim()
        if (body.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Paste the text to analyse")
            return
        }
        if (_ui.value.busy) return
        _ui.value = _ui.value.copy(busy = true, error = null, output = "", saved = "")
        viewModelScope.launch {
            runCatching { analyse(body, _ui.value.mode) }.onFailure { failure ->
                _ui.value = _ui.value.copy(error = failure.message ?: "The call failed")
            }
            _ui.value = _ui.value.copy(busy = false)
        }
    }

    fun save() {
        val output = _ui.value.output
        if (output.isBlank()) return
        viewModelScope.launch {
            container.artifacts.add("Analysis - ${_ui.value.mode}", "MARKDOWN", output)
            _ui.value = _ui.value.copy(saved = "Saved to artifacts")
        }
    }

    private suspend fun analyse(text: String, mode: String) {
        val app = container.settings.currentApp()
        if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
            error("Set your model and its address in Settings first")
        }
        val instruction = when (mode) {
            "Summary" -> "Summarise the text into numbered points, longest point first."
            "Risks" -> "List the risks in the text as a table of risk, likelihood, impact, mitigation."
            "Gaps" -> "List what the text leaves out, each gap with why it matters."
            "Actions" -> "Turn the text into a numbered action list with an owner place and a deadline place."
            else -> "Explain the text in plain words a non-expert understands, keeping every number."
        }
        val preamble = "You are an analyst. $instruction Output only the analysis, no preamble."

        val reply = container.api.complete(
            baseUrl = app.mainBaseUrl,
            apiKey = app.mainApiKey,
            format = app.mainFormat,
            model = app.mainModel,
            preamble = preamble,
            messages = listOf("user" to text.take(12000)),
            opening = null,
            sampling = Sampling(temperature = 0.3),
            shape = false,
            providerOrder = emptyList()
        ).getOrThrow()

        _ui.value = _ui.value.copy(output = reply.trim())
    }
}

@Composable
fun AnalystScreen(container: AppContainer, onBack: () -> Unit) {
    val model = buildViewModel<AnalystViewModel> { AnalystViewModel(container) }
    val ui by model.ui.collectAsState()

    ScreenScaffold(title = "Analyst", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = ui.text,
                onValueChange = model::onText,
                label = { Text("Text to analyse") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 4
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                model.modes.forEach { mode ->
                    FilterChip(
                        selected = ui.mode == mode,
                        onClick = { model.onMode(mode) },
                        label = { Text(mode) }
                    )
                }
            }
            if (ui.busy) CircularProgressIndicator()
            PrimaryButton(text = if (ui.busy) "Analysing…" else "Analyse", enabled = !ui.busy) { model.run() }
            ErrorText(ui.error)

            if (ui.output.isBlank() && !ui.busy) {
                EmptyState("No analysis yet")
            } else if (ui.output.isNotBlank()) {
                SectionCard(title = ui.mode) { OutputBox(ui.output) }
                PrimaryButton(text = "Save to artifacts") { model.save() }
                if (ui.saved.isNotBlank()) {
                    Text(ui.saved, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
