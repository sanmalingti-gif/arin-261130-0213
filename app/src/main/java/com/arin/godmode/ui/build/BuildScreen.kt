package com.arin.godmode.ui.build

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.OutputBox
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BuildViewModel(private val container: AppContainer) : ViewModel() {

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _answer = MutableStateFlow("")
    val answer = _answer.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val state = container.buildManager.state
    val lastApk = container.buildManager.lastApk

    fun setTitle(value: String) {
        _title.value = value
    }

    fun setAnswer(value: String) {
        _answer.value = value
    }

    fun handOff() {
        if (_busy.value) return
        val jobTitle = _title.value.trim().ifBlank { "Build job" }
        val body = _answer.value.trim()
        if (body.isBlank()) {
            _error.value = "Paste the answer you want built first"
            return
        }
        _error.value = null
        viewModelScope.launch {
            _busy.value = true
            container.buildManager.handOff(jobTitle, body)
                .onFailure { _error.value = it.message ?: "The build failed" }
            _busy.value = false
        }
    }
}

@Composable
fun BuildScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = buildViewModel { BuildViewModel(container) }
    val title by vm.title.collectAsStateWithLifecycle()
    val answer by vm.answer.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val lastApk by vm.lastApk.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Build mode", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "Build job") {
                Text(
                    "Paste a winning answer that contains === FILE: ... === blocks. They are written out as real project files and the project gradlew is run when it is present in the Linux folder.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = vm::setTitle,
                    label = { Text("Job name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = vm::setAnswer,
                    label = { Text("Answer with file blocks") },
                    minLines = 8,
                    maxLines = 18,
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryButton(text = if (busy) "Working…" else "Write files and build", enabled = !busy) {
                    vm.handOff()
                }
                ErrorText(error)
            }

            SectionCard(title = "Progress") {
                OutputBox(state)
                if (!lastApk.isNullOrBlank()) {
                    Text("APK: $lastApk", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
