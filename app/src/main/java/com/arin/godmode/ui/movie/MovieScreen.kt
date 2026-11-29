package com.arin.godmode.ui.movie

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MovieViewModel(private val container: AppContainer) : ViewModel() {

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _premise = MutableStateFlow("")
    val premise = _premise.asStateFlow()

    private val _style = MutableStateFlow("Thriller")
    val style = _style.asStateFlow()

    private val _minutes = MutableStateFlow("3")
    val minutes = _minutes.asStateFlow()

    private val _output = MutableStateFlow("")
    val output = _output.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var job: Job? = null

    val styles = listOf("Thriller", "Sci-fi", "Drama", "Comedy", "Horror", "Documentary")

    fun setTitle(value: String) {
        _title.value = value
    }

    fun setPremise(value: String) {
        _premise.value = value
    }

    fun setStyle(value: String) {
        _style.value = value
    }

    fun setMinutes(value: String) {
        _minutes.value = value.filter { it.isDigit() }.take(3)
    }

    fun stop() {
        job?.cancel()
        _busy.value = false
    }

    fun generate() {
        if (_busy.value) return
        val premise = _premise.value.trim()
        if (premise.length < 8) {
            _error.value = "Describe the premise in a sentence first"
            return
        }
        job = viewModelScope.launch {
            _busy.value = true
            _error.value = null
            _output.value = ""
            val app = container.settings.currentApp()
            if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
                _error.value = "Set your model and its address in Settings first"
                _busy.value = false
                return@launch
            }
            val length = _minutes.value.ifBlank { "3" }
            val prompt = buildString {
                appendLine("Write a complete shot-by-shot screenplay for a short film.")
                appendLine("Title: ${_title.value.trim().ifBlank { "Untitled" }}")
                appendLine("Genre and style: ${_style.value}")
                appendLine("Target running time: $length minutes")
                appendLine("Premise: $premise")
                appendLine()
                appendLine("Format every scene exactly like this:")
                appendLine("SCENE n - INT/EXT LOCATION - DAY/NIGHT")
                appendLine("Action lines in plain prose.")
                appendLine("CHARACTER NAME: dialogue.")
                appendLine()
                appendLine("Keep it shootable with two actors and one location set. Continue to the final scene, no summary at the end.")
            }
            val builder = StringBuilder()
            runCatching {
                container.api.stream(
                    baseUrl = app.mainBaseUrl,
                    apiKey = app.mainApiKey,
                    format = app.mainFormat,
                    model = app.mainModel,
                    preamble = "You are a screenwriter. Output only the screenplay itself.",
                    messages = listOf("user" to prompt),
                    opening = null,
                    sampling = Sampling(temperature = 0.8, maxTokens = 1800),
                    shape = false,
                    providerOrder = emptyList()
                ).collect { piece ->
                    builder.append(piece)
                    _output.value = builder.toString()
                }
            }.onFailure { _error.value = it.message ?: "The model call failed" }
            if (_output.value.isBlank() && _error.value == null) {
                _output.value = builder.toString()
            }
            _busy.value = false
        }
    }

    fun save() {
        val body = _output.value.trim()
        if (body.isBlank()) {
            _error.value = "Nothing to save yet"
            return
        }
        viewModelScope.launch {
            container.artifacts.add(
                title = _title.value.trim().ifBlank { "Screenplay" },
                language = "markdown",
                code = body
            )
            _error.value = "Saved to artifacts"
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = buildViewModel { MovieViewModel(container) }
    val title by vm.title.collectAsStateWithLifecycle()
    val premise by vm.premise.collectAsStateWithLifecycle()
    val style by vm.style.collectAsStateWithLifecycle()
    val minutes by vm.minutes.collectAsStateWithLifecycle()
    val output by vm.output.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Movie Maker", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "New screenplay") {
                OutlinedTextField(
                    value = title,
                    onValueChange = vm::setTitle,
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = premise,
                    onValueChange = vm::setPremise,
                    label = { Text("Premise") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    vm.styles.take(3).forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { vm.setStyle(option) },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = minutes,
                    onValueChange = vm::setMinutes,
                    label = { Text("Minutes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = if (busy) "Writing…" else "Write screenplay",
                        enabled = !busy,
                        onClick = { vm.generate() }
                    )
                }
                if (output.isNotBlank()) {
                    PrimaryButton(text = "Save to artifacts") { vm.save() }
                }
                ErrorText(error)
            }

            if (output.isNotBlank()) {
                SectionCard(title = "Screenplay") {
                    SelectionContainer {
                        Text(output, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
