package io.github.hackerxmindset.bridge.reply

sealed class Cmd {
    data class Reply(val tag: Int?, val text: String) : Cmd()
    data object ListChats : Cmd()
    data object Pause : Cmd()
    data object Resume : Cmd()
    data object Help : Cmd()
    data class Key(val code: String, val rest: String) : Cmd()
    data object Unknown : Cmd()
}

object CommandParser {
    /** Returns null when a PIN is set and missing or wrong: the SMS is ignored without any answer. */
    fun parse(raw: String, pin: String, liveTags: Set<Int>, shortcutCodes: Set<String> = emptySet()): Cmd? {
        var s = raw.trim()
        if (pin.isNotBlank()) {
            if (!s.startsWith(pin) || (s.length > pin.length && !s[pin.length].isWhitespace())) return null
            s = s.substring(pin.length).trim()
        }
        val word = s.substringBefore(' ').lowercase()
        val rest = s.substringAfter(' ', "").trim()
        return when (word) {
            "r" -> reply(rest, liveTags)
            "list" -> Cmd.ListChats
            "pause" -> Cmd.Pause
            "resume" -> Cmd.Resume
            "help" -> Cmd.Help
            else -> if (word in shortcutCodes) Cmd.Key(word, rest) else Cmd.Unknown
        }
    }

    /** "r 2 text" goes to chat 2 when chat 2 is live, otherwise the whole rest is text for the latest chat. */
    private fun reply(rest: String, live: Set<Int>): Cmd {
        if (rest.isEmpty()) return Cmd.Unknown
        val n = rest.substringBefore(' ').toIntOrNull()
        if (n != null && n in 1..9 && n in live) {
            val text = rest.substringAfter(' ', "").trim()
            return if (text.isEmpty()) Cmd.Unknown else Cmd.Reply(n, text)
        }
        return Cmd.Reply(null, rest)
    }
}
