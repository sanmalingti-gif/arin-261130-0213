package com.arin.godmode.godmode

import com.arin.godmode.data.SettingsRepository
import com.arin.godmode.model.AgentRoles
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class AgentManager(private val settings: SettingsRepository) {

    val roles: Flow<AgentRoles> = settings.roles

    suspend fun current(): AgentRoles = settings.roles.first()

    fun roleNames(): List<String> = listOf("fighter", "judge", "orchestrator", "repair", "classifier")

    suspend fun pin(role: String, modelName: String) {
        settings.updateRoles { current ->
            when (role.lowercase()) {
                "fighter" -> current.copy(fighter = modelName)
                "judge" -> current.copy(judge = modelName)
                "orchestrator" -> current.copy(orchestrator = modelName)
                "repair" -> current.copy(repair = modelName)
                "classifier" -> current.copy(classifier = modelName)
                else -> current
            }
        }
    }

    suspend fun pinnedFor(role: String): String {
        val current = settings.roles.first()
        return when (role.lowercase()) {
            "fighter" -> current.fighter
            "judge" -> current.judge
            "orchestrator" -> current.orchestrator
            "repair" -> current.repair
            "classifier" -> current.classifier
            else -> ""
        }
    }
}
