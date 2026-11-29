package com.arin.godmode.model

import kotlinx.serialization.Serializable

@Serializable
data class Attachment(
    val name: String,
    val mime: String,
    val path: String
)

@Serializable
data class FightAttempt(
    val model: String,
    val step: Int,
    val stepName: String,
    val outcome: String,
    val note: String = ""
)

@Serializable
data class FightLog(
    val attempts: List<FightAttempt> = emptyList(),
    val mode: String = "",
    val winnerModel: String = "",
    val estimatedCents: Double = 0.0,
    val elapsedMs: Long = 0L
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: String,
    val text: String,
    val createdAt: Long = 0L,
    val attachments: List<Attachment> = emptyList(),
    val fight: FightLog? = null,
    val note: String = ""
)

@Serializable
data class Conversation(
    val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messages: List<ChatMessage> = emptyList()
)

@Serializable
data class Project(
    val id: String,
    val name: String,
    val createdAt: Long,
    val files: List<ProjectFile> = emptyList()
)

@Serializable
data class ProjectFile(
    val name: String,
    val content: String
)

@Serializable
data class Artifact(
    val id: String,
    val title: String,
    val language: String,
    val code: String,
    val createdAt: Long
)

@Serializable
data class MemoryItem(
    val id: String,
    val text: String,
    val topic: String,
    val createdAt: Long
)

@Serializable
data class McpServer(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true
)

@Serializable
data class WinRecord(
    val topic: String,
    val stepIndex: Int,
    val stepName: String,
    val model: String,
    val wins: Int = 1,
    val updatedAt: Long = 0L
)

@Serializable
data class AgentRoles(
    val fighter: String = "",
    val judge: String = "",
    val orchestrator: String = "",
    val repair: String = "",
    val classifier: String = ""
)
