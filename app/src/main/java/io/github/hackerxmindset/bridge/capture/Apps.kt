package io.github.hackerxmindset.bridge.capture

/** The messengers Bridge listens to, by Android package name. */
object Apps {
    const val WHATSAPP = "WhatsApp"
    const val TELEGRAM = "Telegram"

    private val whatsapp = setOf("com.whatsapp", "com.whatsapp.w4b")
    private val telegram = setOf(
        "org.telegram.messenger",       // Google Play
        "org.telegram.messenger.web",   // installed from telegram.org
        "org.telegram.messenger.beta",
        "org.thunderdog.challegram",    // Telegram X
    )

    fun of(pkg: String): String? = when (pkg) {
        in whatsapp -> WHATSAPP
        in telegram -> TELEGRAM
        else -> null
    }
}
