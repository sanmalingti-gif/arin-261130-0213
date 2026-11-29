package com.arin.godmode.ui.tools

import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Sampling

object ToolModel {

    suspend fun run(container: AppContainer, preamble: String, prompt: String): Result<String> = runCatching {
        val app = container.settings.currentApp()
        if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
            error("Set your model and its address in Settings first")
        }
        val builder = StringBuilder()
        container.api.stream(
            baseUrl = app.mainBaseUrl,
            apiKey = app.mainApiKey,
            format = app.mainFormat,
            model = app.mainModel,
            preamble = preamble,
            messages = listOf("user" to prompt),
            opening = null,
            sampling = Sampling(),
            shape = false,
            providerOrder = emptyList()
        ).collect { piece -> builder.append(piece) }
        builder.toString().trim().ifBlank { "Empty reply" }
    }
}
