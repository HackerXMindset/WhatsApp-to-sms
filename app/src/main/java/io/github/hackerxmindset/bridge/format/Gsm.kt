package io.github.hackerxmindset.bridge.format

import java.text.Normalizer

/** Reduces text to plain GSM characters so one SMS holds 160 characters, not 70. */
object Gsm {
    private val swap = mapOf(
        '\u2018' to '\'', '\u2019' to '\'', '\u201C' to '"', '\u201D' to '"',
        '\u2013' to '-', '\u2014' to '-', '`' to '\'', '[' to '(', ']' to ')',
        '{' to '(', '}' to ')', '~' to '-', '^' to ' ', '\\' to '/', '|' to '/',
    )

    fun clean(s: String): String {
        val t = s.replace("\u2026", "...").replace("\u20AC", "EUR").replace("\u00DF", "ss")
            .replace("\u00E6", "ae").replace("\u00C6", "AE").replace("\u00F8", "o")
            .replace("\u00D8", "O").replace("\u0111", "d")
        val sb = StringBuilder()
        for (c in Normalizer.normalize(t, Normalizer.Form.NFD)) {
            val m = swap[c] ?: c
            when {
                m in ' '..'~' -> sb.append(m)
                m == '\n' || m == '\r' || m == '\t' || m == '\u00A0' -> sb.append(' ')
                // accents, emoji and anything else are dropped
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
