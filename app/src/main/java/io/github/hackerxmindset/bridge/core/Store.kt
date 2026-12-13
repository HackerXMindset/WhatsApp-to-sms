package io.github.hackerxmindset.bridge.core

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import io.github.hackerxmindset.bridge.capture.Apps
import io.github.hackerxmindset.bridge.shortcut.Shortcut
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Chat(
    val id: String,
    val title: String,
    val isGroup: Boolean,
    val enabled: Boolean,
    val block: String,
    val lastSeen: Long,
) {
    /** Which messenger this chat belongs to (the id starts with the package name). */
    val app: String get() = Apps.of(id.substringBefore('|')) ?: Apps.WHATSAPP
}

data class LogEntry(
    val id: Long,
    val time: Long,
    val chat: String,
    val result: String,
    val text: String,
)

/** All app state: settings, chat whitelist, per-chat watermarks, send log. */
object Store {
    private lateinit var sp: SharedPreferences
    private lateinit var wm: SharedPreferences

    /** Screens read this so they redraw whenever anything changes. */
    val version = mutableIntStateOf(0)

    fun init(ctx: Context) {
        if (::sp.isInitialized) return
        val app = ctx.applicationContext
        sp = app.getSharedPreferences("nb", Context.MODE_PRIVATE)
        wm = app.getSharedPreferences("nb_wm", Context.MODE_PRIVATE)
        // One-time: chats saved by the first version were all off; chats are now on by default.
        if (!sp.getBoolean("autoOn", false)) {
            try {
                val a = JSONArray(sp.getString("chats", "[]"))
                for (i in 0 until a.length()) a.getJSONObject(i).put("on", true)
                sp.edit().putString("chats", a.toString()).putBoolean("autoOn", true).apply()
            } catch (_: Exception) {
                sp.edit().putBoolean("autoOn", true).apply()
            }
        }
    }

    fun bump() {
        version.intValue++
    }

    /** True only while Android has really connected the notification listener to Bridge. */
    @Volatile
    var listenerConnected: Boolean = false
        private set

    fun setListener(up: Boolean) {
        listenerConnected = up
        bump()
    }

    // ---- settings ----

    var keypadNumber: String
        get() = sp.getString("number", "") ?: ""
        set(v) {
            sp.edit().putString("number", v.filter { it.isDigit() || it == '+' }).apply()
            bump()
        }

    var paused: Boolean
        get() = sp.getBoolean("paused", false)
        set(v) {
            sp.edit().putBoolean("paused", v).apply()
            bump()
        }

    var dailyCap: Int
        get() = sp.getInt("cap", 30)
        set(v) {
            sp.edit().putInt("cap", v.coerceIn(1, 500)).apply()
            bump()
        }

    var shortenNames: Boolean
        get() = sp.getBoolean("short", true)
        set(v) {
            sp.edit().putBoolean("short", v).apply()
            bump()
        }

    var longMessages: Boolean
        get() = sp.getBoolean("long", false)
        set(v) {
            sp.edit().putBoolean("long", v).apply()
            bump()
        }

    /** The restricted-settings guide pops up by itself once; after that only on request. */
    var guideSeen: Boolean
        get() = sp.getBoolean("guideSeen", false)
        set(v) {
            sp.edit().putBoolean("guideSeen", v).apply()
            bump()
        }

    /** Set once the person has sent the test message or skipped it. */
    var setupFinished: Boolean
        get() = sp.getBoolean("setupDone", false)
        set(v) {
            sp.edit().putBoolean("setupDone", v).apply()
            bump()
        }

    /** Text the keypad phone when a call was missed. Needs the call permissions. */
    var callMissed: Boolean
        get() = sp.getBoolean("callMissed", true)
        set(v) {
            sp.edit().putBoolean("callMissed", v).apply()
            bump()
        }

    /** Text the keypad phone as soon as a call starts ringing. */
    var callRing: Boolean
        get() = sp.getBoolean("callRing", false)
        set(v) {
            sp.edit().putBoolean("callRing", v).apply()
            bump()
        }

    /** Minutes after a missed call before a second text, if they have not called back. 0 = off. */
    var callRemindMin: Int
        get() = sp.getInt("callRemind", 0)
        set(v) {
            sp.edit().putInt("callRemind", v.coerceIn(0, 1440)).apply()
            bump()
        }

    var replyEnabled: Boolean
        get() = sp.getBoolean("reply", true)
        set(v) {
            sp.edit().putBoolean("reply", v).apply()
            bump()
        }

    var confirmReplies: Boolean
        get() = sp.getBoolean("confirm", true)
        set(v) {
            sp.edit().putBoolean("confirm", v).apply()
            bump()
        }

    /** How long a chat stays answerable after its last message, in minutes. */
    var replyWindowMin: Int
        get() = sp.getInt("window", 30)
        set(v) {
            sp.edit().putInt("window", v.coerceIn(1, 240)).apply()
            bump()
        }

    /** Optional: when set, every command from the keypad phone must start with it. */
    var pin: String
        get() = sp.getString("pin", "") ?: ""
        set(v) {
            sp.edit().putString("pin", v).apply()
            bump()
        }

    /** Whether a chat that appears for the first time starts switched on, per messenger. */
    fun newChatsOn(app: String): Boolean = sp.getBoolean("new_$app", true)

    fun setNewChatsOn(app: String, on: Boolean) {
        sp.edit().putBoolean("new_$app", on).apply()
        bump()
    }

    fun appOn(app: String): Boolean = sp.getBoolean("app_$app", true)

    fun setAppOn(app: String, on: Boolean) {
        sp.edit().putBoolean("app_$app", on).apply()
        bump()
    }

    // ---- key shortcuts (a code texted from the keypad phone) ----

    private val shortcutList: ArrayList<Shortcut> by lazy {
        val l = ArrayList<Shortcut>()
        val raw = sp.getString("shortcuts", null)
        if (raw == null) {
            l.add(Shortcut("find", Shortcut.FIND, "", ""))
            l.add(Shortcut("bat", Shortcut.BATTERY, "", ""))
            l.add(Shortcut("loc", Shortcut.LOCATION, "", ""))
        } else {
            try {
                val a = JSONArray(raw)
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    l.add(Shortcut(o.getString("code"), o.getString("type"), o.optString("pkg"), o.optString("param"), o.optString("secret"), o.optString("phrase"), o.optString("stop")))
                }
            } catch (_: Exception) {
            }
        }
        l
    }

    private fun saveShortcuts() {
        val a = JSONArray()
        shortcutList.forEach {
            a.put(JSONObject().put("code", it.code).put("type", it.type).put("pkg", it.pkg).put("param", it.param).put("secret", it.secret).put("phrase", it.phrase).put("stop", it.stopCode))
        }
        sp.edit().putString("shortcuts", a.toString()).apply()
    }

    @Synchronized
    fun shortcuts(): List<Shortcut> = shortcutList.toList()

    @Synchronized
    fun putShortcut(s: Shortcut) {
        shortcutList.removeAll { it.code.equals(s.code, true) }
        shortcutList.add(s)
        saveShortcuts()
        bump()
    }

    @Synchronized
    fun removeShortcut(code: String) {
        shortcutList.removeAll { it.code.equals(code, true) }
        saveShortcuts()
        bump()
    }

    // ---- daily SMS counter (a failed send still counts) ----

    @Synchronized
    fun sentToday(): Int =
        if (sp.getString("day", "") == LocalDate.now().toString()) sp.getInt("count", 0) else 0

    @Synchronized
    fun tryConsume(): Boolean {
        val n = sentToday()
        if (n >= dailyCap) return false
        sp.edit().putString("day", LocalDate.now().toString()).putInt("count", n + 1).apply()
        bump()
        return true
    }

    // ---- chats ----

    private val chatMap: LinkedHashMap<String, Chat> by lazy {
        val m = LinkedHashMap<String, Chat>()
        try {
            val a = JSONArray(sp.getString("chats", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                m[o.getString("id")] = Chat(
                    o.getString("id"), o.getString("title"), o.optBoolean("group"),
                    o.optBoolean("on"), o.optString("block"), o.optLong("seen"),
                )
            }
        } catch (_: Exception) {
        }
        m
    }

    private fun saveChats() {
        val a = JSONArray()
        chatMap.values.forEach {
            a.put(
                JSONObject().put("id", it.id).put("title", it.title).put("group", it.isGroup)
                    .put("on", it.enabled).put("block", it.block).put("seen", it.lastSeen)
            )
        }
        sp.edit().putString("chats", a.toString()).apply()
    }

    @Synchronized
    fun chats(): List<Chat> = chatMap.values.toList()

    /** Adds a chat (switched off) the first time it notifies, otherwise refreshes its title. */
    @Synchronized
    fun touchChat(id: String, title: String, group: Boolean, time: Long): Chat {
        val c = chatMap[id]?.copy(title = title, isGroup = group, lastSeen = time)
            ?: Chat(id, title, group, newChatsOn(Apps.of(id.substringBefore('|')) ?: Apps.WHATSAPP), "", time)
        chatMap[id] = c
        saveChats()
        bump()
        return c
    }

    @Synchronized
    fun setEnabled(id: String, on: Boolean) {
        chatMap[id]?.let {
            chatMap[id] = it.copy(enabled = on)
            saveChats()
            bump()
        }
    }

    @Synchronized
    fun setBlock(id: String, words: String) {
        chatMap[id]?.let {
            chatMap[id] = it.copy(block = words)
            saveChats()
            bump()
        }
    }

    // ---- watermark: newest message time already handled per chat ----

    fun watermark(id: String): Long = wm.getLong(id, -1L)

    fun setWatermark(id: String, t: Long) {
        wm.edit().putLong(id, t).apply()
    }

    // ---- log (last 200; text is kept only for SMS that were actually sent) ----

    private val logList: ArrayList<LogEntry> by lazy {
        val l = ArrayList<LogEntry>()
        try {
            val a = JSONArray(sp.getString("log", "[]"))
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                l.add(
                    LogEntry(
                        o.getLong("id"), o.getLong("t"), o.getString("chat"),
                        o.getString("res"), o.optString("text"),
                    )
                )
            }
        } catch (_: Exception) {
        }
        l
    }

    private fun saveLog() {
        val a = JSONArray()
        logList.forEach {
            a.put(
                JSONObject().put("id", it.id).put("t", it.time).put("chat", it.chat)
                    .put("res", it.result).put("text", it.text)
            )
        }
        sp.edit().putString("log", a.toString()).apply()
    }

    @Synchronized
    fun addLog(chat: String, result: String, text: String): Long {
        val id = sp.getLong("seq", 0L) + 1
        sp.edit().putLong("seq", id).apply()
        logList.add(0, LogEntry(id, System.currentTimeMillis(), chat, result, text))
        while (logList.size > 200) logList.removeAt(logList.size - 1)
        saveLog()
        bump()
        return id
    }

    @Synchronized
    fun updateLog(id: Long, result: String) {
        val i = logList.indexOfFirst { it.id == id }
        if (i < 0) return
        val cur = logList[i]
        if (result == "sent" && cur.result != "sending") return // never overwrite a failure
        logList[i] = cur.copy(result = result)
        saveLog()
        bump()
    }

    @Synchronized
    fun log(): List<LogEntry> = logList.toList()

    @Synchronized
    fun clearLog() {
        logList.clear()
        saveLog()
        bump()
    }
}
