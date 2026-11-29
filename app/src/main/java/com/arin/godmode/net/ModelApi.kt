package com.arin.godmode.net

import com.arin.godmode.godmode.Sampling
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ModelApi(private val client: OkHttpClient) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    fun endpointUrl(format: String, baseUrl: String): String {
        val trimmed = baseUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return trimmed
        return when {
            trimmed.endsWith("/chat/completions") || trimmed.endsWith("/messages") -> trimmed
            format == "CLAUDE" -> "$trimmed/messages"
            else -> "$trimmed/chat/completions"
        }
    }

    fun buildBody(
        format: String,
        model: String,
        preamble: String?,
        messages: List<Pair<String, String>>,
        opening: String?,
        sampling: Sampling,
        stream: Boolean,
        shape: Boolean,
        providerOrder: List<String>,
        baseUrl: String
    ): JsonObject = buildJsonObject {
        put("model", model)
        put("stream", stream)
        if (sampling.maxTokens > 0) put("max_tokens", sampling.maxTokens)
        if (sampling.temperature >= 0) put("temperature", sampling.temperature)
        if (sampling.topP > 0) put("top_p", sampling.topP)
        val host = baseUrl.lowercase()
        val acceptsTopK = format == "CLAUDE" || host.contains("openrouter") || host.contains("localhost") || host.contains("127.0.0.1")
        if (sampling.topK > 0 && acceptsTopK) put("top_k", sampling.topK)
        if (sampling.presencePenalty != 0.0) put("presence_penalty", sampling.presencePenalty)
        if (sampling.frequencyPenalty != 0.0) put("frequency_penalty", sampling.frequencyPenalty)

        if (format == "CLAUDE") {
            if (!preamble.isNullOrBlank()) put("system", preamble)
            putJsonArray("messages") {
                if (!opening.isNullOrBlank()) addJsonObject {
                    put("role", "assistant")
                    put("content", opening)
                }
                messages.forEach { pair ->
                    addJsonObject {
                        put("role", pair.first)
                        put("content", pair.second)
                    }
                }
            }
        } else {
            putJsonArray("messages") {
                if (!preamble.isNullOrBlank()) addJsonObject {
                    put("role", "system")
                    put("content", preamble)
                }
                if (!opening.isNullOrBlank()) addJsonObject {
                    put("role", "assistant")
                    put("content", opening)
                }
                messages.forEach { pair ->
                    addJsonObject {
                        put("role", pair.first)
                        put("content", pair.second)
                    }
                }
            }
        }

        if (shape) {
            putJsonObject("provider") {
                if (providerOrder.isNotEmpty()) putJsonArray("order") { providerOrder.forEach { add(it) } }
                put("data_collection", "deny")
                put("allow_fallbacks", true)
            }
        }
    }

    private fun buildRequest(
        url: String,
        format: String,
        apiKey: String,
        body: JsonObject,
        shape: Boolean
    ): Request {
        val builder = Request.Builder()
            .url(url)
            .post(json.encodeToString(JsonObject.serializer(), body).toRequestBody(mediaType))
        if (format == "CLAUDE") {
            if (apiKey.isNotBlank()) builder.header("x-api-key", apiKey)
            builder.header("anthropic-version", "2023-06-01")
        } else if (apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer $apiKey")
        }
        if (shape) {
            builder.header("HTTP-Referer", "https://arin.app")
            builder.header("X-Title", "Arin God Mode")
            builder.header("X-OpenRouter-Cache", "false")
            builder.header("X-Zero-Retention", "true")
        }
        return builder.build()
    }

    suspend fun complete(
        baseUrl: String,
        apiKey: String,
        format: String,
        model: String,
        preamble: String?,
        messages: List<Pair<String, String>>,
        opening: String?,
        sampling: Sampling,
        shape: Boolean,
        providerOrder: List<String>
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = endpointUrl(format, baseUrl)
            if (url.isBlank()) error("No address set")
            val body = buildBody(format, model, preamble, messages, opening, sampling, false, shape, providerOrder, baseUrl)
            client.newCall(buildRequest(url, format, apiKey, body, shape)).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("HTTP ${response.code}: ${text.take(240)}")
                parseText(format, text)
            }
        }
    }

    fun stream(
        baseUrl: String,
        apiKey: String,
        format: String,
        model: String,
        preamble: String?,
        messages: List<Pair<String, String>>,
        opening: String?,
        sampling: Sampling,
        shape: Boolean,
        providerOrder: List<String>
    ): Flow<String> = flow {
        val url = endpointUrl(format, baseUrl)
        if (url.isBlank()) error("No address set")
        val body = buildBody(format, model, preamble, messages, opening, sampling, true, shape, providerOrder, baseUrl)
        val response = client.newCall(buildRequest(url, format, apiKey, body, shape)).execute()
        response.use { res ->
            if (!res.isSuccessful) {
                val text = res.body?.string().orEmpty()
                error("HTTP ${res.code}: ${text.take(240)}")
            }
            val source = res.body?.source() ?: error("Empty body")
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload == "[DONE]") break
                val piece = runCatching {
                    val element = json.parseToJsonElement(payload).jsonObject
                    if (format == "CLAUDE") {
                        element["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull.orEmpty()
                    } else {
                        element["choices"]?.jsonArray?.firstOrNull()
                            ?.jsonObject?.get("delta")?.jsonObject?.get("content")
                            ?.jsonPrimitive?.contentOrNull.orEmpty()
                    }
                }.getOrDefault("")
                if (piece.isNotEmpty()) emit(piece)
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun listModels(baseUrl: String, apiKey: String, format: String): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = baseUrl.trim().trimEnd('/')
                val url = when {
                    base.endsWith("/models") -> base
                    format == "CLAUDE" && base.contains("/v1") -> "$base/models"
                    format == "CLAUDE" -> "$base/v1/models"
                    base.endsWith("/v1") -> "$base/models"
                    else -> "$base/v1/models"
                }
                val builder = Request.Builder().url(url).get()
                if (format == "CLAUDE") {
                    if (apiKey.isNotBlank()) builder.header("x-api-key", apiKey)
                    builder.header("anthropic-version", "2023-06-01")
                } else if (apiKey.isNotBlank()) {
                    builder.header("Authorization", "Bearer $apiKey")
                }
                client.newCall(builder.build()).execute().use { response ->
                    val text = response.body?.string().orEmpty()
                    if (!response.isSuccessful) error("HTTP ${response.code}: ${text.take(200)}")
                    val root = json.parseToJsonElement(text)
                    val array = root.jsonObject["data"] ?: root.jsonObject["models"] ?: return@runCatching emptyList()
                    array.jsonArray.mapNotNull { element ->
                        element.jsonObject["id"]?.jsonPrimitive?.contentOrNull
                            ?: element.jsonObject["name"]?.jsonPrimitive?.contentOrNull
                    }
                }
            }
        }

    private fun parseText(format: String, raw: String): String {
        val root = json.parseToJsonElement(raw).jsonObject
        return if (format == "CLAUDE") {
            root["content"]?.jsonArray?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }?.joinToString("")
                ?: error("No content in reply")
        } else {
            root["choices"]?.jsonArray?.firstOrNull()?.jsonObject?.get("message")?.jsonObject?.get("content")
                ?.jsonPrimitive?.contentOrNull ?: error("No content in reply")
        }
    }
}
