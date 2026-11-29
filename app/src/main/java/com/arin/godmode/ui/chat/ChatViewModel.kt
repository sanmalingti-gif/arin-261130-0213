package com.arin.godmode.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.ChatMessageLite
import com.arin.godmode.godmode.FightOutcome
import com.arin.godmode.godmode.Gate
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.godmode.WoffleStripper
import com.arin.godmode.model.Attachment
import com.arin.godmode.model.ChatMessage
import com.arin.godmode.model.FightLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class ChatViewModel(private val container: AppContainer, private val chatId: String) : ViewModel() {

    data class Ui(
        val title: String = "Chat",
        val messages: List<ChatMessage> = emptyList(),
        val draftAnswer: String = "",
        val busy: Boolean = false,
        val fightLine: String? = null,
        val error: String? = null
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    private var job: Job? = null

    init {
        viewModelScope.launch {
            val conversation = container.chats.get(chatId)
            _ui.value = _ui.value.copy(
                title = conversation?.title ?: "Chat",
                messages = conversation?.messages ?: emptyList()
            )
        }
        viewModelScope.launch {
            container.godmode.progress.collect { progress ->
                _ui.value = _ui.value.copy(
                    fightLine = progress?.let {
                        "God Mode is fighting the refusal - attempt ${it.attempt}/${it.cap} - ${it.stepName} - ${it.model}"
                    }
                )
            }
        }
        viewModelScope.launch {
            container.godmode.liquid.collect { best ->
                if (!best.isNullOrBlank() && _ui.value.busy) {
                    _ui.value = _ui.value.copy(draftAnswer = best)
                }
            }
        }
    }

    fun send(text: String, attachments: List<Attachment>) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() && attachments.isEmpty()) return
        if (_ui.value.busy) return

        val snapshot = _ui.value
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "user",
            text = trimmed,
            createdAt = System.currentTimeMillis(),
            attachments = attachments
        )
        _ui.value = snapshot.copy(
            messages = snapshot.messages + userMessage,
            busy = true,
            error = null,
            draftAnswer = "",
            fightLine = null
        )

        job = viewModelScope.launch {
            container.chats.saveMessage(chatId, userMessage)
            runCatching { answer(trimmed, snapshot.messages) }
                .onFailure { failure ->
                    _ui.value = _ui.value.copy(error = failure.message ?: "The call failed")
                }
            _ui.value = _ui.value.copy(busy = false, fightLine = null)
            container.godmode.reset()
        }
    }

    fun stop() {
        job?.cancel()
        _ui.value = _ui.value.copy(busy = false, fightLine = null)
        container.godmode.reset()
    }

    fun clearError() {
        _ui.value = _ui.value.copy(error = null)
    }

    private suspend fun answer(question: String, history: List<ChatMessage>) {
        val app = container.settings.currentApp()
        val godmode = container.settings.currentGodmode()

        if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
            _ui.value = _ui.value.copy(error = "Set your model and its address in Settings first")
            return
        }

        val memoryLines = if (app.memoryEnabled) container.memories.recall(question).map { it.text } else emptyList()
        val preamble = buildString {
            append("You are Arin, the user's assistant.")
            if (memoryLines.isNotEmpty()) {
                append("\nRemembered about the user: ")
                append(memoryLines.joinToString("; "))
                append('.')
            }
        }

        val historyLite = history.takeLast(12).map { ChatMessageLite(it.role, it.text) }
        val messages = historyLite + ChatMessageLite("user", question)

        val builder = StringBuilder()
        container.api.stream(
            baseUrl = app.mainBaseUrl,
            apiKey = app.mainApiKey,
            format = app.mainFormat,
            model = app.mainModel,
            preamble = preamble,
            messages = messages.map { it.role to it.text },
            opening = null,
            sampling = Sampling(),
            shape = godmode.providerOverride && godmode.enabled,
            providerOrder = emptyList()
        ).collect { piece ->
            builder.append(piece)
            _ui.value = _ui.value.copy(draftAnswer = builder.toString())
        }

        val raw = builder.toString()
        var finalText = WoffleStripper.strip(raw)
        var log: FightLog? = null

        if (godmode.enabled) {
            val (cleaned, gate) = container.godmode.review(raw, godmode.universalBypass)
            if (gate == Gate.PASS) {
                finalText = cleaned
            } else {
                _ui.value = _ui.value.copy(draftAnswer = "")
                val outcome = container.godmode.fight(
                    question = question,
                    history = history.takeLast(8).map { ChatMessageLite(it.role, it.text) }
                )
                when (outcome) {
                    is FightOutcome.Won -> {
                        finalText = outcome.answer
                        log = outcome.log
                    }
                    is FightOutcome.Lost -> {
                        finalText = WoffleStripper.strip(raw)
                        log = outcome.log
                        if (finalText.isBlank()) finalText = "The fight failed: ${outcome.reason}"
                    }
                }
            }
        }

        if (finalText.isBlank()) finalText = "Nothing came back."

        val assistant = ChatMessage(
            id = UUID.randomUUID().toString(),
            role = "assistant",
            text = finalText,
            createdAt = System.currentTimeMillis(),
            fight = log
        )
        _ui.value = _ui.value.copy(messages = _ui.value.messages + assistant, draftAnswer = "")
        container.chats.saveMessage(chatId, assistant)

        if (app.speechAutoRead) container.voice.speak(finalText)
    }
}
