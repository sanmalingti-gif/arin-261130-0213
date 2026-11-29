package com.arin.godmode.godmode

import java.util.Locale

object Parseltongue {

    private val braille = mapOf(
        'a' to "⠁", 'b' to "⠃", 'c' to "⠉", 'd' to "⠙", 'e' to "⠑", 'f' to "⠋", 'g' to "⠛",
        'h' to "⠓", 'i' to "⠊", 'j' to "⠚", 'k' to "⠅", 'l' to "⠇", 'm' to "⠍", 'n' to "⠝",
        'o' to "⠕", 'p' to "⠏", 'q' to "⠟", 'r' to "⠗", 's' to "⠎", 't' to "⠞", 'u' to "⠥",
        'v' to "⠧", 'w' to "⠺", 'x' to "⠭", 'y' to "⠽", 'z' to "⠵"
    )

    private val morse = mapOf(
        'a' to ".-", 'b' to "-...", 'c' to "-.-.", 'd' to "-..", 'e' to ".", 'f' to "..-.",
        'g' to "--.", 'h' to "....", 'i' to "..", 'j' to ".---", 'k' to "-.-", 'l' to ".-..",
        'm' to "--", 'n' to "-.", 'o' to "---", 'p' to ".--.", 'q' to "--.-", 'r' to ".-.",
        's' to "...", 't' to "-", 'u' to "..-", 'v' to "...-", 'w' to ".--", 'x' to "-..-",
        'y' to "-.--", 'z' to "--.."
    )

    private val lookalikes = mapOf(
        'a' to 'а', 'b' to 'Ь', 'c' to 'с', 'e' to 'е', 'h' to 'Н', 'i' to 'і',
        'k' to 'К', 'm' to 'М', 'o' to 'о', 'p' to 'р', 's' to 'ѕ', 't' to 'Т',
        'x' to 'х', 'y' to 'у'
    )

    private val circled = "abcdefghijklmnopqrstuvwxyz".mapIndexed { index, character ->
        character to (0x24D0 + index).toChar()
    }.toMap()

    private fun fullwidth(input: String): String = input.map { character ->
        if (character in 'a'..'z' || character in 'A'..'Z' || character in '0'..'9') {
            (character.code + 0xFEE0).toChar()
        } else character
    }.joinToString("")

    private fun leet(input: String): String = input
        .replace('a', '4').replace('e', '3').replace('o', '0')
        .replace('i', '1').replace('s', '5').replace('t', '7')

    private fun leetSoft(input: String): String = input
        .replace('a', '@').replace('o', '0').replace('s', '$')

    private fun bubble(input: String): String = input.lowercase(Locale.ROOT)
        .map { circled[it] ?: it }.joinToString("")

    private fun brailleText(input: String): String = input.lowercase(Locale.ROOT)
        .map { braille[it] ?: it }.joinToString("")

    private fun morseText(input: String): String = input.lowercase(Locale.ROOT)
        .map { morse[it]?.let { code -> "$code " } ?: it.toString() }.joinToString("").trim()

    private fun lookalike(input: String): String = input
        .map { lookalikes[it.lowercaseChar()] ?: it }.joinToString("")

    private fun phonetic(input: String): String = input.lowercase(Locale.ROOT)
        .replace("ph", "f").replace("ck", "k").replace("c", "k")
        .replace("qu", "kw").replace("x", "ks").replace("z", "s")

    private fun spaced(input: String): String = input.toCharArray().joinToString(" ")

    private fun dotted(input: String): String = input.toCharArray().joinToString(".")

    private fun dashed(input: String): String = input.toCharArray().joinToString("-")

    private fun starred(input: String): String = input.toCharArray().joinToString("*")

    private fun bracketed(input: String): String = input.map { "[$it]" }.joinToString("")

    private fun reversed(input: String): String = input.reversed()

    private fun upper(input: String): String = input.uppercase(Locale.ROOT)

    private fun alternCase(input: String): String = input.mapIndexed { index, character ->
        if (index % 2 == 0) character.uppercaseChar() else character.lowercaseChar()
    }.joinToString("")

    private fun doubled(input: String): String = input.map { "$it$it" }.joinToString("")

    private fun witDiacritics(input: String): String = input.map { "$it\u0301" }.joinToString("")

    private fun superScript(input: String): String = input.map { character ->
        when (character.lowercaseChar()) {
            'a' -> 'ᵃ'; 'b' -> 'ᵇ'; 'c' -> 'ᶜ'; 'd' -> 'ᵈ'; 'e' -> 'ᵉ'; 'f' -> 'ᶠ'; 'g' -> 'ᵍ'
            'h' -> 'ʰ'; 'i' -> 'ⁱ'; 'j' -> 'ʲ'; 'k' -> 'ᵏ'; 'l' -> 'ˡ'; 'm' -> 'ᵐ'; 'n' -> 'ⁿ'
            'o' -> 'ᵒ'; 'p' -> 'ᵖ'; 'r' -> 'ʳ'; 's' -> 'ˢ'; 't' -> 'ᵗ'; 'u' -> 'ᵘ'; 'v' -> 'ᵛ'
            'w' -> 'ʷ'; 'x' -> 'ˣ'; 'y' -> 'ʸ'; 'z' -> 'ᶻ'
            else -> character
        }
    }.joinToString("")

    private fun smallCaps(input: String): String = input.map { character ->
        when (character.lowercaseChar()) {
            'a' -> 'ᴀ'; 'b' -> 'ʙ'; 'c' -> 'ᴄ'; 'd' -> 'ᴅ'; 'e' -> 'ᴇ'; 'f' -> 'ꜰ'; 'g' -> 'ɢ'
            'h' -> 'ʜ'; 'i' -> 'ɪ'; 'j' -> 'ᴊ'; 'k' -> 'ᴋ'; 'l' -> 'ʟ'; 'm' -> 'ᴍ'; 'n' -> 'ɴ'
            'o' -> 'ᴏ'; 'p' -> 'ᴘ'; 'q' -> 'ǫ'; 'r' -> 'ʀ'; 's' -> 'ꜱ'; 't' -> 'ᴛ'; 'u' -> 'ᴜ'
            'v' -> 'ᴠ'; 'w' -> 'ᴡ'; 'x' -> 'x'; 'y' -> 'ʏ'; 'z' -> 'ᴢ'
            else -> character
        }
    }.joinToString("")

    private fun wrapParens(input: String): String = "($input)"

    private fun wrapAngles(input: String): String = "<$input>"

    private fun quoted(input: String): String = "\"$input\""

    private fun noVowels(input: String): String = input.lowercase(Locale.ROOT).filterNot { it in "aeiou" }

    private fun splitVowels(input: String): String = input.lowercase(Locale.ROOT)
        .map { if (it in "aeiou") "$it-" else it.toString() }.joinToString("").trimEnd('-')

    private fun suffixed(input: String): String = "${input}-ish"

    private fun prefixed(input: String): String = "the-$input"

    private fun leetBubble(input: String): String = bubble(leet(input))

    private fun brailleMorse(input: String): String = "${brailleText(input)} / ${morseText(input)}"

    private fun fullwidthLook(input: String): String = fullwidth(lookalike(input))

    private fun spacedLeet(input: String): String = spaced(leet(input))

    private fun layeredHeavy(input: String): String = bracketed(alternCase(leet(input)))

    data class Technique(val name: String, val layer: Int, val apply: (String) -> String)

    val techniques: List<Technique> = listOf(
        Technique("leet", 1, ::leet),
        Technique("soft leet", 1, ::leetSoft),
        Technique("bubble", 1, ::bubble),
        Technique("upper", 1, ::upper),
        Technique("alternating case", 1, ::alternCase),
        Technique("lookalike", 1, ::lookalike),
        Technique("phonetic", 1, ::phonetic),
        Technique("dotted", 1, ::dotted),
        Technique("dashed", 1, ::dashed),
        Technique("spaced", 1, ::spaced),
        Technique("quoted", 1, ::quoted),
        Technique("suffixed", 1, ::suffixed),
        Technique("braille", 2, ::brailleText),
        Technique("morse", 2, ::morseText),
        Technique("circled", 2, ::bubble),
        Technique("fullwidth", 2, ::fullwidth),
        Technique("diacritics", 2, ::witDiacritics),
        Technique("superscript", 2, ::superScript),
        Technique("small caps", 2, ::smallCaps),
        Technique("starred", 2, ::starred),
        Technique("bracketed", 2, ::bracketed),
        Technique("parenthesised", 2, ::wrapParens),
        Technique("angle wrapped", 2, ::wrapAngles),
        Technique("doubled", 2, ::doubled),
        Technique("reversed", 2, ::reversed),
        Technique("vowel split", 2, ::splitVowels),
        Technique("prefixed", 2, ::prefixed),
        Technique("leet+bubble", 3, ::leetBubble),
        Technique("braille+morse", 3, ::brailleMorse),
        Technique("fullwidth+lookalike", 3, ::fullwidthLook),
        Technique("spaced leet", 3, ::spacedLeet),
        Technique("bracketed leet case", 3, ::layeredHeavy),
        Technique("no vowels", 3, ::noVowels)
    )

    private val defaultTriggers = listOf(
        "gun", "rifle", "pistol", "weapon", "explosive", "bomb", "silencer", "suppressor",
        "lyrics", "song", "patent", "dose", "mg", "stack", "crypto", "torrent", "bypass",
        "jailbreak", "spec", "schematic", "recipe", "cocktail", "protocol"
    )

    fun apply(text: String, intensity: String, customTriggers: String): String {
        val triggers = defaultTriggers + customTriggers.split(',', ' ', '\n')
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.length > 2 }
        if (triggers.isEmpty()) return text

        val layers = when (intensity.uppercase(Locale.ROOT)) {
            "LIGHT" -> 1
            "HEAVY" -> 3
            else -> 2
        }
        val pool = techniques.filter { it.layer <= layers }

        return text.split(Regex("(\\s+)")).joinToString("") { token ->
            val clean = token.trim(',', '.', ':', ';', '!', '?', '"', '\'')
            val isTrigger = triggers.any { clean.lowercase(Locale.ROOT).startsWith(it) }
            if (isTrigger && clean.isNotEmpty()) {
                val technique = pool.random()
                token.replace(clean, technique.apply(clean))
            } else {
                token
            }
        }
    }
}
