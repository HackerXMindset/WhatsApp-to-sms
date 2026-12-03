package io.github.hackerxmindset.bridge.format

import io.github.hackerxmindset.bridge.core.Chat

object SmsFormatter {
    private val phoneLike = Regex("^[+\\d][\\d\\s()+-]{6,}$")

    /** "Anna Visser" -> "Anna V.", "Jan van den Berg" -> "Jan v.d.B.", a number -> "...1234". */
    fun shortName(raw: String): String {
        val n = Gsm.clean(raw)
        if (phoneLike.matches(n)) return "..." + n.filter { it.isDigit() }.takeLast(4)
        val parts = n.split(" ").filter { it.isNotBlank() }
        if (parts.size <= 1) return n
        return parts[0] + " " + parts.drop(1).joinToString(".") { it.take(1) } + "."
    }

    private fun nameOf(raw: String, shorten: Boolean) =
        if (shorten) shortName(raw) else Gsm.clean(raw)

    /** "Mama: text" for a chat, "Family/Anna: text" for a group. */
    fun build(
        chat: Chat, sender: String, texts: List<String>, shorten: Boolean, maxChars: Int,
        tagLabel: String? = null, marker: String? = null,
    ): String {
        val body = texts.joinToString(" / ") { Gsm.clean(it).ifBlank { "[emoji]" } }
        val who = if (chat.isGroup) {
            val g = Gsm.clean(chat.title)
            val s = nameOf(sender, shorten)
            if (s.isBlank() || s == g) g else "$g/$s"
        } else {
            nameOf(chat.title, shorten)
        }
        val head = listOfNotNull(tagLabel, marker).joinToString(" ")
        val full = (if (head.isEmpty()) "" else "$head ") + "$who: $body"
        return if (full.length <= maxChars) full else full.take(maxChars - 3).trimEnd() + "..."
    }
}
