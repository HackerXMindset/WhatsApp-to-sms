package io.github.hackerxmindset.bridge.calls

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.CallLog
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.format.Gsm
import io.github.hackerxmindset.bridge.send.Sender
import io.github.hackerxmindset.bridge.util.PhoneNumbers
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Texts once more about a missed call, after the delay set in Settings, unless you called back. */
object CallReminder {
    fun schedule(ctx: Context, who: String, number: String?, at: Long) {
        val mins = Store.callRemindMin
        if (mins <= 0) return
        val i = Intent(ctx, CallReminderReceiver::class.java)
            .putExtra("who", who).putExtra("number", number).putExtra("at", at)
        val pi = PendingIntent.getBroadcast(
            ctx, (at % Int.MAX_VALUE).toInt(), i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        // Not an exact alarm, so no special permission; in deep sleep it can come a few minutes late.
        ctx.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + mins * 60_000L, pi)
    }
}

class CallReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        val who = intent.getStringExtra("who") ?: return
        val number = intent.getStringExtra("number")
        val at = intent.getLongExtra("at", 0L)
        if (Store.callRemindMin <= 0 || !Store.callMissed) return // switched off in the meantime
        if (number != null && calledBack(context, number, at)) return
        val clock = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
        Sender.call(context.applicationContext, who, Gsm.clean("Reminder: missed call from $who at $clock").take(160))
    }

    /** True if the call log shows you called that number, or spoke to it, since the missed call. */
    private fun calledBack(ctx: Context, number: String, since: Long): Boolean = try {
        ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.TYPE),
            "${CallLog.Calls.DATE} > ?", arrayOf(since.toString()), null,
        )?.use { c ->
            var found = false
            while (c.moveToNext()) {
                val t = c.getInt(1)
                if ((t == CallLog.Calls.OUTGOING_TYPE || t == CallLog.Calls.INCOMING_TYPE) &&
                    PhoneNumbers.same(number, c.getString(0) ?: "")
                ) {
                    found = true
                    break
                }
            }
            found
        } ?: false
    } catch (_: SecurityException) {
        false
    }
}
