package io.github.hackerxmindset.bridge.send

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.SmsManager
import io.github.hackerxmindset.bridge.core.Store

/** Receives the radio's result for each SMS part and updates the log. */
class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Store.init(context)
        val id = intent.getLongExtra("id", -1L)
        if (id < 0) return
        if (resultCode == Activity.RESULT_OK) {
            Store.updateLog(id, "sent")
        } else {
            val why = when (resultCode) {
                SmsManager.RESULT_ERROR_NO_SERVICE -> "no signal"
                SmsManager.RESULT_ERROR_RADIO_OFF -> "airplane mode"
                SmsManager.RESULT_ERROR_GENERIC_FAILURE -> "generic error"
                else -> "code $resultCode"
            }
            Store.updateLog(id, "failed: $why")
        }
    }
}
