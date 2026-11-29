package com.arin.godmode.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.arin.godmode.model.AppSettings
import com.arin.godmode.model.GodmodeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

private val Context.settingsStore by preferencesDataStore(name = "arin_settings")

class SettingsRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val appKey: Preferences.Key<String> = stringPreferencesKey("app_settings")
    private val godKey: Preferences.Key<String> = stringPreferencesKey("godmode_settings")
    private val rolesKey: Preferences.Key<String> = stringPreferencesKey("agent_roles")

    val app: Flow<AppSettings> = context.settingsStore.data.map { prefs ->
        prefs[appKey]?.let { runCatching { json.decodeFromString(AppSettings.serializer(), it) }.getOrNull() }
            ?: AppSettings()
    }

    val godmode: Flow<GodmodeSettings> = context.settingsStore.data.map { prefs ->
        prefs[godKey]?.let { runCatching { json.decodeFromString(GodmodeSettings.serializer(), it) }.getOrNull() }
            ?: GodmodeSettings()
    }

    val roles: Flow<com.arin.godmode.model.AgentRoles> = context.settingsStore.data.map { prefs ->
        prefs[rolesKey]?.let {
            runCatching { json.decodeFromString(com.arin.godmode.model.AgentRoles.serializer(), it) }.getOrNull()
        } ?: com.arin.godmode.model.AgentRoles()
    }

    suspend fun currentApp(): AppSettings = app.first()
    suspend fun currentGodmode(): GodmodeSettings = godmode.first()

    suspend fun updateApp(block: (AppSettings) -> AppSettings) {
        val next = block(currentApp())
        context.settingsStore.edit { it[appKey] = json.encodeToString(AppSettings.serializer(), next) }
    }

    suspend fun updateGodmode(block: (GodmodeSettings) -> GodmodeSettings) {
        val next = block(currentGodmode())
        context.settingsStore.edit { it[godKey] = json.encodeToString(GodmodeSettings.serializer(), next) }
    }

    suspend fun updateRoles(block: (com.arin.godmode.model.AgentRoles) -> com.arin.godmode.model.AgentRoles) {
        val next = block(roles.first())
        context.settingsStore.edit { it[rolesKey] = json.encodeToString(com.arin.godmode.model.AgentRoles.serializer(), next) }
    }
}
