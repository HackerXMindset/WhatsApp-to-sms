package io.github.hackerxmindset.bridge.reply

import android.content.Context
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.format.Gsm
import io.github.hackerxmindset.bridge.send.Sender
import io.github.hackerxmindset.bridge.shortcut.Shortcut
import io.github.hackerxmindset.bridge.shortcut.ShortcutRunner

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

    /**
     * True when [body] is exactly the secret phrase of a shortcut. It then runs, whoever sent it.
     * The answer goes to the keypad phone only, with the sender's number, so a use of the phrase never goes unseen.
     * Texts that do not match are not logged.
     */
    fun phrase(ctx: Context, body: String, from: String): Boolean {
        val said = Shortcut.normalizePhrase(body)
        val s = Store.shortcuts().firstOrNull {
            it.phrase.isNotEmpty() && Shortcut.normalizePhrase(it.phrase) == said
        } ?: return false
        Store.addLog("Phrase ${s.code}", "from $from", "")
        val answer = ShortcutRunner.run(ctx, s, "")
        Sender.notice(ctx, (answer ?: "${s.code} started") + " (phrase from $from)")
        return true
    }

    private fun key(ctx: Context, c: Cmd.Key): String? {
        val s = Store.shortcuts().firstOrNull { it.code.equals(c.code, true) } ?: return "unknown. send help"
        var rest = c.rest
        if (s.secret.isNotEmpty()) {
            if (!rest.substringBefore(' ').equals(s.secret, true)) {
                Store.addLog("Key ${s.code}", "wrong key", "")
                return null // no answer, so a stranger learns nothing
            }
            rest = rest.substringAfter(' ', "").trim()
        }
        return ShortcutRunner.run(ctx, s, rest)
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
