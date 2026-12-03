package io.github.hackerxmindset.bridge.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import io.github.hackerxmindset.bridge.capture.Apps
import io.github.hackerxmindset.bridge.capture.WaListenerService
import io.github.hackerxmindset.bridge.core.Chat
import io.github.hackerxmindset.bridge.core.LogEntry
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.send.Sender
import io.github.hackerxmindset.bridge.util.KeepAlive
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("dd/MM HH:mm")

@Composable
fun HomeScreen() {
    val ctx = LocalContext.current
    Store.version.intValue // redraw whenever anything changes

    val askSms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.bump()
    }
    val listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val smsOn = listOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS)
        .all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    val batteryOn = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    val ready = listenerOn && Store.listenerConnected && smsOn && Store.keypadNumber.isNotBlank()

    var number by remember { mutableStateOf(Store.keypadNumber) }
    var cap by remember { mutableStateOf(Store.dailyCap.toString()) }
    var window by remember { mutableStateOf(Store.replyWindowMin.toString()) }
    var pin by remember { mutableStateOf(Store.pin) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Bridge", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        // The one loud element: a little LCD showing what the bridge is doing.
        Box(Modifier.fillMaxWidth().background(Lcd.glass).border(3.dp, Lcd.ink).padding(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when {
                        !ready -> "Setup needed"
                        Store.paused -> "Paused"
                        else -> "Forwarding on"
                    },
                    fontSize = 24.sp, fontWeight = FontWeight.Bold,
                )
                Text(if (Store.keypadNumber.isBlank()) "No keypad phone number yet" else "To ${Store.keypadNumber}")
                Text("Sent today ${Store.sentToday()} of ${Store.dailyCap}")
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Forward messages", Modifier.weight(1f), fontSize = 16.sp)
            Switch(checked = !Store.paused, onCheckedChange = { Store.paused = !it })
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text("Setup", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        CheckRow("Notification access", listenerOn) {
            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        CheckRow("Bridge is listening", Store.listenerConnected) { restartListener(ctx) }
        CheckRow("Permission to send and read SMS", smsOn) {
            askSms.launch(arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS))
        }
        CheckRow("Battery set to unrestricted", batteryOn) {
            ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Autostart (Xiaomi). Android cannot check this, switch Bridge on once.", Modifier.weight(1f), fontSize = 14.sp)
            Button(onClick = { KeepAlive.openAutostart(ctx) }) { Text("Open") }
        }
        Text(
            "If a switch is greyed out, open App info, tap the three dots and choose Allow restricted settings.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
            )
        }) { Text("Open App info") }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text("Settings", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = number,
            onValueChange = { number = it; Store.keypadNumber = it },
            label = { Text("Keypad phone number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = cap,
            onValueChange = {
                cap = it.filter(Char::isDigit).take(3)
                cap.toIntOrNull()?.let { n -> Store.dailyCap = n }
            },
            label = { Text("Most SMS per day") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        ToggleRow("Shorten names (Anna V.)", Store.shortenNames) { Store.shortenNames = it }
        ToggleRow("Allow long messages (up to 3 SMS)", Store.longMessages) { Store.longMessages = it }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text("Apps", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        ToggleRow("Forward WhatsApp", Store.appOn(Apps.WHATSAPP)) { Store.setAppOn(Apps.WHATSAPP, it) }
        ToggleRow("Forward Telegram", Store.appOn(Apps.TELEGRAM)) { Store.setAppOn(Apps.TELEGRAM, it) }
        Text(
            "Telegram channels and bots can be noisy. Switch those chats off in the Chats tab.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Text("Replying from the keypad phone", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Text this phone's number from the keypad phone: r hello (latest chat), r 2 hello (chat 2), list, pause, resume, help.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ToggleRow("Reply from the keypad phone", Store.replyEnabled) { Store.replyEnabled = it }
        ToggleRow("Confirm replies by SMS", Store.confirmReplies) { Store.confirmReplies = it }
        OutlinedTextField(
            value = window,
            onValueChange = {
                window = it.filter(Char::isDigit).take(3)
                window.toIntOrNull()?.let { n -> Store.replyWindowMin = n }
            },
            label = { Text("Reply window (minutes)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = pin,
            onValueChange = { pin = it.filter(Char::isLetterOrDigit).take(8); Store.pin = pin },
            label = { Text("PIN (optional)") },
            supportingText = { Text("If set, start every command with it: 1234 r 2 hello") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { Toast.makeText(ctx, Sender.test(ctx), Toast.LENGTH_LONG).show() }) {
            Text("Send test SMS")
        }
    }
}

@Composable
internal fun CheckRow(label: String, ok: Boolean, fix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(if (ok) "[x]" else "[ ]", fontWeight = FontWeight.Bold)
        Text(label, Modifier.weight(1f).padding(start = 12.dp))
        if (!ok) Button(onClick = fix) { Text("Fix") }
    }
}

@Composable
private fun ToggleRow(label: String, on: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = on, onCheckedChange = change)
    }
}

@Composable
fun ChatsScreen() {
    Store.version.intValue
    val chats = Store.chats()
        .sortedWith(compareByDescending<Chat> { it.enabled }.thenByDescending { it.lastSeen })

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Chats", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                "Switch a chat on to forward its messages to the keypad phone.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (chats.isEmpty()) {
            Text(
                "No chats yet. A chat shows up here the first time it sends you a WhatsApp or Telegram message while notification access is on.",
                Modifier.padding(16.dp),
            )
        }
        LazyColumn {
            items(chats, key = { it.id }) { ChatRow(it) }
        }
    }
}

@Composable
private fun ChatRow(c: Chat) {
    var open by remember { mutableStateOf(false) }
    var block by remember(c.id) { mutableStateOf(c.block) }
    Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(c.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "${c.app} " + (if (c.isGroup) "group" else "chat") +
                        (if (c.block.isNotBlank()) ", blocks: ${c.block}" else ""),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = c.enabled, onCheckedChange = { Store.setEnabled(c.id, it) })
        }
        if (open) {
            OutlinedTextField(
                value = block,
                onValueChange = { block = it; Store.setBlock(c.id, it) },
                label = { Text("Don't forward messages containing") },
                supportingText = { Text("Words separated by commas") },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
fun LogScreen() {
    Store.version.intValue
    val entries = Store.log()
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Log", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { Store.clearLog() }) { Text("Clear log") }
        }
        if (entries.isEmpty()) {
            Text("Nothing sent yet. Use Send test SMS on the Home tab to check the link.", Modifier.padding(16.dp))
        }
        LazyColumn {
            items(entries, key = { it.id }) { LogRow(it) }
        }
    }
}

@Composable
private fun LogRow(e: LogEntry) {
    val whenText = Instant.ofEpochMilli(e.time).atZone(ZoneId.systemDefault()).format(timeFmt)
    val bad = e.result.startsWith("failed")
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("$whenText  ${e.chat}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            e.result, fontSize = 13.sp,
            color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (e.text.isNotEmpty()) Text(e.text, fontSize = 12.sp)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Switching the service off and on makes Android bind it again; some phones need that after an install. */
private fun restartListener(ctx: Context) {
    val cn = ComponentName(ctx, WaListenerService::class.java)
    val pm = ctx.packageManager
    pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) NotificationListenerService.requestRebind(cn)
    Toast.makeText(ctx, "Restarting the listener. If it stays off, switch Notification access off and on.", Toast.LENGTH_LONG).show()
}
