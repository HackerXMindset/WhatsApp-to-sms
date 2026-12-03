package io.github.hackerxmindset.bridge.capture

import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

data class ParsedMsg(val sender: String, val text: String, val time: Long)

data class Parsed(
    val chatId: String,
    val title: String,
    val isGroup: Boolean,
    val messages: List<ParsedMsg>,
    val reply: Pair<NotificationCompat.Action, RemoteInput>? = null,
    val mine: List<ParsedMsg> = emptyList(),
    val app: String = Apps.WHATSAPP,
)

/** Turns a WhatsApp notification into a chat plus its (other people's) messages. */
object NotificationParser {
    /** Why the last [parse] returned null; the pipeline logs the unexpected reasons. */
    @Volatile
    var lastReject: String = ""

    private val SKIP_CATEGORIES = setOf(
        Notification.CATEGORY_CALL, Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SERVICE, Notification.CATEGORY_STATUS,
    )
    private val countSuffix = Regex("\\s*\\(\\d+ (new )?messages?\\)\\s*$", RegexOption.IGNORE_CASE)
    private val junk = Regex(
        "^(\\d+ new messages?|(you have )?(a )?new messages?|checking for new messages.*)$",
        RegexOption.IGNORE_CASE,
    )

    /** WhatsApp's "Reply" action is the one that carries a free-text RemoteInput. */
    private fun findReply(n: Notification): Pair<NotificationCompat.Action, RemoteInput>? {
        for (i in 0 until NotificationCompat.getActionCount(n)) {
            val a = NotificationCompat.getAction(n, i) ?: continue
            val ri = a.remoteInputs?.firstOrNull { it.allowFreeFormInput } ?: continue
            return a to ri
        }
        return null
    }

    fun parse(sbn: StatusBarNotification): Parsed? {
        lastReject = ""
        val app = Apps.of(sbn.packageName) ?: run { lastReject = "unsupported app"; return null }
        val n = sbn.notification ?: run { lastReject = "no notification"; return null }
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) { lastReject = "summary"; return null }
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) { lastReject = "ongoing"; return null }
        if (n.category in SKIP_CATEGORIES) { lastReject = "category"; return null }

        val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        val extras = n.extras
        val rawTitle = (style?.conversationTitle ?: extras.getCharSequence(Notification.EXTRA_TITLE))
            ?.toString() ?: run { lastReject = "no title"; return null }
        val title = rawTitle.replace(countSuffix, "").trim()
        if (title.isEmpty()) { lastReject = "no title"; return null }

        val chatId = sbn.packageName + "|" + (n.shortcutId ?: ("t:" + title))
        val out = ArrayList<ParsedMsg>()
        val mineMsgs = ArrayList<ParsedMsg>()

        if (style != null) {
            val me = style.user
            val myName = me.name?.toString()
            for (m in style.messages) {
                val p = m.person
                val mine = p != null &&
                    ((p.key != null && p.key == me.key) || (p.name != null && p.name.toString() == myName))
                val text = m.text?.toString()?.trim().orEmpty()
                if (text.isEmpty() || junk.matches(text)) continue
                val t = if (m.timestamp > 0) m.timestamp else sbn.postTime
                if (mine) {
                    mineMsgs.add(ParsedMsg("me", text, t))
                    continue
                }
                out.add(ParsedMsg(p?.name?.toString() ?: title, text, t))
            }
        } else {
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (text.isEmpty() || junk.matches(text)) { lastReject = "no text"; return null }
            out.add(ParsedMsg(title, text, sbn.postTime))
        }
        if (out.isEmpty() && mineMsgs.isEmpty()) { lastReject = "no messages"; return null }
        return Parsed(
            chatId, title, style?.isGroupConversation == true,
            out.sortedBy { it.time }, findReply(n), mineMsgs, app,
        )
    }
}
