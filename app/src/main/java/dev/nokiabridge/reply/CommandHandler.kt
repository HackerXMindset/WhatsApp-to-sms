package dev.nokiabridge.reply

import android.content.Context
import dev.nokiabridge.core.Store
import dev.nokiabridge.format.Gsm
import dev.nokiabridge.send.Sender
import dev.nokiabridge.shortcut.ShortcutRunner

object CommandHandler {
    fun handle(ctx: Context, body: String) {
        val codes = Store.shortcuts().map { it.code.lowercase() }.toSet()
        val cmd = CommandParser.parse(body, Store.pin, ReplyStore.liveTags(), codes) ?: return
        val answer: String? = when (cmd) {
            is Cmd.Reply -> reply(ctx, cmd)
            Cmd.ListChats -> {
                val live = ReplyStore.all()
                if (live.isEmpty()) "no chats to reply to"
                else live.joinToString(" / ") { "${it.tag} ${Gsm.clean(it.title)}" }
            }
            Cmd.Pause -> { Store.paused = true; "paused" }
            Cmd.Resume -> { Store.paused = false; "resumed" }
            Cmd.Help -> "r hi = reply to latest. r 2 hi = reply to chat 2. list, pause, resume."
            is Cmd.Key -> key(ctx, cmd)
            Cmd.Unknown -> "unknown. send help"
        }
        if (answer != null) Sender.notice(ctx, answer)
    }

    private fun key(ctx: Context, c: Cmd.Key): String? {
        val s = Store.shortcuts().firstOrNull { it.code.equals(c.code, true) } ?: return "unknown. send help"
        return ShortcutRunner.run(ctx, s, c.rest)
    }

    /** Returns the SMS to send back, or null when all went well and confirmations are off. */
    private fun reply(ctx: Context, c: Cmd.Reply): String? {
        if (!Store.replyEnabled) return "replies are off"
        if (!ReplyStore.allowRate()) return "too many replies, wait a while"
        val h = (if (c.tag != null) ReplyStore.byTag(c.tag) else ReplyStore.latest())
            ?: return if (c.tag != null) "chat ${c.tag} expired, open WhatsApp" else "nothing to reply to"
        if (!ReplyStore.fire(ctx, h, c.text)) {
            ReplyStore.drop(h.chatId)
            Store.addLog(h.title, "reply failed", "")
            return "can't reply to ${h.tag}, open WhatsApp"
        }
        val logId = Store.addLog(h.title, "handed to WhatsApp, waiting", c.text)
        ReplyStore.expectEcho(ctx, h, c.text, logId)
        return null // answered once WhatsApp reacts, or after 12 seconds
    }
}
