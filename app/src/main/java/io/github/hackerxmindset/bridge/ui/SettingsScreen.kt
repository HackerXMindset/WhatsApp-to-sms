package io.github.hackerxmindset.bridge.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.capture.Apps
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.send.Sender
import io.github.hackerxmindset.bridge.util.KeepAlive

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    Store.version.intValue
    val callPermissions = arrayOf(
        Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS,
    )
    val callPerms = callPermissions.all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    val askCalls = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.bump()
    }
    var edit by remember { mutableStateOf("") }
    var help by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 24.dp),
    ) {
        PageTitle("Settings")
        SettingGroup(
            "Your keypad phone",
            listOf<@Composable () -> Unit>(
                { SettingRow("Number", Store.keypadNumber.ifBlank { "Not set" }, onClick = { edit = "number" }) },
                { SettingRow("Most SMS per day", "${Store.dailyCap}", onClick = { edit = "cap" }) },
            ),
        )
        SettingGroup(
            "Messages",
            listOf<@Composable () -> Unit>(
                { SwitchRow("Shorten names", Store.shortenNames) { Store.shortenNames = it } },
                { SwitchRow("Allow long messages", Store.longMessages) { Store.longMessages = it } },
            ),
        )
        SettingGroup(
            "WhatsApp",
            listOf<@Composable () -> Unit>(
                { SwitchRow("Forward WhatsApp chats", Store.appOn(Apps.WHATSAPP)) { Store.setAppOn(Apps.WHATSAPP, it) } },
                { SwitchRow("New chats start on", Store.newChatsOn(Apps.WHATSAPP)) { Store.setNewChatsOn(Apps.WHATSAPP, it) } },
            ),
        )
        SettingGroup(
            "Telegram",
            listOf<@Composable () -> Unit>(
                { SwitchRow("Forward Telegram chats", Store.appOn(Apps.TELEGRAM)) { Store.setAppOn(Apps.TELEGRAM, it) } },
                { SwitchRow("New chats start on", Store.newChatsOn(Apps.TELEGRAM)) { Store.setNewChatsOn(Apps.TELEGRAM, it) } },
            ),
        )
        Text(
            "New chats start on means a chat that messages you for the first time is forwarded straight away. Switch it off and new chats wait in the Chats tab until you switch them on. Telegram channels and bots can be noisy.",
            fontSize = 13.sp, color = Lcd.dim, modifier = Modifier.padding(start = 4.dp, top = 10.dp),
        )
        SettingGroup(
            "Replying",
            listOf<@Composable () -> Unit>(
                { SwitchRow("Reply from the keypad phone", Store.replyEnabled) { Store.replyEnabled = it } },
                { SwitchRow("Confirm replies", Store.confirmReplies) { Store.confirmReplies = it } },
                { SettingRow("Reply window", "${Store.replyWindowMin} min", onClick = { edit = "window" }) },
                { SettingRow("Safety PIN", if (Store.pin.isEmpty()) "Not set" else "Set", onClick = { edit = "pin" }) },
            ),
        )
        SettingGroup(
            "Calls",
            listOf<@Composable () -> Unit>(
                {
                    SwitchRow("Tell me about missed calls", Store.callMissed) {
                        Store.callMissed = it
                        if (it && !callPerms) askCalls.launch(callPermissions)
                    }
                },
                {
                    SwitchRow("Tell me when someone calls", Store.callRing) {
                        Store.callRing = it
                        if (it && !callPerms) askCalls.launch(callPermissions)
                    }
                },
                {
                    SettingRow(
                        "Remind me again",
                        if (Store.callRemindMin == 0) "Off" else "after ${Store.callRemindMin} min",
                        onClick = { edit = "remind" },
                    )
                },
                {
                    SettingRow(
                        "Call permissions", if (callPerms) "Allowed" else "Needed",
                        onClick = { if (callPerms) KeepAlive.appInfo(ctx) else askCalls.launch(callPermissions) },
                    )
                },
            ),
        )
        SettingGroup(
            "Help",
            listOf<@Composable () -> Unit>({ SettingRow("Setup and help", onClick = { help = true }) }),
        )
    }

    val close = { edit = "" }
    when (edit) {
        "number" -> EditDialog(
            "Keypad phone number", Store.keypadNumber, KeyboardType.Phone,
            onSave = { Store.keypadNumber = it }, onClose = close,
        )
        "cap" -> EditDialog(
            "Most SMS per day", Store.dailyCap.toString(), KeyboardType.Number,
            hint = "Stops a busy group from running up a bill.",
            onSave = { v -> v.toIntOrNull()?.let { Store.dailyCap = it } }, onClose = close,
        )
        "window" -> EditDialog(
            "Reply window in minutes", Store.replyWindowMin.toString(), KeyboardType.Number,
            hint = "How long after its last message a chat can still be answered.",
            onSave = { v -> v.toIntOrNull()?.let { Store.replyWindowMin = it } }, onClose = close,
        )
        "remind" -> EditDialog(
            "Remind me again after (minutes)", Store.callRemindMin.toString(), KeyboardType.Number,
            hint = "0 turns it off. If you have not called back by then, Bridge texts once more.",
            onSave = { v -> v.toIntOrNull()?.let { Store.callRemindMin = it } }, onClose = close,
        )
        "pin" -> EditDialog(
            "Safety PIN", Store.pin, KeyboardType.Text,
            hint = "If set, start every command with it, for example 1234 r 2 hello. Leave empty for none.",
            onSave = { Store.pin = it.filter(Char::isLetterOrDigit).take(8) }, onClose = close,
        )
    }
    if (help) HelpSheet(onClose = { help = false }, onGuide = { guide = true })
    if (guide) RestrictedGuide(onClose = { guide = false; Store.guideSeen = true })
}

/** Everything that was once spread over the Home screen: the checks, the fixes and the test text. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelpSheet(onClose: () -> Unit, onGuide: () -> Unit) {
    val ctx = LocalContext.current
    Store.version.intValue
    val askSms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.bump()
    }
    val listenerOn = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val smsOn = listOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS)
        .all { ctx.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
    val batteryOn = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Setup and help", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            CheckRow("Notification access", listenerOn, R.drawable.ic_bell) {
                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            CheckRow("Bridge is listening", Store.listenerConnected, R.drawable.ic_wave, "Restart") { restartListener(ctx) }
            CheckRow("SMS allowed", smsOn, R.drawable.ic_sms, "Allow") {
                askSms.launch(arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS))
            }
            CheckRow("Battery unrestricted", batteryOn, R.drawable.ic_battery) {
                ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
            ActionRow("Autostart (Xiaomi)", R.drawable.ic_power, "Open") { KeepAlive.openAutostart(ctx) }
            ActionRow("Switch is greyed out?", R.drawable.ic_lock, "Show me how") { onGuide() }
            ActionRow("Send a test SMS", R.drawable.ic_sms, "Send") {
                Toast.makeText(ctx, Sender.test(ctx), Toast.LENGTH_LONG).show()
            }
            ActionRow("Bridge in App info", R.drawable.ic_open, "Open") { KeepAlive.appInfo(ctx) }
        }
    }
}
