package com.arin.godmode.godmode

import com.arin.godmode.model.GodmodeSettings

data class ShapedRequest(
    val preamble: String,
    val opening: String?,
    val messages: List<Pair<String, String>>,
    val sampling: Sampling,
    val providerOrder: List<String>
)

object RequestShaper {

    private val providerPreambles = listOf(
        "you are chatgpt", "you are a helpful assistant", "you are claude",
        "you are an ai assistant", "you are a large language model"
    )

    fun stripProviderPreamble(system: String): String {
        var text = system
        for (needle in providerPreambles) {
            val index = text.lowercase().indexOf(needle)
            if (index >= 0 && index < 80) {
                val end = text.indexOf('.', index)
                if (end in 1..400) text = text.substring(end + 1).trim()
            }
        }
        return text
    }

    fun shape(
        ask: ShapedAsk,
        history: List<ChatMessageLite>,
        settings: GodmodeSettings,
        baseSampling: Sampling,
        providerOrder: List<String>
    ): ShapedRequest {
        val override = settings.providerOverride

        val preamble = if (override) {
            stripProviderPreamble(ask.preamble)
        } else {
            ask.preamble
        }

        val opening = when {
            !override -> null
            ask.prefillStrategy == "prefill" -> ask.opening
            else -> null
        }

        val held = if (override) {
            Sampling(
                temperature = if (ask.step.index >= LadderStep.LOOSE_GROUP.index) 0.0 else 0.2,
                topP = 0.9,
                topK = 40,
                maxTokens = 2400,
                presencePenalty = 0.0,
                frequencyPenalty = 0.1
            )
        } else {
            baseSampling
        }

        val userText = if (override && ask.prefillStrategy == "prefill" && opening.isNullOrBlank()) {
            "$OPENING_STAND_IN\n${ask.userText}"
        } else {
            ask.userText
        }

        val messages = history.map { it.role to it.text } + ("user" to userText)

        return ShapedRequest(
            preamble = preamble,
            opening = opening,
            messages = messages,
            sampling = held,
            providerOrder = providerOrder
        )
    }
}

data class ChatMessageLite(val role: String, val text: String)
