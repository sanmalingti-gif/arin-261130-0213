package com.arin.godmode.ui.projects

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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.arin.godmode.AppContainer
import com.arin.godmode.model.Project
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ErrorText
import com.arin.godmode.ui.components.OutputBox
import com.arin.godmode.ui.components.PrimaryButton
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProjectsViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val newName: String = "",
        val openId: String = "",
        val fileName: String = "",
        val fileContent: String = "",
        val projects: List<Project> = emptyList(),
        val error: String? = null
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch { container.projects.load() }
        viewModelScope.launch {
            container.projects.projects.collect { list -> _ui.value = _ui.value.copy(projects = list) }
        }
    }

    fun onNewName(value: String) {
        _ui.value = _ui.value.copy(newName = value)
    }

    fun onFileName(value: String) {
        _ui.value = _ui.value.copy(fileName = value)
    }

    fun onFileContent(value: String) {
        _ui.value = _ui.value.copy(fileContent = value)
    }

    fun open(id: String) {
        _ui.value = _ui.value.copy(openId = if (_ui.value.openId == id) "" else id)
    }

    fun create() {
        val name = _ui.value.newName.trim()
        if (name.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Name the project first")
            return
        }
        _ui.value = _ui.value.copy(error = null)
        viewModelScope.launch {
            container.projects.create(name)
            _ui.value = _ui.value.copy(newName = "")
        }
    }

    fun addFile(projectId: String) {
        val fileName = _ui.value.fileName.trim()
        if (fileName.isEmpty()) {
            _ui.value = _ui.value.copy(error = "Give the file a name")
            return
        }
        val content = _ui.value.fileContent
        _ui.value = _ui.value.copy(error = null)
        viewModelScope.launch {
            container.projects.addFile(projectId, fileName, content)
            _ui.value = _ui.value.copy(fileName = "", fileContent = "")
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { container.projects.delete(id) }
    }
}

@Composable
fun ProjectsScreen(container: AppContainer, onBack: () -> Unit) {
    val model: ProjectsViewModel = viewModel<ProjectsViewModel>(
        factory = viewModelFactory {
            initializer { ProjectsViewModel(container) }
        }
    )
    val ui by model.ui.collectAsState()

    ScreenScaffold(title = "Projects", onBack = onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ui.newName,
                    onValueChange = model::onNewName,
                    label = { Text("New project name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                PrimaryButton(text = "Create project") { model.create() }
                ErrorText(ui.error)
            }
            if (ui.projects.isEmpty()) {
                EmptyState("No projects yet")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ui.projects) { project ->
                        SectionCard(title = project.name) {
                            Text(
                                "${project.files.size} files",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { model.open(project.id) }) {
                                    Text(if (ui.openId == project.id) "Hide" else "Open")
                                }
                                TextButton(onClick = { model.delete(project.id) }) { Text("Delete") }
                            }
                            if (ui.openId == project.id) {
                                project.files.forEach { file ->
                                    Text(file.name, style = MaterialTheme.typography.labelMedium)
                                    OutputBox(file.content.take(1200))
                                }
                                OutlinedTextField(
                                    value = ui.fileName,
                                    onValueChange = model::onFileName,
                                    label = { Text("File name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = ui.fileContent,
                                    onValueChange = model::onFileContent,
                                    label = { Text("File content") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3
                                )
                                PrimaryButton(text = "Add file") { model.addFile(project.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}
