package io.github.hackerxmindset.bridge.capture

import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.reply.ReplyStore

/** Android binds this by itself at boot and after updates once notification access is on. */
class WaListenerService : NotificationListenerService() {

    companion object {
        /** The connected service, so shortcuts can read other apps' notifications. */
        @Volatile
        var instance: WaListenerService? = null
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            Pipeline.handle(applicationContext, sbn)
        } catch (t: Throwable) {
            Log.e("Bridge", "handling notification failed", t)
            Store.addLog("Error", "failed: ${t.javaClass.simpleName}: ${t.message}", "")
        }
    }

    // Dismissed or opened on the phone: that chat's reply action is no longer trusted.
    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        if (sbn == null) return
        if (Apps.of(sbn.packageName) != null) {
            ReplyStore.sawRemoval(sbn.key)
            ReplyStore.remove(sbn.key, sbn.postTime)
        }
    }

    override fun onListenerConnected() {
        instance = this
        Store.setListener(true)
        Store.addLog("Bridge", "listening to notifications", "")
    }

    override fun onListenerDisconnected() {
        instance = null
        Store.setListener(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            requestRebind(ComponentName(this, WaListenerService::class.java))
        }
    }
}
