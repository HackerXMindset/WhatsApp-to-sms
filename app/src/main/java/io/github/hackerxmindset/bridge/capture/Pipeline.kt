package io.github.hackerxmindset.bridge.capture

import android.content.Context
import android.service.notification.StatusBarNotification
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.format.SmsFormatter
import io.github.hackerxmindset.bridge.reply.ReplyStore
import io.github.hackerxmindset.bridge.send.Sender

/**
 * notification -> parse -> keep reply action -> new messages only (watermark) -> chat on?
 * -> pause/number -> block words -> daily cap -> format with tag -> send
 */
object Pipeline {
    fun handle(ctx: Context, sbn: StatusBarNotification) {
        Store.init(ctx)
        val p = NotificationParser.parse(sbn)
        if (p == null) {
            Diagnostics.rejected(sbn, NotificationParser.lastReject)
            return
        }
        ReplyStore.sawOwnMessages(p.chatId, p.mine)
        val chat = Store.touchChat(p.chatId, p.title, p.isGroup, sbn.postTime)

        // Refresh the chat's reply action on every update, even when there is nothing new to send.
        val reply = p.reply
        if (chat.enabled && Store.appOn(p.app) && Store.replyEnabled && reply != null) {
            ReplyStore.put(chat.id, chat.title, reply.first, reply.second, sbn.key, sbn.postTime)
        }

        // WhatsApp re-posts the whole message list on every update: keep only what is new.
        val last = Store.watermark(p.chatId)
        val fresh = if (last < 0) p.messages.takeLast(1) else p.messages.filter { it.time > last }
        if (fresh.isEmpty()) return
        Store.setWatermark(p.chatId, fresh.maxOf { it.time })

        if (!chat.enabled || !Store.appOn(p.app)) return // switched off: nothing is logged or stored

        val stop = when {
            Store.paused -> "paused"
            Store.keypadNumber.isBlank() -> "no keypad phone number set"
            else -> null
        }

        // One SMS per run of consecutive messages from the same sender.
        val runs = ArrayList<Pair<String, MutableList<String>>>()
        for (m in fresh) {
            if (runs.isNotEmpty() && runs.last().first == m.sender) runs.last().second.add(m.text)
            else runs.add(m.sender to mutableListOf(m.text))
        }

        val words = chat.block.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        for ((sender, texts) in runs) {
            if (stop != null) {
                Store.addLog(chat.title, stop, "")
                continue
            }
            val kept = texts.filter { t -> words.none { t.lowercase().contains(it) } }
            if (kept.isEmpty()) {
                Store.addLog(chat.title, "filtered", "")
                continue
            }
            if (!Store.tryConsume()) {
                Store.addLog(chat.title, "daily cap reached", "")
                continue
            }
            // "2" = answer with "r 2 ..."; "-" = this chat cannot be answered from the keypad phone.
            val label = if (!Store.replyEnabled) null else (ReplyStore.tagOf(chat.id)?.toString() ?: "-")
            val body = SmsFormatter.build(
                chat, sender, kept, Store.shortenNames, if (Store.longMessages) 459 else 160, label,
                if (p.app == Apps.TELEGRAM) "TG" else null,
            )
            val id = Store.addLog(chat.title, "sending", body)
            Sender.send(ctx, body, id)
            ReplyStore.markForwarded(chat.id)
        }
    }
}
