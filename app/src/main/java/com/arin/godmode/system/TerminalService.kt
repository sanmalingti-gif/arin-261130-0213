package com.arin.godmode.system

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

class TerminalService(private val context: Context) {

    data class ShellResult(val code: Int, val output: String, val elapsedMs: Long)

    fun workingDir(): File {
        val dir = File(context.filesDir, "linux")
        dir.mkdirs()
        return dir
    }

    suspend fun run(command: String, timeoutMs: Long = 30_000): ShellResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val dir = workingDir()
        if (command.isBlank()) return@withContext ShellResult(0, "", 0L)
        val process = runCatching {
            ProcessBuilder("/system/bin/sh", "-c", command)
                .directory(dir)
                .redirectErrorStream(true)
                .start()
        }.getOrElse { return@withContext ShellResult(1, "Could not start shell: ${it.message}", 0L) }

        val output = withTimeoutOrNull(timeoutMs) {
            process.inputStream.bufferedReader().readText()
        } ?: run {
            process.destroyForcibly()
            "Timed out after ${timeoutMs}ms"
        }
        val code = runCatching { process.waitFor() }.getOrDefault(1)
        ShellResult(code, output, System.currentTimeMillis() - started)
    }

    suspend fun listFolder(): List<String> = withContext(Dispatchers.IO) {
        workingDir().listFiles()?.sortedBy { it.name }?.map { file ->
            (if (file.isDirectory) "dir  " else "file ") + file.name + "  " + file.length() + " B"
        } ?: emptyList()
    }
}
