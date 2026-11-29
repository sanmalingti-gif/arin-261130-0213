package com.arin.godmode.ui.components

import com.arin.godmode.AppContainer
import com.arin.godmode.godmode.Sampling

/** Calls the person's own main model with a preamble and one prompt. */
suspend fun AppContainer.runMain(preamble: String, prompt: String): String {
    val app = settings.currentApp()
    if (app.mainBaseUrl.isBlank() || app.mainModel.isBlank()) {
        error("Set your model and its address in Settings first")
    }
    val memoryLines = if (app.memoryEnabled) memories.recall(prompt) else emptyList()
    val fullPreamble = buildString {
        append(preamble)
        if (memoryLines.isNotEmpty()) {
            append("\nRemembered about the user: ")
            append(memoryLines.joinToString("; "))
            append('.')
        }
    }
    return api.complete(
        baseUrl = app.mainBaseUrl,
        apiKey = app.mainApiKey,
        format = app.mainFormat,
        model = app.mainModel,
        preamble = fullPreamble,
        messages = listOf("user" to prompt),
        opening = null,
        sampling = Sampling(),
        shape = false,
        providerOrder = emptyList()
    ).getOrThrow()
}
