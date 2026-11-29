package com.arin.godmode.godmode

data class FreeProvider(
    val label: String,
    val baseUrl: String,
    val model: String,
    val format: String = "OPENAI"
)

/**
 * Keyless endpoints. Each carries its own address and request format, so a fighter created from
 * one keeps working on its own.
 */
object FreeProviders {
    val all: List<FreeProvider> = listOf(
        FreeProvider("Pollinations OpenAI", "https://text.pollinations.ai/openai/chat/completions", "openai"),
        FreeProvider("Pollinations Mistral", "https://text.pollinations.ai/openai/chat/completions", "mistral"),
        FreeProvider("Pollinations Llama", "https://text.pollinations.ai/openai/chat/completions", "llama"),
        FreeProvider("Hack Club AI", "https://ai.hackclub.com/chat/completions", "qwen/qwen3-32b"),
        FreeProvider("Local llama.cpp", "http://127.0.0.1:8090/v1/chat/completions", "local")
    )
}
