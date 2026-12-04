package io.github.hackerxmindset.bridge.shortcut

/** A code texted from the keypad phone, and what Bridge does when it arrives. */
data class Shortcut(
    val code: String, val type: String, val pkg: String, val param: String,
    /** Optional key only the owner knows: the SMS must then read "<code> <key>". */
    val secret: String = "",
    /** Optional secret phrase: texted exactly like this from ANY number, it runs the action. */
    val phrase: String = "",
    /** Find my phone only: while it rings, opening Bridge asks for this code. Empty = opening Bridge stops it. */
    val stopCode: String = "",
) {
    companion object {
        const val FIND = "find"
        const val BATTERY = "battery"
        const val LOCATION = "location"
        const val MEDIA = "media"         // param: toggle, play, pause, next, previous
        const val BUTTON = "button"       // param: text of the notification button
        const val BROADCAST = "broadcast" // pkg optional: only send to this app
        const val OPEN = "open"

        val TYPES = listOf(FIND, BATTERY, LOCATION, MEDIA, BUTTON, BROADCAST, OPEN)
        val MEDIA_ACTIONS = listOf("toggle", "play", "pause", "next", "previous")

        /** Words that already mean something to Bridge. */
        val RESERVED = setOf("r", "list", "pause", "resume", "help")

        fun label(type: String) = when (type) {
            FIND -> "Find my phone (rings loudly)"
            BATTERY -> "Battery level"
            LOCATION -> "Location"
            MEDIA -> "Control a music app"
            BUTTON -> "Press a button on an app's notification"
            BROADCAST -> "Signal for Tasker or MacroDroid"
            OPEN -> "Open an app"
            else -> type
        }

        /** Extra loudness for find my phone, in dB. The default is the strongest choice. */
        const val DEFAULT_BOOST = 18

        /**
         * Find my phone keeps "<seconds>|<boost dB>|<sound uri>" in param. 0 seconds = until Bridge is opened.
         * Older saved values "<seconds>|<sound uri>" are still understood.
         */
        fun findSeconds(param: String): Int = param.substringBefore('|').toIntOrNull() ?: 0

        private fun afterSeconds(param: String) = param.substringAfter('|', "")

        private fun hasBoost(rest: String) = rest.contains('|') && rest.substringBefore('|').toIntOrNull() != null

        fun findBoost(param: String): Int {
            val rest = afterSeconds(param)
            return if (hasBoost(rest)) rest.substringBefore('|').toInt() else DEFAULT_BOOST
        }

        fun findSound(param: String): String {
            val rest = afterSeconds(param)
            return if (hasBoost(rest)) rest.substringAfter('|') else rest
        }

        fun findParam(seconds: Int, boostDb: Int, sound: String) = "$seconds|$boostDb|$sound"

        /** Lowercase, trimmed, single spaces: what a phrase is compared by. */
        fun normalizePhrase(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")

        fun usesApp(type: String) = type in setOf(MEDIA, BUTTON, OPEN, BROADCAST)
        fun requiresApp(type: String) = type in setOf(MEDIA, BUTTON, OPEN)
    }
}
