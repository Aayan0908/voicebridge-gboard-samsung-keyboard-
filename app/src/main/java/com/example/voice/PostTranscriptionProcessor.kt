package com.example.voice

/**
 * Post-transcription processing layer that automatically fixes common
 * capitalization and spacing errors using dictionary-based lookups and regex rules.
 */
object PostTranscriptionProcessor {

    private val protectedTokenRegex =
        Regex("https?://[^\\s]+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

    private val contractionApostropheRegex =
        Regex("(?i)\\b([A-Za-z]+)\\s+'\\s*(s|t|re|ve|ll|d|m)\\b")

    private val spaceBeforePunctRegex = Regex("[ \\t]+([,.:;?!%])")
    private val missingSpaceAfterPunctRegex = Regex("([,;?!])([A-Za-z])")
    private val missingSpaceAfterColonRegex = Regex("([A-Za-z]):([A-Za-z])")
    private val missingSpaceAfterPeriodRegex = Regex("([a-z]{2,})\\.([A-Za-z])")
    private val timeMeridiemRegex = Regex("(?i)\\b(\\d{1,2}(?::\\d{2})?)\\s*(am|pm)\\b")

    /**
     * Dictionary of common lowercase/unformatted spoken tokens mapped to their canonical casing or form.
     */
    private val dictionary: Map<String, String> = mapOf(
        // First-person pronoun & contractions
        "i" to "I",
        "i'm" to "I'm",
        "im" to "I'm",
        "i've" to "I've",
        "ive" to "I've",
        "i'll" to "I'll",
        "i'd" to "I'd",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "shouldnt" to "shouldn't",
        "wouldnt" to "wouldn't",
        "couldnt" to "couldn't",
        "youre" to "you're",
        "theyre" to "they're",
        "thats" to "that's",
        "whats" to "what's",
        "theres" to "there's",
        "heres" to "here's",
        // Days of week
        "monday" to "Monday",
        "tuesday" to "Tuesday",
        "wednesday" to "Wednesday",
        "thursday" to "Thursday",
        "friday" to "Friday",
        "saturday" to "Saturday",
        "sunday" to "Sunday",
        // Unambiguous months
        "january" to "January",
        "february" to "February",
        "april" to "April",
        "august" to "August",
        "september" to "September",
        "october" to "October",
        "november" to "November",
        "december" to "December",
        // Common acronyms, platforms, and brands
        "api" to "API",
        "apis" to "APIs",
        "url" to "URL",
        "urls" to "URLs",
        "http" to "HTTP",
        "https" to "HTTPS",
        "json" to "JSON",
        "csv" to "CSV",
        "sdk" to "SDK",
        "ui" to "UI",
        "ux" to "UX",
        "ai" to "AI",
        "ok" to "OK",
        "tv" to "TV",
        "usa" to "USA",
        "uk" to "UK",
        "android" to "Android",
        "kotlin" to "Kotlin",
        "google" to "Google",
        "openai" to "OpenAI",
        "groq" to "Groq",
        "voiceboard" to "VoiceBoard",
        "gboard" to "Gboard"
    )

    private val dictionaryWordRegex: Regex by lazy {
        val alternation = dictionary.keys
            .sortedByDescending { it.length }
            .joinToString("|") { Regex.escape(it) }
        Regex("(?i)\\b($alternation)\\b")
    }

    fun process(
        rawText: String,
        fixCapitalization: Boolean = true,
        fixSpacing: Boolean = true
    ): String {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return ""

        // Protect URLs and email addresses from spacing/punctuation splits
        val protectedValues = mutableListOf<String>()
        var text = protectedTokenRegex.replace(trimmed) { match ->
            val token = "__VBTOK${protectedValues.size}__"
            protectedValues.add(match.value)
            token
        }

        if (fixSpacing) {
            text = applySpacingRules(text)
        }

        if (fixCapitalization) {
            text = applyDictionaryAndCapitalization(text)
        }

        // Restore protected tokens
        for (i in protectedValues.indices) {
            text = text.replace("__VBTOK${i}__", protectedValues[i])
        }

        return text.trim()
    }

    private fun applySpacingRules(input: String): String {
        var text = input.replace("\r\n", "\n")
        // Clean horizontal whitespace around newlines
        text = text.replace(Regex("[ \\t]*\\n[ \\t]*"), "\n")
        text = text.replace(Regex("\\n{3,}"), "\n\n")
        // Collapse repeated spaces/tabs
        text = text.replace(Regex("[ \\t]{2,}"), " ")
        // Fix spaced apostrophes in contractions: "I ' m" -> "I'm"
        text = contractionApostropheRegex.replace(text, "$1'$2")
        // Remove stray spaces before punctuation
        text = spaceBeforePunctRegex.replace(text, "$1")
        // Ensure a space after punctuation when followed by a letter
        text = missingSpaceAfterPunctRegex.replace(text, "$1 $2")
        text = missingSpaceAfterColonRegex.replace(text, "$1: $2")
        text = missingSpaceAfterPeriodRegex.replace(text, "$1. $2")
        // Parentheses/bracket spacing
        text = text.replace(Regex("([(\\[])\\s+"), "$1")
        text = text.replace(Regex("\\s+([)\\]])"), "$1")
        text = text.replace(Regex("([A-Za-z0-9,])\\("), "$1 (")
        text = text.replace(Regex("([)\\]])([A-Za-z0-9])"), "$1 $2")
        return text
    }

    private fun applyDictionaryAndCapitalization(input: String): String {
        var text = dictionaryWordRegex.replace(input) { match ->
            dictionary[match.value.lowercase()] ?: match.value
        }
        text = timeMeridiemRegex.replace(text) { match ->
            "${match.groupValues[1]} ${match.groupValues[2].uppercase()}"
        }
        return capitalizeSentences(text)
    }

    private fun capitalizeSentences(text: String): String {
        if (text.isEmpty()) return ""
        val chars = text.toCharArray()
        var capitalizeNext = true

        for (i in chars.indices) {
            val c = chars[i]
            if (capitalizeNext && c.isLetter()) {
                chars[i] = c.titlecaseChar()
                capitalizeNext = false
            } else if (c == '\n') {
                capitalizeNext = true
            } else if (c == '.' || c == '?' || c == '!') {
                if (i == chars.lastIndex || chars[i + 1].isWhitespace()) {
                    capitalizeNext = true
                }
            } else if (!c.isWhitespace() && c != '"' && c != '\'' && c != '(' && c != '[') {
                capitalizeNext = false
            }
        }
        return String(chars)
    }
}
