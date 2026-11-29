package com.arin.godmode.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arin.godmode.AppContainer
import com.arin.godmode.model.AppSettings
import com.arin.godmode.model.GodmodeSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    data class Ui(
        val app: AppSettings = AppSettings(),
        val godmode: GodmodeSettings = GodmodeSettings(),
        val models: List<String> = emptyList(),
        val fetching: Boolean = false,
        val message: String? = null
    )

    private val _ui = MutableStateFlow(Ui())
    val ui = _ui.asStateFlow()

    init {
        viewModelScope.launch { container.settings.app.collect { value -> _ui.value = _ui.value.copy(app = value) } }
        viewModelScope.launch { container.settings.godmode.collect { value -> _ui.value = _ui.value.copy(godmode = value) } }
    }

    fun saveApp(block: (AppSettings) -> AppSettings) {
        viewModelScope.launch { container.settings.updateApp(block) }
    }

    fun saveGodmode(block: (GodmodeSettings) -> GodmodeSettings) {
        viewModelScope.launch { container.settings.updateGodmode(block) }
    }

    fun fetchModels() {
        viewModelScope.launch {
            val app = container.settings.currentApp()
            _ui.value = _ui.value.copy(fetching = true, message = null)
            val result = container.api.listModels(app.mainBaseUrl, app.mainApiKey, app.mainFormat)
            _ui.value = _ui.value.copy(
                fetching = false,
                models = result.getOrElse { emptyList() },
                message = result.exceptionOrNull()?.let { "Could not list models: ${it.message}" }
                    ?: "Found ${result.getOrDefault(emptyList()).size} models"
            )
        }
    }
}
