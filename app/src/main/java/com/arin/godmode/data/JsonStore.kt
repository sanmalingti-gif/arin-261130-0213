package com.arin.godmode.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * File-backed JSON list store. Every read and write is serialised through one lock so two
 * screens can never overwrite each other.
 */
class JsonStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
    private val default: () -> T
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
    private val lock = Mutex()

    suspend fun read(): T = lock.withLock { readLocked() }

    suspend fun write(value: T) = lock.withLock {
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(serializer, value))
        }
    }

    suspend fun update(block: (T) -> T): T = lock.withLock {
        val next = block(readLocked())
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(serializer, next))
        }
        next
    }

    private fun readLocked(): T {
        val current = runCatching {
            if (file.exists()) json.decodeFromString(serializer, file.readText()) else default()
        }.getOrNull()
        return current ?: default()
    }
}
