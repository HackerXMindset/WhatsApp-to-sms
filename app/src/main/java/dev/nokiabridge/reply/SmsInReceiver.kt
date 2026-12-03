package dev.nokiabridge.reply

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import dev.nokiabridge.core.Store
import dev.nokiabridge.util.PhoneNumbers

/**
 * Two ways in:
 * - the exact secret phrase of a shortcut works from any number;
 * - everything else is a command, and only texts from the saved Nokia number count.
 */
class SmsInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        Store.init(context)
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val from = msgs.firstOrNull()?.originatingAddress ?: return
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        val app = context.applicationContext
        try {
            if (CommandHandler.phrase(app, body, from)) return
            if (!Store.replyEnabled || Store.nokiaNumber.isBlank()) return
            if (!PhoneNumbers.same(from, Store.nokiaNumber)) return
            CommandHandler.handle(app, body)
        } catch (t: Throwable) {
            Log.e("Bridge", "command failed", t)
        }
    }
}
