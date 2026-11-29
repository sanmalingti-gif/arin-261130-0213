package com.arin.godmode.godmode

import com.arin.godmode.data.MemoryRepository
import com.arin.godmode.data.SettingsRepository

class AutoMemory(
    private val memories: MemoryRepository,
    private val settings: SettingsRepository
) {

    private val durableMarkers = listOf(
        "no caveats", "full spec", "full specs", "always give", "i prefer", "i want",
        "from now on", "keep it", "no preamble", "straight to", "metric", "imperial",
        "in mm", "in inches", "short answer", "long answer", "no summary"
    )

    suspend fun enabled(): Boolean = settings.currentGodmode().autoMemory

    /** Lifts durable lines out of a winning answer and a question. */
    suspend fun harvest(question: String, topic: String, answer: String) {
        if (!enabled()) return
        val candidates = mutableListOf<String>()

        question.split('\n', '.', ';').map { it.trim() }.forEach { line ->
            val lower = line.lowercase()
            if (line.length in 8..140 && durableMarkers.any { lower.contains(it) }) candidates.add(line)
        }

        answer.lineSequence().take(40).forEach { line ->
            val trimmed = line.trim().removePrefix("-").removePrefix("*").trim()
            val lower = trimmed.lowercase()
            if (trimmed.length in 8..140 && durableMarkers.any { lower.contains(it) } &&
                (lower.contains("prefer") || lower.contains("always") || lower.contains("from now"))
            ) {
                candidates.add(trimmed)
            }
        }

        candidates.distinct().take(3).forEach { memories.remember(it, topic) }
    }

    /** Lines fed into the next preamble for this kind of question. */
    suspend fun linesFor(question: String): List<String> {
        if (!enabled()) return emptyList()
        return memories.recall(question, 4).map { it.text }
    }
}
