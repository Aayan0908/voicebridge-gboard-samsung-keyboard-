package com.example.voice

import com.example.data.VoiceSnippet

object VoiceMacroProcessor {

    private val punctuationRules = listOf(
        Regex("(?i)\\s*\\b(?:period|full stop)\\b\\s*") to ". ",
        Regex("(?i)\\s*\\bcomma\\b\\s*") to ", ",
        Regex("(?i)\\s*\\bquestion mark\\b\\s*") to "? ",
        Regex("(?i)\\s*\\bexclamation (?:mark|point)\\b\\s*") to "! ",
        Regex("(?i)\\s*\\bcolon\\b\\s*") to ": ",
        Regex("(?i)\\s*\\bsemicolon\\b\\s*") to "; ",
        Regex("(?i)\\s*\\bnew line\\b\\s*") to "\n",
        Regex("(?i)\\s*\\bnew paragraph\\b\\s*") to "\n\n",
        Regex("(?i)\\s*\\bhyphen\\b\\s*") to "-",
        Regex("(?i)\\s*\\bopen quote\\b\\s*") to " \"",
        Regex("(?i)\\s*\\bclose quote\\b\\s*") to "\" "
    )

    fun process(
        rawText: String,
        enableAutoPunctuation: Boolean,
        snippets: List<VoiceSnippet>
    ): String {
        var text = rawText.trim()
        if (text.isEmpty()) return ""

        // 1. Process custom voice snippets first
        for (snippet in snippets) {
            if (snippet.triggerPhrase.isNotBlank() && snippet.replacementText.isNotBlank()) {
                val pattern = Regex("(?i)\\b${Regex.escape(snippet.triggerPhrase.trim())}\\b")
                text = text.replace(pattern, snippet.replacementText)
            }
        }

        // 2. Process voice punctuation macros & regex cleanup if enabled
        if (enableAutoPunctuation) {
            for ((regex, replacement) in punctuationRules) {
                text = text.replace(regex, replacement)
            }

            // Collapse multiple spaces on the same line
            text = text.replace(Regex("[ \\t]{2,}"), " ")

            // Remove any space before punctuation: "word , " -> "word, "
            text = text.replace(Regex("\\s+([,.:;?!])"), "$1")

            // Ensure a space after comma/semicolon/question/exclamation when followed by a letter
            text = text.replace(Regex("([,;?!])([A-Za-z])"), "$1 $2")

            // Auto-capitalize first letter of sentences
            text = autoCapitalize(text.trim())

            // Ensure trailing sentence punctuation if none exists
            if (text.isNotEmpty() && text.last().isLetterOrDigit()) {
                text = "$text."
            }
        }

        return text.trim()
    }

    private fun autoCapitalize(text: String): String {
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
                // Only treat as sentence ending if at end of string or followed by whitespace
                if (i == chars.lastIndex || chars[i + 1].isWhitespace()) {
                    capitalizeNext = true
                }
            } else if (!c.isWhitespace()) {
                capitalizeNext = false
            }
        }
        return String(chars)
    }
}
