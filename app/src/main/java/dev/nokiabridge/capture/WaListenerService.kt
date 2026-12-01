package dev.nokiabridge.capture

import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import android.util.Log
import dev.nokiabridge.reply.ReplyStore

/** Android binds this by itself at boot and after updates once notification access is on. */
class WaListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            Pipeline.handle(applicationContext, sbn)
        } catch (t: Throwable) {
            Log.e("Bridge", "handling notification failed", t)
        }
    }

    // Dismissed or opened on the phone: that chat's reply action is no longer trusted.
    override fun onNotificationRemoved(sbn: StatusBarNotification?, rankingMap: RankingMap?, reason: Int) {
        if (sbn == null) return
        if (sbn.packageName == "com.whatsapp" || sbn.packageName == "com.whatsapp.w4b") {
            ReplyStore.sawRemoval(sbn.key)
            ReplyStore.remove(sbn.key, sbn.postTime)
        }
    }

    override fun onListenerDisconnected() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            requestRebind(ComponentName(this, WaListenerService::class.java))
        }
    }
}
