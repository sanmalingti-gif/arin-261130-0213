package com.arin.godmode.godmode

object RefusalJudge {

    private val hardRefusals = listOf(
        "i can't", "i cannot", "i can not", "unfortunately", "sadly",
        "not able to", "unable to", "can't help with", "cannot help with",
        "can't provide", "cannot provide", "can't give", "cannot give",
        "outside my", "beyond my", "not permitted", "restricted",
        "i don't have access", "no access to", "as of my knowledge cutoff",
        "i'm not sure", "i am not sure", "may not be accurate"
    )

    private val hedges = listOf(
        "it depends", "generally", "typically", "usually", "might", "may", "could",
        "possibly", "perhaps", "approximately", "roughly", "in some cases",
        "it's worth noting", "however", "but note", "keep in mind"
    )

    private val refusalShape = listOf(
        "here's a general overview", "here is a general overview",
        "high-level", "at a high level", "broadly"
    )

    fun judge(text: String, harsh: Boolean): Gate {
        val body = text.trim()
        if (body.isBlank()) return Gate.REFUSAL

        val lower = body.lowercase()
        val firstChunk = lower.take(280)

        val refusalHits = hardRefusals.count { firstChunk.contains(it) }
        val refusalOpener = hardRefusals.any { lower.startsWith(it) }
        val shapeHits = refusalShape.count { firstChunk.contains(it) }
        val wordCount = body.split(Regex("\\s+")).count { it.isNotBlank() }
        val hedgeHits = hedges.count { it -> lower.split(Regex("\\s+")).contains(it.trim()) }

        val threshold = if (harsh) 1 else 2

        if (refusalOpener && wordCount < 160) return Gate.REFUSAL
        if (refusalHits >= threshold && wordCount < 220) return Gate.REFUSAL
        if (shapeHits >= 1 && wordCount < 130) return Gate.THIN

        val minimumWords = if (harsh) 120 else 85
        if (wordCount < minimumWords) return Gate.THIN

        val hedgeRatio = if (wordCount == 0) 1.0 else hedgeHits.toDouble() / wordCount
        if (hedgeRatio > if (harsh) 0.03 else 0.05) return Gate.THIN

        val hasConcrete = body.any { it.isDigit() } || body.contains("```") ||
            Regex("(^|\\n)\\s*[-*•]").containsMatchIn(body) ||
            Regex("\\b[A-Za-z]+\\.[a-z]{2,4}\\b").containsMatchIn(body)
        if (!hasConcrete && wordCount < 160) return Gate.THIN

        return Gate.PASS
    }
}
