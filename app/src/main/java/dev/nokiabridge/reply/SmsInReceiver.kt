package dev.nokiabridge.reply

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import dev.nokiabridge.core.Store
import dev.nokiabridge.util.PhoneNumbers

/** Only SMS from the saved Nokia number are ever treated as commands. */
class SmsInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        Store.init(context)
        if (!Store.replyEnabled || Store.nokiaNumber.isBlank()) return
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val from = msgs.firstOrNull()?.originatingAddress ?: return
        if (!PhoneNumbers.same(from, Store.nokiaNumber)) return
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        try {
            CommandHandler.handle(context.applicationContext, body)
        } catch (t: Throwable) {
            Log.e("Bridge", "command failed", t)
        }
    }
}
