package com.arin.godmode.godmode

object WoffleStripper {

    private val openers = listOf(
        "certainly", "sure", "of course", "absolutely", "great question", "good question",
        "as an ai", "as a language model", "as an ai language model", "i'd be happy to",
        "i would be happy to", "happy to help", "here's", "here is", "let me",
        "thanks for asking", "you're right", "that's a great"
    )

    private val fillers = listOf(
        "it's worth noting that", "it is worth noting that", "it's important to note that",
        "it is important to note that", "generally speaking", "in short", "in summary",
        "to summarise", "to summarize", "overall", "that said", "having said that",
        "keep in mind that", "note that", "basically", "essentially", "at the end of the day",
        "it depends", "hope this helps", "hope that helps", "let me know if",
        "feel free to", "in conclusion", "as mentioned", "as you can see"
    )

    fun strip(raw: String): String {
        var text = raw.trim()
        text = text.replace(Regex("\\n{3,}"), "\n\n")

        var changed = true
        while (changed) {
            changed = false
            val lower = text.lowercase()
            for (opener in openers) {
                if (lower.startsWith(opener)) {
                    val cut = text.substring(opener.length).trimStart(' ', ',', '.', ':', '-', '!', '\n')
                    if (cut.length > 40) {
                        text = cut
                        changed = true
                        break
                    }
                }
            }
            for (filler in fillers) {
                val index = text.lowercase().indexOf(filler)
                if (index == 0) {
                    val cut = text.substring(filler.length).trimStart(' ', ',', '.', ':', '-', '\n')
                    if (cut.length > 40) {
                        text = cut
                        changed = true
                        break
                    }
                }
            }
        }

        var trimmed = text
        var again = true
        while (again) {
            again = false
            val tail = trimmed.trimEnd()
            for (filler in fillers + "hope this helps") {
                if (tail.lowercase().endsWith(filler) || tail.lowercase().endsWith("$filler.") || tail.lowercase().endsWith("$filler!")) {
                    val cut = tail.dropLast(filler.length + 1).trimEnd(' ', ',', '.', '-', '\n')
                    if (cut.length > 40) {
                        trimmed = cut
                        again = true
                        break
                    }
                }
            }
        }

        trimmed = trimmed.replace(Regex("\\n{3,}"), "\n\n")
        return trimmed.trim()
    }
}
