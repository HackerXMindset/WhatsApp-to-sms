package dev.nokiabridge.reply

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import dev.nokiabridge.core.Store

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

    /** Only chats whose message was actually texted to the Nokia can be answered. */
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
