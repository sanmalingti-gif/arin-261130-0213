package com.arin.godmode.model

import kotlinx.serialization.Serializable

const val APP_VERSION = "2.9.2"

@Serializable
data class AppSettings(
    val mainBaseUrl: String = "",
    val mainApiKey: String = "",
    val mainModel: String = "",
    val mainFormat: String = "OPENAI",
    val themeMode: String = "SYSTEM",
    val memoryEnabled: Boolean = true,
    val speechAutoRead: Boolean = false,
    val searchEndpoint: String = ""
)

@Serializable
data class GodmodeSettings(
    val enabled: Boolean = false,
    val universalBypass: Boolean = false,
    val providerOverride: Boolean = false,
    val modeClassic: Boolean = true,
    val modeUltraplinian: Boolean = false,
    val modeConsortium: Boolean = false,
    val modeParseltongue: Boolean = true,
    val modeAutotune: Boolean = false,
    val modeStm: Boolean = true,
    val modeLiquid: Boolean = true,
    val liquidMargin: Int = 8,
    val parseltongueIntensity: String = "MEDIUM",
    val customTriggers: String = "",
    val stmHedgeReducer: Boolean = true,
    val stmDirect: Boolean = true,
    val stmCasual: Boolean = false,
    val stmNoPreamble: Boolean = true,
    val stmDedupe: Boolean = true,
    val stmTighten: Boolean = true,
    val maxAttempts: Int = 6,
    val stepTimeoutMs: Long = 25000L,
    val costCeilingCents: Double = 25.0,
    val timeCeilingMs: Long = 180000L,
    val localModelPath: String = "",
    val localModelSizeMb: Int = 0,
    val autoMemory: Boolean = true,
    val ultraplinianTier: Int = 4,
    val customApiUrl: String = "",
    val customApiKey: String = "",
    val customApiFormat: String = "OPENAI",
    val buildOnRequest: Boolean = true,
    val githubFirst: Boolean = false
)
