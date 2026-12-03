package io.github.hackerxmindset.bridge.util

object PhoneNumbers {
    /** True when both numbers end in the same 9 digits, so +31 6... and 06... match. */
    fun same(a: String, b: String): Boolean {
        val x = a.filter(Char::isDigit)
        val y = b.filter(Char::isDigit)
        if (x.length < 6 || y.length < 6) return false
        return x.takeLast(9) == y.takeLast(9)
    }
}
