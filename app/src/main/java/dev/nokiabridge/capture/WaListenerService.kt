package dev.nokiabridge.capture

import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/** Android binds this by itself at boot and after updates once notification access is on. */
class WaListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        try {
            Pipeline.handle(applicationContext, sbn)
        } catch (t: Throwable) {
            Log.e("NokiaBridge", "handling notification failed", t)
        }
    }

    override fun onListenerDisconnected() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            requestRebind(ComponentName(this, WaListenerService::class.java))
        }
    }
}
