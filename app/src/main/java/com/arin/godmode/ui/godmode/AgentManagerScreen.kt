package com.arin.godmode.ui.godmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.item
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Fighter
import com.arin.godmode.model.AgentRoles
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.SectionCard
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AgentsViewModel(private val container: AppContainer) : ViewModel() {
    private val _roles = MutableStateFlow(AgentRoles())
    val roles = _roles.asStateFlow()
    private val _fighters = MutableStateFlow<List<Fighter>>(emptyList())
    val fighters = _fighters.asStateFlow()

    init {
        viewModelScope.launch { container.settings.roles.collect { _roles.value = it } }
        viewModelScope.launch {
            container.fighters.load()
            container.fighters.fighters.collect { list -> _fighters.value = list }
        }
    }

    fun pin(role: String, model: String) {
        viewModelScope.launch { container.agents.pin(role, model) }
    }
}

@Composable
fun AgentManagerScreen(container: AppContainer, onBack: () -> Unit) {
    val vm = buildViewModel { AgentsViewModel(container) }
    val roles by vm.roles.collectAsStateWithLifecycle()
    val fighters by vm.fighters.collectAsStateWithLifecycle()
    val names = fighters.map { it.name } + fighters.map { it.model }.filter { it.isNotBlank() }
    val unique = names.distinct()

    ScreenScaffold(title = "Agent manager", onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Pin a model to each job. Nothing is chosen silently.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item {
                RoleRow("fighters", roles.fighter, unique) { vm.pin("fighter", it) }
            }
            item {
                RoleRow("judge", roles.judge, unique) { vm.pin("judge", it) }
            }
            item {
                RoleRow("orchestrator", roles.orchestrator, unique) { vm.pin("orchestrator", it) }
            }
            item {
                RoleRow("repair", roles.repair, unique) { vm.pin("repair", it) }
            }
            item {
                RoleRow("classifier", roles.classifier, unique) { vm.pin("classifier", it) }
            }
        }
    }
}

@Composable
private fun RoleRow(role: String, current: String, options: List<String>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SectionCard(role.replaceFirstChar { it.uppercase() }) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                current.ifBlank { "not pinned" },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = { open = true }) { Text("Choose") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(text = { Text("not pinned") }, onClick = {
                    onPick("")
                    open = false
                })
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = {
                        onPick(option)
                        open = false
                    })
                }
            }
        }
    }
}
