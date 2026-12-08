package io.github.hackerxmindset.bridge.send

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import io.github.hackerxmindset.bridge.core.Store

object Sender {

    @Suppress("DEPRECATION")
    private fun manager(ctx: Context): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java)
        else SmsManager.getDefault()

    private fun sentIntent(ctx: Context, logId: Long): PendingIntent {
        val i = Intent(ctx, SmsSentReceiver::class.java).putExtra("id", logId)
        return PendingIntent.getBroadcast(
            ctx, (logId and 0x7fffffff).toInt(), i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Sends [text] to the keypad phone; the log row is updated when the radio reports back. */
    fun send(ctx: Context, text: String, logId: Long) {
        if (ctx.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Store.updateLog(logId, "failed: no SMS permission")
            return
        }
        try {
            val sm = manager(ctx)
            val parts = sm.divideMessage(text)
            val to = Store.keypadNumber
            if (parts.size > 1) {
                val intents = ArrayList<PendingIntent>(parts.map { sentIntent(ctx, logId) })
                sm.sendMultipartTextMessage(to, null, parts, intents, null)
            } else {
                sm.sendTextMessage(to, null, text, sentIntent(ctx, logId), null)
            }
        } catch (t: Throwable) {
            Store.updateLog(logId, "failed: ${t.message ?: "error"}")
        }
    }

    /** A short status SMS to the keypad phone (command answers, confirmations). Not counted in the daily cap. */
    fun notice(ctx: Context, text: String) {
        if (Store.keypadNumber.isBlank()) return
        val body = io.github.hackerxmindset.bridge.format.Gsm.clean(text).take(160)
        if (body.isEmpty()) return
        send(ctx, body, Store.addLog("Bridge", "sending", body))
    }

    /** A call alert for the keypad phone. It counts in the daily cap and stops while forwarding is paused. */
    fun call(ctx: Context, who: String, body: String) {
        if (Store.keypadNumber.isBlank()) return
        if (Store.paused) {
            Store.addLog("Call: $who", "paused", "")
            return
        }
        if (!Store.tryConsume()) {
            Store.addLog("Call: $who", "daily cap reached", "")
            return
        }
        send(ctx, body, Store.addLog("Call: $who", "sending", body))
    }

    /** Test button: bypasses the whitelist and the daily cap. */
    fun test(ctx: Context): String {
        if (Store.keypadNumber.isBlank()) return "Enter the keypad phone number first"
        val body = "Bridge test OK"
        val id = Store.addLog("Test", "sending", body)
        send(ctx, body, id)
        return "Test SMS sent to ${Store.keypadNumber}"
    }
}
