package io.github.hackerxmindset.bridge.reply

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import io.github.hackerxmindset.bridge.capture.ParsedMsg
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.format.Gsm
import io.github.hackerxmindset.bridge.send.Sender

class ReplyHandle(
    val chatId: String,
    val title: String,
    val action: NotificationCompat.Action,
    val input: RemoteInput,
    val key: String,
    val postTime: Long,
    val tag: Int,
    var expires: Long,
    var lastForward: Long,
)

/** Keeps each chat's live WhatsApp "Reply" action under a short number (1 to 9). Memory only. */
object ReplyStore {
    private val map = LinkedHashMap<String, ReplyHandle>() // chatId -> handle
    private val replyTimes = ArrayList<Long>()

    private fun purge(now: Long) {
        map.values.removeAll { it.expires < now }
    }

    /** Called on every notification of an enabled chat: refreshes the action and the window. */
    @Synchronized
    fun put(
        chatId: String, title: String, action: NotificationCompat.Action,
        input: RemoteInput, key: String, postTime: Long,
    ) {
        val now = System.currentTimeMillis()
        purge(now)
        val old = map[chatId]
        val tag = old?.tag ?: freeTag()
        map[chatId] = ReplyHandle(
            chatId, title, action, input, key, postTime, tag,
            now + Store.replyWindowMin * 60_000L, old?.lastForward ?: 0L,
        )
    }

    private fun freeTag(): Int {
        val used = map.values.map { it.tag }.toSet()
        (1..9).firstOrNull { it !in used }?.let { return it }
        val victim = map.values.minByOrNull { it.lastForward } ?: return 1
        map.remove(victim.chatId)
        return victim.tag
    }

    @Synchronized
    fun tagOf(chatId: String): Int? {
        purge(System.currentTimeMillis())
        return map[chatId]?.tag
    }

    @Synchronized
    fun markForwarded(chatId: String) {
        map[chatId]?.lastForward = System.currentTimeMillis()
    }

    /** Only chats whose message was actually texted to the keypad phone can be answered. */
    @Synchronized
    fun all(): List<ReplyHandle> {
        purge(System.currentTimeMillis())
        return map.values.filter { it.lastForward > 0 }.sortedBy { it.tag }
    }

    @Synchronized
    fun liveTags(): Set<Int> = all().map { it.tag }.toSet()

    @Synchronized
    fun byTag(tag: Int): ReplyHandle? = all().firstOrNull { it.tag == tag }

    @Synchronized
    fun latest(): ReplyHandle? = all().maxByOrNull { it.lastForward }

    /** The notification was dismissed or opened: its reply action is no longer trusted. */
    @Synchronized
    fun remove(key: String, removedPostTime: Long) {
        map.values.removeAll { it.key == key && it.postTime <= removedPostTime }
    }

    @Synchronized
    fun drop(chatId: String) {
        map.remove(chatId)
    }

    /** At most 30 replies an hour, so a stuck loop cannot flood a chat. */
    @Synchronized
    fun allowRate(): Boolean {
        val now = System.currentTimeMillis()
        replyTimes.removeAll { it < now - 3_600_000L }
        if (replyTimes.size >= 30) return false
        replyTimes.add(now)
        return true
    }

    // ---- did WhatsApp really send it? Bridge can only know by watching for WhatsApp's reaction ----

    private class Awaiting(
        val text: String, val firedAt: Long, val title: String, val logId: Long,
        val key: String, val ctx: Context,
    )

    private val awaiting = HashMap<String, Awaiting>()

    @Synchronized
    fun expectEcho(ctx: Context, h: ReplyHandle, text: String, logId: Long) {
        val a = Awaiting(text, System.currentTimeMillis(), h.title, logId, h.key, ctx.applicationContext)
        awaiting[h.chatId] = a
        Handler(Looper.getMainLooper()).postDelayed({ finish(h.chatId, a, 0) }, 12_000L)
    }

    /** Strong sign: WhatsApp put our own text into the chat's notification. */
    @Synchronized
    fun sawOwnMessages(chatId: String, mine: List<ParsedMsg>) {
        val a = awaiting[chatId] ?: return
        if (mine.any { it.time >= a.firedAt - 3000 && it.text.trim() == a.text.trim() }) finish(chatId, a, 2)
    }

    /** Weak sign: the chat's notification vanished right after the reply. */
    @Synchronized
    fun sawRemoval(key: String) {
        val e = awaiting.entries.firstOrNull { it.value.key == key } ?: return
        finish(e.key, e.value, 1)
    }

    @Synchronized
    private fun finish(chatId: String, a: Awaiting?, level: Int) {
        if (a == null || awaiting[chatId] !== a) return // already settled
        awaiting.remove(chatId)
        val who = Gsm.clean(a.title)
        when (level) {
            2 -> {
                Store.updateLog(a.logId, "reply confirmed: WhatsApp shows it")
                if (Store.confirmReplies) Sender.notice(a.ctx, "sent to $who")
            }
            1 -> {
                Store.updateLog(a.logId, "reply probably sent: WhatsApp cleared the chat")
                if (Store.confirmReplies) Sender.notice(a.ctx, "probably sent to $who")
            }
            else -> {
                Store.updateLog(a.logId, "no sign that WhatsApp sent it")
                Sender.notice(a.ctx, "not sure it reached $who, check WhatsApp")
            }
        }
    }

    /** Types [text] into WhatsApp's reply box and presses send. True if WhatsApp accepted the intent. */
    fun fire(ctx: Context, h: ReplyHandle, text: String): Boolean {
        return try {
            val pi = h.action.actionIntent ?: return false
            val intent = Intent()
            val results = Bundle().apply { putCharSequence(h.input.resultKey, text) }
            RemoteInput.addResultsToIntent(arrayOf(h.input), intent, results)
            pi.send(ctx, 0, intent)
            true
        } catch (t: Throwable) {
            false
        }
    }
}
