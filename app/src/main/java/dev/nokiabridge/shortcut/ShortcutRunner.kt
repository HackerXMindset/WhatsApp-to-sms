package dev.nokiabridge.shortcut

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import dev.nokiabridge.capture.WaListenerService
import dev.nokiabridge.core.Store
import dev.nokiabridge.send.Sender
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

object ShortcutRunner {

    /** Runs a shortcut. Returns the SMS to send back, or null when the action answers by itself. */
    fun run(ctx: Context, s: Shortcut, rest: String): String? {
        val answer: String? = try {
            when (s.type) {
                Shortcut.FIND -> find(ctx, s.code)
                Shortcut.BATTERY -> battery(ctx)
                Shortcut.LOCATION -> { location(ctx); null }
                Shortcut.MEDIA -> media(ctx, s)
                Shortcut.BUTTON -> button(ctx, s)
                Shortcut.BROADCAST -> broadcast(ctx, s, rest)
                Shortcut.OPEN -> open(ctx, s)
                else -> "unknown shortcut type"
            }
        } catch (t: Throwable) {
            Log.e("Bridge", "shortcut ${s.code} failed", t)
            "${s.code} failed: ${t.javaClass.simpleName}"
        }
        Store.addLog("Key ${s.code}", "ran", answer ?: "")
        return answer
    }

    @Suppress("DEPRECATION")
    fun appName(ctx: Context, pkg: String): String = try {
        ctx.packageManager.getApplicationLabel(ctx.packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (_: Exception) {
        pkg
    }

    // ---- find my phone: alarm volume, works on silent; the same code again stops it ----

    private var ringtone: Ringtone? = null

    private fun find(ctx: Context, code: String): String {
        ringtone?.let {
            if (it.isPlaying) {
                it.stop()
                ringtone = null
                return "stopped ringing"
            }
        }
        val am = ctx.getSystemService(AudioManager::class.java)
        try {
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
        } catch (_: SecurityException) {
        }
        val r = RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        r.audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        if (Build.VERSION.SDK_INT >= 28) r.isLooping = true
        r.play()
        ringtone = r
        Handler(Looper.getMainLooper()).postDelayed({
            if (ringtone === r) {
                r.stop()
                ringtone = null
            }
        }, 60_000L)
        return "ringing for a minute. text $code again to stop"
    }

    // ---- battery ----

    private fun battery(ctx: Context): String {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        if (level < 0) return "battery unknown"
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return "battery ${level * 100 / scale}%" + if (charging) ", charging" else ""
    }

    // ---- location: needs "Allow all the time", because the SMS arrives while the app is in the background ----

    private fun mapLink(l: Location) =
        "maps.google.com/?q=" + String.format(Locale.US, "%.5f,%.5f", l.latitude, l.longitude) +
            " +-" + l.accuracy.toInt() + "m"

    @SuppressLint("MissingPermission")
    private fun location(ctx: Context) {
        if (ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Sender.notice(ctx, "location permission is off")
            return
        }
        val lm = ctx.getSystemService(LocationManager::class.java)
        val on = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { lm.isProviderEnabled(it) }
        if (on.isEmpty()) {
            Sender.notice(ctx, "location is switched off")
            return
        }
        fun lastKnown(): Location? = on.mapNotNull {
            try { lm.getLastKnownLocation(it) } catch (_: SecurityException) { null }
        }.maxByOrNull { it.time }

        fun say(l: Location?) = Sender.notice(
            ctx, if (l == null) "no location yet. Allow location all the time for Bridge" else mapLink(l),
        )

        if (Build.VERSION.SDK_INT >= 30) {
            val done = AtomicBoolean(false)
            lm.getCurrentLocation(on.first(), null, ctx.mainExecutor) { l ->
                if (done.compareAndSet(false, true)) say(l ?: lastKnown())
            }
            Handler(Looper.getMainLooper()).postDelayed({
                if (done.compareAndSet(false, true)) say(lastKnown())
            }, 25_000L)
        } else {
            say(lastKnown())
        }
    }

    // ---- control a music app through its media session (needs notification access, which Bridge has) ----

    private fun media(ctx: Context, s: Shortcut): String {
        if (WaListenerService.instance == null) return "not connected to notifications"
        val name = appName(ctx, s.pkg)
        val msm = ctx.getSystemService(MediaSessionManager::class.java)
        val c = msm.getActiveSessions(ComponentName(ctx, WaListenerService::class.java))
            .firstOrNull { it.packageName == s.pkg } ?: return "$name has no active player"
        val t = c.transportControls
        when (s.param) {
            "play" -> t.play()
            "pause" -> t.pause()
            "next" -> t.skipToNext()
            "previous" -> t.skipToPrevious()
            else -> if (c.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
        }
        return "$name: ${s.param.ifEmpty { "toggle" }}"
    }

    // ---- press a button that an app shows on its notification (Snooze, Mark as read, Skip ...) ----

    private fun button(ctx: Context, s: Shortcut): String {
        val svc = WaListenerService.instance ?: return "not connected to notifications"
        val name = appName(ctx, s.pkg)
        val want = s.param.trim().lowercase()
        for (sbn in svc.activeNotifications ?: emptyArray()) {
            if (sbn.packageName != s.pkg) continue
            val a = sbn.notification.actions?.firstOrNull {
                it.title?.toString()?.lowercase()?.contains(want) == true
            } ?: continue
            a.actionIntent.send()
            return "pressed ${a.title} in $name"
        }
        return "no $want button in $name notifications"
    }

    // ---- hand the code to Tasker, MacroDroid or Automate as a broadcast ----

    private fun broadcast(ctx: Context, s: Shortcut, rest: String): String {
        val i = Intent("dev.nokiabridge.KEY").putExtra("code", s.code).putExtra("text", rest)
        if (s.pkg.isNotEmpty()) i.setPackage(s.pkg)
        ctx.sendBroadcast(i)
        return "sent ${s.code}"
    }

    // ---- open an app: Android only allows this from the background with "Display over other apps" ----

    private fun open(ctx: Context, s: Shortcut): String {
        val name = appName(ctx, s.pkg)
        if (!Settings.canDrawOverlays(ctx)) return "can't open $name. Allow Display over other apps for Bridge"
        val i = ctx.packageManager.getLaunchIntentForPackage(s.pkg) ?: return "can't open $name"
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
        return "opening $name"
    }
}
