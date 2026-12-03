package io.github.hackerxmindset.bridge.capture

import android.app.Notification
import android.service.notification.StatusBarNotification
import io.github.hackerxmindset.bridge.core.Store

/**
 * Puts a line in the Log whenever Bridge sees something it does not forward and the reason is not routine,
 * so "why didn't it read that message?" can be answered from the app. Each case is logged once per app start.
 */
object Diagnostics {
    private val seen = HashSet<String>()
    private val routine = setOf("summary", "ongoing", "category")

    @Synchronized
    fun rejected(sbn: StatusBarNotification, reason: String) {
        val pkg = sbn.packageName
        val n = sbn.notification ?: return
        if (reason == "unsupported app") {
            // Only chat-like notifications from other apps are worth a line. This also shows the
            // package name of a Telegram or WhatsApp copy that Bridge does not know yet.
            val template = n.extras.getCharSequence(Notification.EXTRA_TEMPLATE)?.toString().orEmpty()
            val chatLike = n.category == Notification.CATEGORY_MESSAGE || template.endsWith("MessagingStyle")
            if (!chatLike || pkg == "android") return
            if (seen.add("u|$pkg")) Store.addLog(pkg, "other app, not forwarded", "")
        } else if (reason !in routine) {
            if (seen.add("$pkg|$reason")) Store.addLog(Apps.of(pkg) ?: pkg, "ignored: $reason", "")
        }
    }
}
