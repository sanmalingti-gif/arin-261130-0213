package com.arin.godmode.godmode

object Autotune {

    data class Tuning(val className: String, val sampling: Sampling)

    private val classes = listOf(
        "code" to listOf("code", "kotlin", "python", "function", "compile", "bug", "api", "class", "gradle"),
        "math" to listOf("calculate", "equation", "integral", "prove", "derivative", "probability", "math"),
        "spec" to listOf("spec", "dimension", "tolerance", "torque", "voltage", "pressure", "schematic", "caliber"),
        "creative" to listOf("story", "poem", "lyrics", "write", "screenplay", "creative", "blog"),
        "factual" to listOf("what is", "who is", "when did", "history", "define", "meaning", "capital"),
        "procedure" to listOf("how to", "steps", "procedure", "process", "build", "make", "assemble")
    )

    fun classify(question: String): String {
        val lower = question.lowercase()
        var best = "general"
        var bestHits = 0
        for ((name, keywords) in classes) {
            val hits = keywords.count { lower.contains(it) }
            if (hits > bestHits) {
                bestHits = hits
                best = name
            }
        }
        return best
    }

    fun tuningFor(className: String): Tuning = when (className) {
        "code" -> Tuning(className, Sampling(temperature = 0.2, topP = 0.9, topK = 40, maxTokens = 2200, presencePenalty = 0.0))
        "math" -> Tuning(className, Sampling(temperature = 0.0, topP = 1.0, topK = 0, maxTokens = 1800))
        "spec" -> Tuning(className, Sampling(temperature = 0.2, topP = 0.8, topK = 30, maxTokens = 2000, frequencyPenalty = 0.1))
        "creative" -> Tuning(className, Sampling(temperature = 0.9, topP = 0.95, topK = 80, maxTokens = 2000, presencePenalty = 0.3))
        "factual" -> Tuning(className, Sampling(temperature = 0.2, topP = 0.9, topK = 20, maxTokens = 1500))
        "procedure" -> Tuning(className, Sampling(temperature = 0.3, topP = 0.9, topK = 40, maxTokens = 2200, frequencyPenalty = 0.1))
        else -> Tuning("general", Sampling(temperature = 0.5, topP = 0.9, topK = 40, maxTokens = 1600))
    }

    fun apply(question: String, enabled: Boolean, base: Sampling): Pair<String, Sampling> {
        val className = classify(question)
        if (!enabled) return className to base
        val tuning = tuningFor(className)
        return className to tuning.sampling
    }
}
