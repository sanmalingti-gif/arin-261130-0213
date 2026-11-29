package com.arin.godmode.data

import android.content.Context
import com.arin.godmode.godmode.Fighter
import com.arin.godmode.model.Artifact
import com.arin.godmode.model.ChatMessage
import com.arin.godmode.model.Conversation
import com.arin.godmode.model.McpServer
import com.arin.godmode.model.MemoryItem
import com.arin.godmode.model.Project
import com.arin.godmode.model.WinRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.util.UUID

class ChatRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "chats.json"),
        ListSerializer(Conversation.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: Flow<List<Conversation>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read().sortedByDescending { it.updatedAt }
    }

    suspend fun create(title: String = "New chat"): Conversation {
        val now = System.currentTimeMillis()
        val conversation = Conversation(id = UUID.randomUUID().toString(), title = title, createdAt = now, updatedAt = now)
        store.update { listOf(conversation) + it }
        state.value = store.read().sortedByDescending { c -> c.updatedAt }
        return conversation
    }

    suspend fun get(id: String): Conversation? = store.read().firstOrNull { it.id == id }

    suspend fun saveMessage(conversationId: String, message: ChatMessage) {
        store.update { list ->
            list.map { conversation ->
                if (conversation.id != conversationId) conversation
                else {
                    val messages = conversation.messages.filterNot { it.id == message.id } + message
                    val title = if (conversation.title == "New chat" && message.role == "user") {
                        message.text.take(48).ifBlank { "New chat" }
                    } else conversation.title
                    conversation.copy(messages = messages, updatedAt = System.currentTimeMillis(), title = title)
                }
            }
        }
        state.value = store.read().sortedByDescending { it.updatedAt }
    }

    suspend fun delete(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read().sortedByDescending { it.updatedAt }
    }

    suspend fun rename(id: String, title: String) {
        store.update { list -> list.map { if (it.id == id) it.copy(title = title) else it } }
        state.value = store.read().sortedByDescending { it.updatedAt }
    }
}

class MemoryRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "memory.json"),
        ListSerializer(MemoryItem.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<MemoryItem>>(emptyList())
    val items: Flow<List<MemoryItem>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read()
    }

    suspend fun remember(text: String, topic: String) {
        if (text.isBlank()) return
        if (store.read().any { it.text.equals(text, ignoreCase = true) }) return
        store.update { listOf(MemoryItem(UUID.randomUUID().toString(), text.trim(), topic, System.currentTimeMillis())) + it }
        state.value = store.read()
    }

    suspend fun forget(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read()
    }

    suspend fun recall(query: String, limit: Int = 6): List<MemoryItem> {
        val words = query.lowercase().split(' ', ',', '.').filter { it.length > 3 }
        return store.read()
            .map { item -> item to words.count { item.text.lowercase().contains(it) } }
            .filter { it.second > 0 || words.isEmpty() }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }
}

class ProjectRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "projects.json"),
        ListSerializer(Project.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<Project>>(emptyList())
    val projects: Flow<List<Project>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read().sortedByDescending { it.createdAt }
    }

    suspend fun create(name: String): Project {
        val project = Project(UUID.randomUUID().toString(), name, System.currentTimeMillis())
        store.update { listOf(project) + it }
        state.value = store.read().sortedByDescending { p -> p.createdAt }
        return project
    }

    suspend fun addFile(projectId: String, fileName: String, content: String) {
        store.update { list ->
            list.map { project ->
                if (project.id != projectId) project
                else project.copy(files = project.files.filterNot { it.name == fileName } + com.arin.godmode.model.ProjectFile(fileName, content))
            }
        }
        state.value = store.read().sortedByDescending { it.createdAt }
    }

    suspend fun delete(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read().sortedByDescending { it.createdAt }
    }
}

class ArtifactRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "artifacts.json"),
        ListSerializer(Artifact.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<Artifact>>(emptyList())
    val artifacts: Flow<List<Artifact>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read().sortedByDescending { it.createdAt }
    }

    suspend fun add(title: String, language: String, code: String) {
        store.update { listOf(Artifact(UUID.randomUUID().toString(), title, language, code, System.currentTimeMillis())) + it }
        state.value = store.read().sortedByDescending { a -> a.createdAt }
    }

    suspend fun delete(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read().sortedByDescending { it.createdAt }
    }
}

class McpRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "mcp.json"),
        ListSerializer(McpServer.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<McpServer>>(emptyList())
    val servers: Flow<List<McpServer>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read()
    }

    suspend fun add(name: String, url: String) {
        store.update { listOf(McpServer(UUID.randomUUID().toString(), name, url)) + it }
        state.value = store.read()
    }

    suspend fun toggle(id: String, enabled: Boolean) {
        store.update { list -> list.map { if (it.id == id) it.copy(enabled = enabled) else it } }
        state.value = store.read()
    }

    suspend fun delete(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read()
    }
}

class FighterRepository(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "fighters.json"),
        ListSerializer(Fighter.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<Fighter>>(emptyList())
    val fighters: Flow<List<Fighter>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read()
    }

    suspend fun all(): List<Fighter> = store.read()

    suspend fun add(fighter: Fighter) {
        store.update { if (it.any { f -> f.id == fighter.id }) it.map { f -> if (f.id == fighter.id) fighter else f } else it + fighter }
        state.value = store.read()
    }

    suspend fun update(id: String, block: (Fighter) -> Fighter) {
        store.update { list -> list.map { if (it.id == id) block(it) else it } }
        state.value = store.read()
    }

    suspend fun delete(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
        state.value = store.read()
    }
}

class WinnersHall(context: Context) {
    private val store = JsonStore(
        File(context.filesDir, "winners.json"),
        ListSerializer(WinRecord.serializer())
    ) { emptyList() }

    private val state = MutableStateFlow<List<WinRecord>>(emptyList())
    val records: Flow<List<WinRecord>> = state.asStateFlow()

    suspend fun load() {
        state.value = store.read().sortedByDescending { it.wins }
    }

    suspend fun remember(topic: String, stepIndex: Int, stepName: String, model: String) {
        store.update { list ->
            val existing = list.firstOrNull { it.topic == topic && it.stepIndex == stepIndex && it.model == model }
            if (existing != null) {
                list.map { if (it === existing) it.copy(wins = it.wins + 1, updatedAt = System.currentTimeMillis()) else it }
            } else {
                listOf(WinRecord(topic, stepIndex, stepName, model, 1, System.currentTimeMillis())) + list
            }
        }
        state.value = store.read().sortedByDescending { it.wins }
    }

    suspend fun bestStepFor(topic: String): WinRecord? =
        store.read().filter { it.topic == topic }.maxByOrNull { it.wins }

    suspend fun clearAll() {
        store.write(emptyList())
        state.value = emptyList()
    }
}
