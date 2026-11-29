package com.arin.godmode.ui.chats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arin.godmode.AppContainer
import com.arin.godmode.model.Conversation
import com.arin.godmode.ui.components.EmptyState
import com.arin.godmode.ui.components.ScreenScaffold
import com.arin.godmode.ui.components.buildViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ChatListViewModel(private val container: AppContainer) : ViewModel() {
    private val _items = MutableStateFlow<List<Conversation>>(emptyList())
    val items = _items.asStateFlow()

    init {
        viewModelScope.launch {
            container.chats.load()
            container.chats.conversations.collect { list -> _items.value = list }
        }
    }

    fun create(): String {
        var id = ""
        viewModelScope.launch { id = container.chats.create().id }
        return id
    }

    fun delete(id: String) {
        viewModelScope.launch { container.chats.delete(id) }
    }

    fun rename(id: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { container.chats.rename(id, title) }
    }
}

@Composable
fun ChatListScreen(container: AppContainer, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val vm = buildViewModel { ChatListViewModel(container) }
    val items by vm.items.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var renaming by remember { mutableStateOf<Conversation?>(null) }
    var renameText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { container.chats.load() }

    ScreenScaffold(title = "Chats", onBack = onBack) { padding ->
        Scaffold(
            modifier = Modifier.fillMaxSize().padding(padding),
            floatingActionButton = {
                ExtendedFloatingActionButton(
                    onClick = { scope.launch { onOpen(container.chats.create().id) } },
                    icon = { Icon(Icons.Filled.Add, contentDescription = "New") },
                    text = { Text("New chat") }
                )
            }
        ) { inner ->
            if (items.isEmpty()) {
                EmptyState("No chats yet. Tap New chat to begin.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(inner),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.id }) { conversation ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onOpen(conversation.id) }
                        ) {
                            Row(Modifier.padding(14.dp).fillMaxWidth()) {
                                Column(Modifier.weight(1f)) {
                                    Text(conversation.title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        "${conversation.messages.size} messages",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    renaming = conversation
                                    renameText = conversation.title
                                }) { Text("Rename") }
                                IconButton(onClick = { vm.delete(conversation.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val target = renaming
    if (target != null) {
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename chat") },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }) },
            confirmButton = {
                TextButton(onClick = {
                    vm.rename(target.id, renameText)
                    renaming = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } }
        )
    }
}
