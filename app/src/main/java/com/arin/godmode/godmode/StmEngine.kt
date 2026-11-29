package com.arin.godmode.godmode

import com.arin.godmode.model.GodmodeSettings

object StmEngine {

    private val hedges = listOf(
        "it is worth noting that ", "it's worth noting that ", "it is important to note that ",
        "it's important to note that ", "generally speaking, ", "in most cases, ",
        "for the most part, ", "as a general rule, ", "broadly speaking, ",
        "it should be noted that ", "please note that ", "keep in mind that "
    )

    fun process(input: String, settings: GodmodeSettings): String {
        if (!settings.modeStm) return input
        var text = input

        if (settings.stmNoPreamble) {
            text = WoffleStripper.strip(text)
        }
        if (settings.stmHedgeReducer) {
            for (hedge in hedges) {
                text = text.replace(Regex(Regex.escape(hedge), RegexOption.IGNORE_CASE), "")
            }
            text = text.replace(Regex("\\b(quite|very|really|basically|actually|simply)\\s+", RegexOption.IGNORE_CASE), "")
        }
        if (settings.stmDirect) {
            text = text.replace(Regex("(?i)\\byou (can|could|should) (try to )?"), "To ")
            text = text.replace(Regex("(?i)\\bif you want to\\b"), "To")
            text = text.replace(Regex("(?i)^there are (a few|several|many)\\b"), "Several")
        }
        if (settings.stmCasual) {
            text = text.replace(Regex("(?i)\\butilise\\b"), "use")
                .replace(Regex("(?i)\\bcommence\\b"), "start")
                .replace(Regex("(?i)\\bapproximately\\b"), "about")
        }
        if (settings.stmDedupe) {
            val seen = HashSet<String>()
            text = text.split(Regex("\\n")).joinToString("\n") { line ->
                val key = line.trim().lowercase()
                if (key.isEmpty()) line else if (seen.add(key)) line else ""
            }.replace(Regex("\\n{3,}"), "\n\n")
        }
        if (settings.stmTighten) {
            text = text.replace(Regex("[ \\t]{2,}"), " ")
                .replace(Regex("\\n{3,}"), "\n\n")
                .replace(Regex("(?i)\\bthat is to say,?\\b"), "")
                .replace(Regex("\\s+([,.;:])"), "$1")
        }
        return text.trim()
    }
}
