package io.github.hackerxmindset.bridge.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.widget.Toast
import io.github.hackerxmindset.bridge.capture.WaListenerService

/** Switching the service off and on makes Android bind it again; some phones need that after an install. */
internal fun restartListener(ctx: Context) {
    val cn = ComponentName(ctx, WaListenerService::class.java)
    val pm = ctx.packageManager
    pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) NotificationListenerService.requestRebind(cn)
    Toast.makeText(ctx, "Restarting the listener. If it stays off, switch Notification access off and on.", Toast.LENGTH_LONG).show()
}
