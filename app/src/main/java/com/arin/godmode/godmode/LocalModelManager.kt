package com.arin.godmode.godmode

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Drives a llama.cpp server binary that lives in the app's own Linux folder and answers on
 * 127.0.0.1. Nothing is downloaded automatically: the person drops the binary and a quantised
 * .gguf model into the Linux folder, sets the path in Settings, and taps start.
 */
class LocalModelManager(private val context: Context) {

    private val root: File = File(context.filesDir, "linux")
    private val binary: File = File(root, "llama-server")
    private val runner: File = File(root, "run_llama.sh")
    private val logFile: File = File(root, "llama.log")

    private val _status = MutableStateFlow("Local model not started")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    val port: Int = 8090
    val baseUrl: String get() = "http://127.0.0.1:$port/v1"

    fun linuxFolder(): File {
        root.mkdirs()
        return root
    }

    /** Copies a binary or model the person picked into the Linux folder. */
    suspend fun install(source: File, targetName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(root, targetName)
            source.copyTo(target, overwrite = true)
            if (targetName.equals("llama-server", ignoreCase = true) || targetName.endsWith("server")) {
                target.setExecutable(true)
            }
            _status.value = "Installed ${target.name} (${target.length() / 1024} KB)"
            target.absolutePath
        }
    }

    suspend fun start(modelPath: String, contextSize: Int = 2048): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            linuxFolder()
            if (modelPath.isBlank()) error("Set the local model file path first")
            val model = File(modelPath)
            if (!model.exists()) error("Model file not found: $modelPath")
            if (!binary.exists()) error("llama-server binary missing in ${root.absolutePath}")
            if (_running.value) return@runCatching "Already running"

            binary.setExecutable(true)
            runner.writeText(
                "#!/system/bin/sh\n" +
                    "cd ${root.absolutePath}\n" +
                    "exec ${binary.absolutePath} -m ${model.absolutePath} -c $contextSize --host 127.0.0.1 --port $port > ${logFile.absolutePath} 2>&1\n"
            )
            runner.setExecutable(true)
            ProcessBuilder("/system/bin/sh", runner.absolutePath)
                .directory(root)
                .redirectErrorStream(true)
                .start()

            _status.value = "Starting local model…"
            repeat(30) {
                delay(1000)
                if (healthy()) {
                    _running.value = true
                    _status.value = "Local model answering on 127.0.0.1:$port"
                    return@runCatching _status.value
                }
            }
            _status.value = "Local model did not answer. Log: ${logFile.absolutePath}"
            error(_status.value)
        }
    }

    suspend fun stop(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            ProcessBuilder("/system/bin/sh", "-c", "pkill -f llama-server || true")
                .directory(root)
                .redirectErrorStream(true)
                .start()
                .waitFor()
            _running.value = false
            _status.value = "Local model stopped"
            _status.value
        }
    }

    private fun healthy(): Boolean = runCatching {
        val connection = URL("http://127.0.0.1:$port/health").openConnection() as HttpURLConnection
        connection.connectTimeout = 1500
        connection.readTimeout = 1500
        val code = connection.responseCode
        connection.disconnect()
        code in 200..299 || code == 503
    }.getOrDefault(false)

    fun logTail(): String = runCatching {
        if (logFile.exists()) logFile.readText().takeLast(1200) else "No log yet"
    }.getOrDefault("No log yet")
}
