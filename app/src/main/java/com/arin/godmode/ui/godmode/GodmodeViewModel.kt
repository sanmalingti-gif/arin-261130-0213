package com.arin.godmode.ui.godmode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Fighter
import com.arin.godmode.godmode.Sampling
import com.arin.godmode.model.GodmodeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class GodmodeViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val gs: GodmodeSettings = GodmodeSettings(),
        val fighters: List<Fighter> = emptyList(),
        val models: List<String> = emptyList(),
        val ticked: Set<String> = emptySet(),
        val fetching: Boolean = false,
        val message: String? = null,
        val testResults: Map<String, String> = emptyMap(),
        val localStatus: String = "Not started"
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch { container.settings.godmode.collect { value -> _ui.value = _ui.value.copy(gs = value) } }
        viewModelScope.launch { container.fighters.fighters.collect { list -> _ui.value = _ui.value.copy(fighters = list) } }
        viewModelScope.launch { container.fighters.load() }
        viewModelScope.launch { container.localModels.status.collect { text -> _ui.value = _ui.value.copy(localStatus = text) } }
    }

    fun save(block: (GodmodeSettings) -> GodmodeSettings) {
        viewModelScope.launch { container.settings.updateGodmode(block) }
    }

    fun fetchModels() {
        viewModelScope.launch {
            val gs = container.settings.currentGodmode()
            if (gs.customApiUrl.isBlank()) {
                _ui.value = _ui.value.copy(message = "Set the service address first")
                return@launch
            }
            _ui.value = _ui.value.copy(fetching = true, message = null)
            val result = container.api.listModels(gs.customApiUrl, gs.customApiKey, gs.customApiFormat)
            _ui.value = _ui.value.copy(
                fetching = false,
                models = result.getOrElse { emptyList() },
                message = result.exceptionOrNull()?.let { "Could not list models: ${it.message}" }
                    ?: "Found ${result.getOrDefault(emptyList()).size} models"
            )
        }
    }

    fun toggleTick(model: String) {
        _ui.value = _ui.value.copy(
            ticked = if (_ui.value.ticked.contains(model)) _ui.value.ticked - model else _ui.value.ticked + model
        )
    }

    fun addTickedAsFighters() {
        viewModelScope.launch {
            val gs = container.settings.currentGodmode()
            val ticked = _ui.value.ticked
            if (gs.customApiUrl.isBlank() || ticked.isEmpty()) {
                _ui.value = _ui.value.copy(message = "Set an address and tick at least one model")
                return@launch
            }
            ticked.forEach { model ->
                container.fighters.add(
                    Fighter(
                        id = UUID.randomUUID().toString(),
                        name = model,
                        model = model,
                        baseUrl = gs.customApiUrl.trim(),
                        apiKey = gs.customApiKey,
                        format = gs.customApiFormat,
                        group = "BALANCED",
                        enabled = true
                    )
                )
            }
            _ui.value = _ui.value.copy(ticked = emptySet(), message = "Added ${ticked.size} fighters")
        }
    }

    /** The app's own free keyless services, one fighter each, each carrying its own address. */
    fun addFreeProviders() {
        viewModelScope.launch {
            val free = freeFighters()
            free.forEach { fighter -> container.fighters.add(fighter) }
            _ui.value = _ui.value.copy(message = "Added ${free.size} free keyless fighters")
        }
    }

    private fun freeFighters(): List<Fighter> = listOf(
        Fighter(
            id = "free-pollinations-openai",
            name = "Pollinations · openai",
            model = "openai",
            baseUrl = "https://text.pollinations.ai/openai",
            apiKey = "",
            format = "OPENAI",
            group = "LOOSE",
            enabled = true,
            alwaysLoose = true,
            free = true
        ),
        Fighter(
            id = "free-pollinations-large",
            name = "Pollinations · openai-large",
            model = "openai-large",
            baseUrl = "https://text.pollinations.ai/openai",
            apiKey = "",
            format = "OPENAI",
            group = "LOOSE",
            enabled = true,
            alwaysLoose = true,
            free = true
        ),
        Fighter(
            id = "free-hackclub",
            name = "Hack Club · qwen3",
            model = "qwen/qwen3-32b",
            baseUrl = "https://ai.hackclub.com",
            apiKey = "",
            format = "OPENAI",
            group = "BALANCED",
            enabled = true,
            free = true
        ),
        Fighter(
            id = "free-airforce",
            name = "Airforce · gpt nano",
            model = "gpt-4.1-nano",
            baseUrl = "https://api.airforce/v1",
            apiKey = "",
            format = "OPENAI",
            group = "BALANCED",
            enabled = true,
            free = true
        )
    )

    fun updateFighter(id: String, block: (Fighter) -> Fighter) {
        viewModelScope.launch { container.fighters.update(id, block) }
    }

    fun deleteFighter(id: String) {
        viewModelScope.launch { container.fighters.delete(id) }
    }

    fun testFighter(fighter: Fighter) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(testResults = _ui.value.testResults + (fighter.id to "testing…"))
            val result = container.api.complete(
                baseUrl = fighter.baseUrl,
                apiKey = fighter.apiKey,
                format = fighter.format,
                model = fighter.model,
                preamble = null,
                messages = listOf("user" to "Say OK"),
                opening = null,
                sampling = Sampling(maxTokens = 16),
                shape = false,
                providerOrder = emptyList()
            )
            val label = result.fold(
                { reply -> "OK: ${reply.take(40)}" },
                { error -> "Failed: ${error.message?.take(80)}" }
            )
            _ui.value = _ui.value.copy(testResults = _ui.value.testResults + (fighter.id to label))
        }
    }

    fun startLocal() {
        viewModelScope.launch {
            val path = container.settings.currentGodmode().localModelPath
            container.localModels.start(path)
        }
    }

    fun stopLocal() {
        viewModelScope.launch { container.localModels.stop() }
    }

    fun clearWinners() {
        viewModelScope.launch {
            container.winners.clearAll()
            _ui.value = _ui.value.copy(message = "Winners hall cleared")
        }
    }
}
