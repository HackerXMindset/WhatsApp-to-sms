package dev.nokiabridge.send

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import dev.nokiabridge.core.Store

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

    /** Sends [text] to the Nokia; the log row is updated when the radio reports back. */
    fun send(ctx: Context, text: String, logId: Long) {
        if (ctx.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            Store.updateLog(logId, "failed: no SMS permission")
            return
        }
        try {
            val sm = manager(ctx)
            val parts = sm.divideMessage(text)
            val to = Store.nokiaNumber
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

    /** A short status SMS to the Nokia (command answers, confirmations). Not counted in the daily cap. */
    fun notice(ctx: Context, text: String) {
        if (Store.nokiaNumber.isBlank()) return
        val body = dev.nokiabridge.format.Gsm.clean(text).take(160)
        if (body.isEmpty()) return
        send(ctx, body, Store.addLog("Bridge", "sending", body))
    }

    /** Test button: bypasses the whitelist and the daily cap. */
    fun test(ctx: Context): String {
        if (Store.nokiaNumber.isBlank()) return "Enter the Nokia number first"
        val body = "Nokia Bridge test OK"
        val id = Store.addLog("Test", "sending", body)
        send(ctx, body, id)
        return "Test SMS sent to ${Store.nokiaNumber}"
    }
}
