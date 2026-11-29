package com.arin.godmode.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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

class ReaViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val question: String = "",
        val trace: List<String> = emptyList(),
        val answer: String = "",
        val busy: Boolean = false,
        val error: String? = null,
        val saved: String = ""
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    fun onQuestion(value: String) {
        _ui.value = _ui.value.copy(question = value)
    }

    fun start() {
        val asked = _ui.value.question.trim()
        if (asked.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Type the question to research")
            return
        }
        if (_ui.value.busy) return
        _ui.value = _ui.value.copy(busy = true, error = null, answer = "", trace = emptyList(), saved = "")
        viewModelScope.launch {
            runCatching { research(asked) }.onFailure { failure ->
                _ui.value = _ui.value.copy(error = failure.message ?: "The research call failed")
            }
            _ui.value = _ui.value.copy(busy = false)
        }
    }

    fun save() {
        val answer = _ui.value.answer
        if (answer.isBlank()) return
        viewModelScope.launch {
            container.artifacts.add("REA: ${_ui.value.question.take(40)}", "MARKDOWN", answer)
            _ui.value = _ui.value.copy(saved = "Saved to artifacts")
        }
    }

    private suspend fun research(question: String) {
        val app = container.settings.currentApp()
        if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
            error("Set your model and its address in Settings first")
        }

        val evidence = StringBuilder()
        val trace = mutableListOf<String>()

        val leads = container.web.search(question).getOrElse { emptyList() }
        trace += "Search returned ${leads.size} leads"
        _ui.value = _ui.value.copy(trace = trace.toList())

        leads.take(3).forEach { lead ->
            val url = lead.first
            evidence.appendLine("LEAD $url")
            evidence.appendLine(lead.second.take(500))
            container.web.fetch(url).getOrNull()?.let { page ->
                evidence.appendLine("PAGE $url")
                evidence.appendLine(page.take(2500))
            }
            trace += "Read ${url.take(60)}"
            _ui.value = _ui.value.copy(trace = trace.toList())
        }

        if (evidence.isBlank()) {
            trace += "No web evidence found - answering from the model alone"
            _ui.value = _ui.value.copy(trace = trace.toList())
        }

        val preamble = "You are a research agent. Answer only from the evidence below. " +
            "Cite the source URL in brackets after each fact. Never invent a source."

        val reply = container.api.complete(
            baseUrl = app.mainBaseUrl,
            apiKey = app.mainApiKey,
            format = app.mainFormat,
            model = app.mainModel,
            preamble = preamble,
            messages = listOf("user" to "Question: $question\n\nEvidence:\n${evidence.take(9000)}"),
            opening = null,
            sampling = Sampling(temperature = 0.3),
            shape = false,
            providerOrder = emptyList()
        ).getOrThrow()

        trace += "Answered"
        _ui.value = _ui.value.copy(answer = reply.trim(), trace = trace.toList())
    }
}

@Composable
fun ReaScreen(container: AppContainer, onBack: () -> Unit) {
    val model = buildViewModel<ReaViewModel> { ReaViewModel(container) }
    val ui by model.ui.collectAsState()

    ScreenScaffold(title = "REA - research then answer", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "REA searches the web, reads the top pages, and only then asks your model to answer with sources.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = ui.question,
                onValueChange = model::onQuestion,
                label = { Text("Question") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            if (ui.busy) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator()
                    ui.trace.forEach { line ->
                        Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            PrimaryButton(text = if (ui.busy) "Researching…" else "Research and answer", enabled = !ui.busy) {
                model.start()
            }
            ErrorText(ui.error)

            if (ui.trace.isNotEmpty() && !ui.busy) {
                SectionCard(title = "What it read") {
                    ui.trace.forEach { line ->
                        Text(line, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (ui.answer.isBlank() && !ui.busy) {
                EmptyState("No answer yet")
            } else if (ui.answer.isNotBlank()) {
                SectionCard(title = "Answer") { OutputBox(ui.answer) }
                PrimaryButton(text = "Save to artifacts") { model.save() }
                if (ui.saved.isNotBlank()) {
                    Text(ui.saved, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
