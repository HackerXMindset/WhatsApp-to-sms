package io.github.hackerxmindset.bridge

import io.github.hackerxmindset.bridge.reply.Cmd
import io.github.hackerxmindset.bridge.reply.CommandParser
import io.github.hackerxmindset.bridge.util.PhoneNumbers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandTest {
    private val live = setOf(1, 2)

    @Test
    fun replyToLatest() {
        assertEquals(Cmd.Reply(null, "hello there"), CommandParser.parse("r hello there", "", live))
    }

    @Test
    fun replyToTagKeepsCaseOfText() {
        assertEquals(Cmd.Reply(2, "On my way"), CommandParser.parse("R 2 On my way", "", live))
    }

    @Test
    fun deadTagNumberIsJustText() {
        assertEquals(Cmd.Reply(null, "5 pm ok"), CommandParser.parse("r 5 pm ok", "", live))
    }

    @Test
    fun pinIsRequiredWhenSet() {
        assertNull(CommandParser.parse("r hi", "1234", live))
        assertNull(CommandParser.parse("12345 r hi", "1234", live))
        assertEquals(Cmd.Reply(null, "hi"), CommandParser.parse("1234 r hi", "1234", live))
    }

    @Test
    fun simpleCommands() {
        assertEquals(Cmd.ListChats, CommandParser.parse("List", "", live))
        assertEquals(Cmd.Pause, CommandParser.parse("pause", "", live))
        assertEquals(Cmd.Resume, CommandParser.parse("resume", "", live))
        assertEquals(Cmd.Help, CommandParser.parse("help", "", live))
        assertEquals(Cmd.Unknown, CommandParser.parse("hello", "", live))
        assertEquals(Cmd.Unknown, CommandParser.parse("r", "", live))
    }

    @Test
    fun knownCodeBecomesKeyCommand() {
        assertEquals(Cmd.Key("5", "now"), CommandParser.parse("5 now", "", live, setOf("5")))
        assertEquals(Cmd.Key("find", ""), CommandParser.parse("Find", "", live, setOf("find")))
        assertEquals(Cmd.Unknown, CommandParser.parse("find", "", live))
        assertEquals(Cmd.ListChats, CommandParser.parse("list", "", live, setOf("list")))
    }

    @Test
    fun numbersMatchOnLastNineDigits() {
        assertTrue(PhoneNumbers.same("+31612345678", "0612345678"))
        assertFalse(PhoneNumbers.same("+31612345678", "0612345679"))
        assertFalse(PhoneNumbers.same("Bank", "0612345678"))
    }
}
