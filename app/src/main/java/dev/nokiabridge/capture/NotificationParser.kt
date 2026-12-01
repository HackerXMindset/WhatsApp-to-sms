package dev.nokiabridge.capture

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

data class ParsedMsg(val sender: String, val text: String, val time: Long)

data class Parsed(
    val chatId: String,
    val title: String,
    val isGroup: Boolean,
    val messages: List<ParsedMsg>,
)

/** Turns a WhatsApp notification into a chat plus its (other people's) messages. */
object NotificationParser {
    private val PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")
    private val SKIP_CATEGORIES = setOf(
        Notification.CATEGORY_CALL, Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE, Notification.CATEGORY_STATUS,
    )
    private val countSuffix = Regex("\\s*\\(\\d+ (new )?messages?\\)\\s*$", RegexOption.IGNORE_CASE)
    private val junk = Regex(
        "^(\\d+ new messages?|new messages?|checking for new messages.*)$",
        RegexOption.IGNORE_CASE,
    )

    fun parse(sbn: StatusBarNotification): Parsed? {
        if (sbn.packageName !in PACKAGES) return null
        val n = sbn.notification ?: return null
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return null
        if (n.category in SKIP_CATEGORIES) return null

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        val extras = n.extras
        val rawTitle = (style?.conversationTitle ?: extras.getCharSequence(Notification.EXTRA_TITLE))
            ?.toString() ?: return null
        val title = rawTitle.replace(countSuffix, "").trim()
        if (title.isEmpty()) return null

        val chatId = sbn.packageName + "|" + (n.shortcutId ?: ("t:" + title))
        val out = ArrayList<ParsedMsg>()

        if (style != null) {
            val me = style.user
            val myName = me.name?.toString()
            for (m in style.messages) {
                val p = m.person
                val mine = p != null &&
                    ((p.key != null && p.key == me.key) || (p.name != null && p.name.toString() == myName))
                if (mine) continue
                val text = m.text?.toString()?.trim().orEmpty()
                if (text.isEmpty() || junk.matches(text)) continue
                val t = if (m.timestamp > 0) m.timestamp else sbn.postTime
                out.add(ParsedMsg(p?.name?.toString() ?: title, text, t))
            }
        } else {
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (text.isEmpty() || junk.matches(text)) return null
            out.add(ParsedMsg(title, text, sbn.postTime))
        }
        if (out.isEmpty()) return null
        return Parsed(chatId, title, style?.isGroupConversation == true, out.sortedBy { it.time })
    }
}
