package dev.nokiabridge.shortcut

/** A code texted from the Nokia, and what Bridge does when it arrives. */
data class Shortcut(val code: String, val type: String, val pkg: String, val param: String) {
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

        fun usesApp(type: String) = type in setOf(MEDIA, BUTTON, OPEN, BROADCAST)
        fun requiresApp(type: String) = type in setOf(MEDIA, BUTTON, OPEN)
    }
}
