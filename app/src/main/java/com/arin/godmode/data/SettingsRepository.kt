package com.arin.godmode.data

import android.content.Context
import com.arin.godmode.model.AgentRoles
import com.arin.godmode.model.AppSettings
import com.arin.godmode.model.GodmodeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Settings store backed by small JSON files in the app's files folder.
 *
 * Deliberately dependency-free: it needs no DataStore, so it cannot break the build if the
 * DataStore artefacts are missing. The public surface is unchanged (app / godmode / roles flows,
 * currentApp / currentGodmode, updateApp / updateGodmode / updateRoles), every write is serialised
 * through one lock so two screens can never clobber each other, and the values are reloaded on the
 * next launch.
 */
class SettingsRepository(context: Context) {

    private val folder: File = context.filesDir

    private val appFile = File(folder, "dominion_app_settings.json")
    private val godFile = File(folder, "dominion_godmode_settings.json")
    private val rolesFile = File(folder, "dominion_agent_roles.json")

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }
    private val lock = Mutex()

    private val appState = MutableStateFlow(AppSettings())
    private val godState = MutableStateFlow(GodmodeSettings())
    private val rolesState = MutableStateFlow(AgentRoles())

    val app: Flow<AppSettings> = appState.asStateFlow()
    val godmode: Flow<GodmodeSettings> = godState.asStateFlow()
    val roles: Flow<AgentRoles> = rolesState.asStateFlow()

    init {
        folder.mkdirs()
        readFile(appFile, AppSettings.serializer())?.let { appState.value = it }
        readFile(godFile, GodmodeSettings.serializer())?.let { godState.value = it }
        readFile(rolesFile, AgentRoles.serializer())?.let { rolesState.value = it }
    }

    suspend fun currentApp(): AppSettings = appState.value

    suspend fun currentGodmode(): GodmodeSettings = godState.value

    suspend fun updateApp(block: (AppSettings) -> AppSettings) = lock.withLock {
        val next = block(appState.value)
        writeFile(appFile, AppSettings.serializer(), next)
        appState.value = next
    }

    suspend fun updateGodmode(block: (GodmodeSettings) -> GodmodeSettings) = lock.withLock {
        val next = block(godState.value)
        writeFile(godFile, GodmodeSettings.serializer(), next)
        godState.value = next
    }

    suspend fun updateRoles(block: (AgentRoles) -> AgentRoles) = lock.withLock {
        val next = block(rolesState.value)
        writeFile(rolesFile, AgentRoles.serializer(), next)
        rolesState.value = next
    }

    private fun <T> readFile(file: File, serializer: KSerializer<T>): T? = runCatching {
        if (file.exists() && file.length() > 0) {
            json.decodeFromString(serializer, file.readText())
        } else {
            null
        }
    }.getOrNull()

    private suspend fun <T> writeFile(file: File, serializer: KSerializer<T>, value: T) {
        withContext(Dispatchers.IO) {
            runCatching {
                folder.mkdirs()
                val text = json.encodeToString(serializer, value)
                val temp = File(file.parentFile, file.name + ".tmp")
                temp.writeText(text)
                if (file.exists()) file.delete()
                if (!temp.renameTo(file)) file.writeText(text)
                if (temp.exists()) temp.delete()
            }
        }
    }
}
