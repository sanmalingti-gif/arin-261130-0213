package com.arin.godmode.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

class WebTools(private val client: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun search(query: String): Result<List<Pair<String, String>>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.duckduckgo.com/?q=${java.net.URLEncoder.encode(query, "UTF-8")}&format=json&no_html=1&skip_disambig=1"
            client.newCall(
                Request.Builder().url(url).header("User-Agent", "Arin/1.0").get().build()
            ).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val root = json.parseToJsonElement(text).jsonObject
                val results = mutableListOf<Pair<String, String>>()
                root["AbstractText"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let {
                    results.add(root["AbstractURL"]?.jsonPrimitive?.contentOrNull.orEmpty() to it)
                }
                root["RelatedTopics"]?.jsonArray?.forEach { element ->
                    val topic = element.jsonObject
                    val topicText = topic["Text"]?.jsonPrimitive?.contentOrNull
                    val topicUrl = topic["FirstURL"]?.jsonPrimitive?.contentOrNull
                    if (topicText != null && topicUrl != null) results.add(topicUrl to topicText)
                }
                results.take(8)
            }
        }
    }

    suspend fun fetch(url: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = if (url.startsWith("http")) url else "https://$url"
            client.newCall(
                Request.Builder().url(clean).header("User-Agent", "Mozilla/5.0 (Linux; Android) Arin/1.0").get().build()
            ).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("HTTP ${response.code}")
                stripHtml(body)
            }
        }
    }

    suspend fun fetchBytes(url: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            val clean = if (url.startsWith("http")) url else "https://$url"
            client.newCall(Request.Builder().url(clean).get().build()).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                response.body?.bytes() ?: error("Empty body")
            }
        }
    }

    fun stripHtml(html: String): String {
        var working = html
        working = working.replace(Regex("(?is)<script.*?</script>"), " ")
        working = working.replace(Regex("(?is)<style.*?</style>"), " ")
        working = working.replace(Regex("(?s)<[^>]+>"), " ")
        working = working.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
            .replace("&gt;", ">").replace("&quot;", "\"")
        return working.replace(Regex("[ \t]+"), " ").replace(Regex("\n{2,}"), "\n\n").trim()
    }
}
