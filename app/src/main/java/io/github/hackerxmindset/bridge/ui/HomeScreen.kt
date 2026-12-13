package io.github.hackerxmindset.bridge.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.send.Sender
import io.github.hackerxmindset.bridge.util.KeepAlive

@Composable
fun HomeScreen(onSeeAll: () -> Unit) {
    val ctx = LocalContext.current
    Store.version.intValue // redraw whenever anything changes

    val listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val smsOn = listOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS)
        .all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    val batteryOn = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    val listening = listenerOn && Store.listenerConnected
    // Someone who already has working texts in the log does not need the test step.
    val testDone = Store.setupFinished || Store.log().any { it.result == "sent" }
    val ready = Store.keypadNumber.isNotBlank() && smsOn && listening && batteryOn && testDone
    var showGuide by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 26.dp),
    ) {
        Header(ready)
        if (ready) RunningHome(ctx, onSeeAll)
        else Setup(ctx, smsOn, listenerOn, listening, batteryOn, testDone) { showGuide = true }
    }
    if (showGuide) RestrictedGuide(onClose = { showGuide = false; Store.guideSeen = true })
}

@Composable
private fun Header(ready: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(36.dp))
        Text("Bridge", Modifier.padding(start = 12.dp), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        val (label, color) = when {
            !ready -> "Setup needed" to Lcd.warn
            Store.paused -> "Paused" to Lcd.dim
            else -> "Running" to Lcd.ok
        }
        val shownColor by animateColorAsState(color, tween(300), label = "status")
        Box(Modifier.size(8.dp).background(shownColor, CircleShape))
        Text(label, Modifier.padding(start = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = shownColor)
    }
}

// ---------------- running ----------------

@Composable
private fun RunningHome(ctx: Context, onSeeAll: () -> Unit) {
    val log = Store.log()
    val latest = log.firstOrNull { it.result == "sent" && it.text.isNotEmpty() }?.text
    val chats = Store.chats()
    val on = chats.count { it.enabled }
    val sent = Store.sentToday()
    // The card fades to a quiet grey-green while forwarding is paused.
    val heroColor by animateColorAsState(if (Store.paused) Color(0xFFDDDFD0) else Lcd.glass, tween(300), label = "hero")

    Column(
        Modifier.padding(top = 22.dp).fillMaxWidth().background(heroColor, RoundedCornerShape(28.dp)).padding(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Forwarding", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Lcd.sub)
                AnimatedContent(
                    targetState = Store.paused,
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                    label = "state",
                ) { paused ->
                    Text(
                        if (paused) "Paused" else "On",
                        fontSize = 46.sp, lineHeight = 50.sp, fontWeight = FontWeight.Bold, color = Lcd.ink,
                    )
                }
                Text(
                    "to ${Store.keypadNumber}", fontFamily = FontFamily.Monospace, fontSize = 15.sp,
                    color = Lcd.sub, modifier = Modifier.padding(top = 4.dp),
                )
            }
            BridgeSwitch(checked = !Store.paused, onCheckedChange = { Store.paused = !it }, big = true)
        }
        Column(
            Modifier.padding(top = 18.dp).fillMaxWidth()
                .background(Color.White.copy(alpha = 0.62f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(
                if (latest != null) "Your keypad phone got" else "Your keypad phone will get, for example",
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Lcd.sub,
            )
            Text(
                latest ?: "2 Mama: are you coming?", fontFamily = FontFamily.Monospace, fontSize = 15.sp,
                color = Lcd.ink, modifier = Modifier.padding(top = 4.dp),
            )
        }
    }

    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard("Sent today", "$sent", "of ${Store.dailyCap}", sent.toFloat() / Store.dailyCap, Modifier.weight(1f))
        StatCard("Chats on", "$on", "of ${chats.size}", if (chats.isEmpty()) 0f else on.toFloat() / chats.size, Modifier.weight(1f))
    }

    Row(Modifier.padding(top = 26.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Recent", Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        TextButton(onClick = onSeeAll) { Text("See all", fontWeight = FontWeight.SemiBold, color = Lcd.ink) }
    }
    if (log.isEmpty()) {
        Text("Nothing yet. Messages you forward will show up here.", fontSize = 14.sp, color = Lcd.dim)
        OutlineButton("Send a test message", Modifier.padding(top = 12.dp), icon = R.drawable.ic_sms) {
            Toast.makeText(ctx, Sender.test(ctx), Toast.LENGTH_LONG).show()
        }
    } else {
        log.take(3).forEach { ActivityRow(it) }
    }
}

@Composable
private fun StatCard(label: String, value: String, of: String, progress: Float, modifier: Modifier) {
    Panel(modifier) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Lcd.dim)
        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(" $of", fontSize = 14.sp, color = Lcd.dim, modifier = Modifier.padding(bottom = 4.dp))
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = Lcd.ink, trackColor = Lcd.line,
        )
    }
}

// ---------------- first setup ----------------

private class Step(val done: Boolean, val doneText: String, val laterText: String)

@Composable
private fun Setup(
    ctx: Context, smsOn: Boolean, listenerOn: Boolean, listening: Boolean, batteryOn: Boolean, testDone: Boolean,
    onGuide: () -> Unit,
) {
    val askSms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.bump()
    }
    val steps = listOf(
        Step(Store.keypadNumber.isNotBlank(), "Keypad phone number saved", "Add your keypad phone's number"),
        Step(smsOn, "SMS allowed", "Allow SMS"),
        Step(listening, "Notification access is on", "Allow notification access"),
        Step(batteryOn, "Bridge keeps running", "Keep Bridge running in the background"),
        Step(testDone, "Test message sent", "Send a test message"),
    )
    val current = steps.indexOfFirst { !it.done }

    Text(
        "Let's finish setup", Modifier.padding(top = 26.dp),
        fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
    )
    Text(
        "A few quick steps and your chats start arriving on the keypad phone.",
        fontSize = 15.sp, color = Lcd.dim, modifier = Modifier.padding(top = 8.dp),
    )
    Row(Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        steps.forEach { s ->
            Box(Modifier.weight(1f).height(6.dp).background(if (s.done) Lcd.ink else Lcd.line, RoundedCornerShape(3.dp)))
        }
    }
    steps.forEachIndexed { i, s ->
        when {
            s.done -> Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(R.drawable.ic_check, size = 28.dp, bg = Lcd.ok, tint = Color.White)
                Text(s.doneText, Modifier.padding(start = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Lcd.dim)
            }
            i == current -> StepCard(ctx, i, { askSms.launch(it) }, listenerOn, onGuide)
            else -> Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(28.dp).background(Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Lcd.dim) }
                Text(s.laterText, Modifier.padding(start = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Lcd.dim)
            }
        }
    }
}

@Composable
private fun StepCard(ctx: Context, i: Int, askSms: (Array<String>) -> Unit, listenerOn: Boolean, onGuide: () -> Unit) {
    val title = listOf(
        "Your keypad phone's number", "Allow SMS", "Allow notification access",
        "Keep Bridge running", "Send a test message",
    )[i]
    val body = listOf(
        "Bridge texts your chats to this number.",
        "Bridge sends your messages as normal texts and reads your replies.",
        if (listenerOn) "Switched on, but not connected yet. Tap Restart."
        else "Bridge reads your chat notifications so it can send them on. Nothing leaves your phone.",
        "Set battery to unrestricted so Android does not stop Bridge in the background.",
        "Check that the keypad phone receives a text.",
    )[i]
    val icon = listOf(R.drawable.ic_phone, R.drawable.ic_sms, R.drawable.ic_bell, R.drawable.ic_battery, R.drawable.ic_chat)[i]

    Panel(Modifier.padding(vertical = 8.dp), pad = 20.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIcon(icon)
            Text(title, Modifier.padding(start = 12.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Text(body, fontSize = 14.sp, lineHeight = 20.sp, color = Lcd.dim, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
        when (i) {
            0 -> {
                var draft by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it }, singleLine = true,
                    label = { Text("Keypad phone number") }, leadingIcon = { Ico(R.drawable.ic_phone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                )
                PrimaryButton("Save", Modifier.fillMaxWidth().padding(top = 12.dp)) { Store.keypadNumber = draft }
            }
            1 -> PrimaryButton("Allow", Modifier.fillMaxWidth()) {
                askSms(arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS))
            }
            2 -> {
                PrimaryButton(if (listenerOn) "Restart" else "Allow", Modifier.fillMaxWidth()) {
                    if (listenerOn) restartListener(ctx)
                    else ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = onGuide) { Text("Greyed out? Show me how", fontWeight = FontWeight.SemiBold, color = Lcd.ink) }
                }
            }
            3 -> {
                PrimaryButton("Allow", Modifier.fillMaxWidth()) {
                    ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { KeepAlive.openAutostart(ctx) }) {
                        Text("Xiaomi: also switch Autostart on", fontWeight = FontWeight.SemiBold, color = Lcd.ink)
                    }
                }
            }
            else -> {
                PrimaryButton("Send test", Modifier.fillMaxWidth()) {
                    Toast.makeText(ctx, Sender.test(ctx), Toast.LENGTH_LONG).show()
                    Store.setupFinished = true
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { Store.setupFinished = true }) { Text("Skip", fontWeight = FontWeight.SemiBold, color = Lcd.ink) }
                }
            }
        }
    }
}
