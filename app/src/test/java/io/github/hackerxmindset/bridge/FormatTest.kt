package io.github.hackerxmindset.bridge

import io.github.hackerxmindset.bridge.core.Chat
import io.github.hackerxmindset.bridge.format.Gsm
import io.github.hackerxmindset.bridge.format.SmsFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
    private val one = Chat("a", "Mama", false, true, "", 0)
    private val group = Chat("g", "Family", true, true, "", 0)

    @Test
    fun cleansAccentsQuotesAndEmoji() {
        assertEquals("Cafe \"hi\"", Gsm.clean("Caf\u00E9 \u201Chi\u201D \uD83D\uDE02"))
    }

    @Test
    fun shortensNames() {
        assertEquals("Anna V.", SmsFormatter.shortName("Anna Visser"))
        assertEquals("Jan v.d.B.", SmsFormatter.shortName("Jan van den Berg"))
        assertEquals("...5678", SmsFormatter.shortName("+31 6 1234 5678"))
    }

    @Test
    fun formatsChatAndMergesRun() {
        val s = SmsFormatter.build(one, "Mama", listOf("are you coming?", "call me"), true, 160)
        assertEquals("Mama: are you coming? / call me", s)
    }

    @Test
    fun formatsGroup() {
        val s = SmsFormatter.build(group, "Anna Visser", listOf("dinner at six?"), true, 160)
        assertEquals("Family/Anna V.: dinner at six?", s)
    }

    @Test
    fun truncatesToOneSms() {
        val s = SmsFormatter.build(one, "Mama", listOf("x".repeat(300)), true, 160)
        assertTrue(s.length <= 160)
        assertTrue(s.endsWith("..."))
    }

    @Test
    fun putsTagInFront() {
        assertEquals("2 Mama: hi", SmsFormatter.build(one, "Mama", listOf("hi"), true, 160, "2"))
        assertEquals("- Mama: hi", SmsFormatter.build(one, "Mama", listOf("hi"), true, 160, "-"))
    }

    @Test
    fun marksTelegram() {
        assertEquals("2 TG Mama: hi", SmsFormatter.build(one, "Mama", listOf("hi"), true, 160, "2", "TG"))
    }

    @Test
    fun emojiOnlyBecomesPlaceholder() {
        assertEquals("Mama: [emoji]", SmsFormatter.build(one, "Mama", listOf("\uD83D\uDE02"), true, 160))
    }
}
