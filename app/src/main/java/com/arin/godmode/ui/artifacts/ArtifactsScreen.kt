package com.arin.godmode.ui.artifacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArtifactsViewModel(private val container: AppContainer) : ViewModel() {

    val artifacts = container.artifacts.artifacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _language = MutableStateFlow("kotlin")
    val language = _language.asStateFlow()

    private val _code = MutableStateFlow("")
    val code = _code.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        viewModelScope.launch { container.artifacts.load() }
    }

    fun setTitle(value: String) {
        _title.value = value
    }

    fun setLanguage(value: String) {
        _language.value = value
    }

    fun setCode(value: String) {
        _code.value = value
    }

    fun save() {
        val body = _code.value.trim()
        if (body.isBlank()) {
            _error.value = "The code is empty"
            return
        }
        _error.value = null
        viewModelScope.launch {
            container.artifacts.add(
                title = _title.value.trim().ifBlank { "Artifact" },
                language = _language.value.trim().ifBlank { "text" },
                code = body
            )
            _title.value = ""
            _code.value = ""
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { container.artifacts.delete(id) }
    }
}

@Composable
fun ArtifactsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = buildViewModel { ArtifactsViewModel(container) }
    val artifacts by vm.artifacts.collectAsStateWithLifecycle()
    val title by vm.title.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val code by vm.code.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    ScreenScaffold(title = "Artifacts", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "Save code") {
                OutlinedTextField(
                    value = title,
                    onValueChange = vm::setTitle,
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = language,
                    onValueChange = vm::setLanguage,
                    label = { Text("Language") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = vm::setCode,
                    label = { Text("Code") },
                    minLines = 5,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
                PrimaryButton(text = "Save artifact") { vm.save() }
                ErrorText(error)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (artifacts.isEmpty()) {
            item { EmptyState("No artifacts yet") }
        }
        items(artifacts, key = { it.id }) { artifact ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            artifact.title,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { vm.delete(artifact.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete artifact")
                        }
                    }
                    Text(artifact.language, style = MaterialTheme.typography.labelSmall)
                    SelectionContainer {
                        Text(
                            artifact.code.take(1500),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
