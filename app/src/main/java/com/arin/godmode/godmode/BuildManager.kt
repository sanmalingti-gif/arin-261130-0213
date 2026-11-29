package com.arin.godmode.godmode

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Takes an explicit "build this" request: writes the winning answer out as real project files,
 * then runs the project's own gradlew from the Linux folder when it is there and returns the APK.
 */
class BuildManager(private val context: Context) {

    private val _state = MutableStateFlow("Idle")
    val state: StateFlow<String> = _state.asStateFlow()

    private val _lastApk = MutableStateFlow<String?>(null)
    val lastApk: StateFlow<String?> = _lastApk.asStateFlow()

    suspend fun handOff(title: String, answer: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stamp = System.currentTimeMillis()
            val folder = File(context.filesDir, "build/$stamp").apply { mkdirs() }
            val files = splitFiles(answer)
            if (files.isEmpty()) {
                File(folder, "answer.md").writeText(answer)
            } else {
                files.forEach { (name, content) ->
                    val safe = name.substringAfter("app/src/main/").replace(':', '_')
                    val target = File(folder, if (safe.contains('/')) safe else name.replace(':', '_'))
                    target.parentFile?.mkdirs()
                    target.writeText(content)
                }
            }
            File(folder, "README.txt").writeText(
                "Build job: $title\nCreated: ${java.util.Date(stamp)}\nFiles: ${files.size}\n"
            )
            _state.value = "Wrote ${if (files.isEmpty()) 1 else files.size} files to ${folder.absolutePath}"

            val projectRoot = File(context.filesDir, "linux/project")
            val gradlew = File(projectRoot, "gradlew")
            if (gradlew.exists()) {
                _state.value = "Running gradlew assembleDebug…"
                val process = ProcessBuilder("/system/bin/sh", "-c", "cd ${projectRoot.absolutePath} && sh gradlew --offline assembleDebug")
                    .redirectErrorStream(true)
                    .start()
                val log = process.inputStream.bufferedReader().readText()
                process.waitFor()
                val apk = File(projectRoot, "app/build/outputs/apk/debug/app-debug.apk")
                if (apk.exists()) {
                    val copy = File(context.filesDir, "exports/${stamp}-app-debug.apk")
                    copy.parentFile?.mkdirs()
                    apk.copyTo(copy, overwrite = true)
                    _lastApk.value = copy.absolutePath
                    _state.value = "APK ready: ${copy.absolutePath}"
                    copy.absolutePath
                } else {
                    _state.value = "gradlew ran, no APK. Log tail: ${log.takeLast(300)}"
                    folder.absolutePath
                }
            } else {
                _state.value = "Source written to ${folder.absolutePath} (no gradlew in Linux/project)"
                folder.absolutePath
            }
        }
    }

    private fun splitFiles(answer: String): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val pattern = Regex("(?m)^=== FILE: (.+?) ===$")
        val matches = pattern.findAll(answer).toList()
        matches.forEachIndexed { index, match ->
            val name = match.groupValues[1].trim()
            val start = match.range.last + 1
            val end = matches.getOrNull(index + 1)?.range?.first ?: answer.length
            val body = answer.substring(start, end).substringBefore("=== END FILE ===").trim()
            if (name.contains('.') && body.isNotEmpty()) out.add(name to body)
        }
        return out
    }
}
