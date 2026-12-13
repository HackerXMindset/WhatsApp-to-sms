package io.github.hackerxmindset.bridge.calls

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.format.Gsm
import io.github.hackerxmindset.bridge.format.SmsFormatter
import io.github.hackerxmindset.bridge.send.Sender
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Turns phone-state changes into a short text for the keypad phone:
 * "Calling: Mama, 14:32" when it rings, and "Missed call: Mama, 14:32" when nobody answered.
 */
object CallAlerts {
    private var wasRinging = false
    private var answered = false
    private var ringAlerted = false
    private var ringNumber: String? = null
    private var ringStart = 0L
    private val handler = Handler(Looper.getMainLooper())

    @Synchronized
    fun onState(ctx: Context, state: String, number: String?) {
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                if (!wasRinging) {
                    wasRinging = true
                    answered = false
                    ringAlerted = false
                    ringNumber = null
                    ringStart = System.currentTimeMillis()
                }
                // Android often sends the ringing state twice, the second time with the number.
                if (!number.isNullOrEmpty()) ringNumber = number
                val n = ringNumber
                if (Store.callRing && !ringAlerted && n != null) {
                    ringAlerted = true
                    announce(ctx, "Calling", n, ringStart, null)
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> if (wasRinging) answered = true
            TelephonyManager.EXTRA_STATE_IDLE -> {
                if (wasRinging) {
                    wasRinging = false
                    if (!answered && Store.callMissed) {
                        val start = ringStart
                        val n = ringNumber
                        // The call log is written a moment after the phone goes quiet.
                        handler.postDelayed({ missed(ctx, start, n) }, 2500L)
                    }
                    ringNumber = null
                }
            }
        }
    }

    private fun missed(ctx: Context, start: Long, ringNumber: String?) {
        var number = ringNumber
        var name: String? = null
        var at = start
        var type = -1
        try {
            ctx.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DATE, CallLog.Calls.TYPE),
                "${CallLog.Calls.DATE} >= ?", arrayOf((start - 10_000L).toString()),
                "${CallLog.Calls.DATE} DESC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val t = c.getInt(3)
                    if (t == CallLog.Calls.MISSED_TYPE || t == CallLog.Calls.REJECTED_TYPE) {
                        type = t
                        number = c.getString(0)?.ifEmpty { null } ?: number
                        name = c.getString(1)
                        at = c.getLong(2)
                        break
                    }
                }
            }
        } catch (_: SecurityException) {
            // No call log permission: fall back to what the ringing broadcast told us.
        }
        if (type == CallLog.Calls.REJECTED_TYPE) return // you declined it yourself
        announce(ctx, "Missed call", number, at, name)
    }

    private fun announce(ctx: Context, what: String, number: String?, time: Long, cachedName: String?) {
        val name = cachedName?.takeIf { it.isNotBlank() } ?: number?.let { lookup(ctx, it) }
        val who = when {
            !name.isNullOrBlank() -> if (Store.shortenNames) SmsFormatter.shortName(name) else Gsm.clean(name)
            !number.isNullOrBlank() -> number
            else -> "unknown caller"
        }
        val clock = Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
        Sender.call(ctx, who, Gsm.clean("$what: $who, $clock").take(160))
        if (what == "Missed call") CallReminder.schedule(ctx, who, number, time)
    }

    /** The contact's name for a number, if the phone has permission to look it up. */
    private fun lookup(ctx: Context, number: String): String? = try {
        ctx.contentResolver.query(
            Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
            arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null,
        )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (_: Exception) {
        null
    }
}
