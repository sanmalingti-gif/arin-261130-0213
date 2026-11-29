package com.arin.godmode.godmode

import com.arin.godmode.net.WebTools
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.zip.ZipInputStream

class GithubTools(private val client: OkHttpClient) {

    private val web = WebTools(client)

    fun looksLikeRepoLink(text: String): Boolean =
        Regex("(github\\.com/[\\w.-]+/[\\w.-]+)").containsMatchIn(text)

    suspend fun gather(question: String, workDir: File): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = Regex("github\\.com/([\\w.-]+)/([\\w.-]+)").find(question)
            val urlMatches = Regex("https?://[^\\s]+").findAll(question).map { it.value }.toList()

            when {
                repo != null -> {
                    val owner = repo.groupValues[1]
                    val name = repo.groupValues[2].removeSuffix(".git")
                    cloneRepo(owner, name, workDir)
                }
                urlMatches.isNotEmpty() -> {
                    val pieces = urlMatches.take(3).map { url ->
                        val body = web.fetch(url).getOrElse { "Could not fetch $url" }
                        "SOURCE $url\n${body.take(6000)}"
                    }
                    pieces.joinToString("\n\n")
                }
                else -> error("No repository or URL in the question")
            }
        }
    }

    private suspend fun cloneRepo(owner: String, name: String, workDir: File): String = withContext(Dispatchers.IO) {
        val target = File(workDir, "github")
        target.mkdirs()
        val zipFile = File(target, "$name.zip")
        val branches = listOf("main", "master")
        var bytes: ByteArray? = null
        var lastError = ""

        for (branch in branches) {
            val url = "https://codeload.github.com/$owner/$name/zip/refs/heads/$branch"
            val result = runCatching {
                client.newCall(Request.Builder().url(url).get().build()).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    response.body?.bytes() ?: error("Empty body")
                }
            }
            if (result.isSuccess) {
                bytes = result.getOrNull()
                break
            } else {
                lastError = result.exceptionOrNull()?.message.orEmpty()
            }
        }

        val data = bytes ?: error("Could not download $owner/$name ($lastError)")
        zipFile.writeBytes(data)

        val extractDir = File(target, name)
        extractDir.mkdirs()
        val summary = StringBuilder()
        var inspected = 0
        var files = 0

        ZipInputStream(data.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null && inspected < 40) {
                val entryName = entry.name
                if (!entry.isDirectory) {
                    inspected += 1
                    val relative = entryName.substringAfter('/')
                    val output = File(extractDir, relative)
                    output.parentFile?.mkdirs()
                    runCatching { output.outputStream().use { stream -> zip.copyTo(stream) } }
                    files += 1
                    val readable = entryName.endsWith(".kt") ||
                        entryName.endsWith(".md") ||
                        entryName.endsWith(".js") ||
                        entryName.endsWith(".py") ||
                        entryName.endsWith(".json")
                    if (readable && files <= 8) {
                        val content = runCatching { output.readText().take(2500) }.getOrDefault("")
                        summary.append("\nFILE $entryName\n$content\n")
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        "Repository $owner/$name downloaded, $files files inspected.\n$summary"
    }

    /** Uses a git binary through the system shell when one happens to be present. */
    suspend fun gitCloneIfAvailable(owner: String, name: String, workDir: File): String = withContext(Dispatchers.IO) {
        val process = runCatching {
            ProcessBuilder(
                "/system/bin/sh",
                "-c",
                "cd ${workDir.absolutePath} && git clone --depth 1 https://github.com/$owner/$name"
            ).redirectErrorStream(true).start()
        }.getOrNull() ?: return@withContext "git not available"
        val output = withContext(Dispatchers.IO) { process.inputStream.bufferedReader().readText() }
        process.waitFor()
        output
    }
}
