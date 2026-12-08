package io.github.hackerxmindset.bridge.calls

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import io.github.hackerxmindset.bridge.core.Store

/** Android sends this broadcast whenever a call starts ringing, is answered, or ends. */
class CallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        Store.init(context)
        if (!Store.callMissed && !Store.callRing) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        try {
            CallAlerts.onState(context.applicationContext, state, number)
        } catch (t: Throwable) {
            Log.e("Bridge", "call alert failed", t)
        }
    }
}
