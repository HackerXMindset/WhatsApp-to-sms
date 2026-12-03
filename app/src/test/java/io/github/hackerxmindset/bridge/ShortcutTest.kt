package io.github.hackerxmindset.bridge

import io.github.hackerxmindset.bridge.shortcut.Shortcut
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutTest {
    @Test
    fun findSettingsRoundTrip() {
        val p = Shortcut.findParam(300, 12, "content://media/x|y")
        assertEquals(300, Shortcut.findSeconds(p))
        assertEquals(12, Shortcut.findBoost(p))
        assertEquals("content://media/x|y", Shortcut.findSound(p))
    }

    @Test
    fun emptySoundStillReadsBoost() {
        val p = Shortcut.findParam(0, 18, "")
        assertEquals(0, Shortcut.findSeconds(p))
        assertEquals(18, Shortcut.findBoost(p))
        assertEquals("", Shortcut.findSound(p))
    }

    @Test
    fun oldSavedFormatStillWorks() {
        assertEquals(60, Shortcut.findSeconds("60|content://a|b"))
        assertEquals(Shortcut.DEFAULT_BOOST, Shortcut.findBoost("60|content://a|b"))
        assertEquals("content://a|b", Shortcut.findSound("60|content://a|b"))
    }

    @Test
    fun phrasesCompareWithoutCaseOrExtraSpaces() {
        assertEquals("where is my phone", Shortcut.normalizePhrase("  Where   IS my\tphone "))
    }

    @Test
    fun emptyParamMeansUntilOpenedAndLoudest() {
        assertEquals(0, Shortcut.findSeconds(""))
        assertEquals(Shortcut.DEFAULT_BOOST, Shortcut.findBoost(""))
        assertEquals("", Shortcut.findSound(""))
    }
}
