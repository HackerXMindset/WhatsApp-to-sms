package io.github.hackerxmindset.bridge.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.shortcut.Shortcut
import io.github.hackerxmindset.bridge.shortcut.ShortcutRunner
import io.github.hackerxmindset.bridge.util.KeepAlive

private val FIND_DURATIONS = listOf(
    0 to "Until I enter the stop code in the app", 60 to "1 minute", 300 to "5 minutes", 900 to "15 minutes", 3600 to "1 hour",
)

private val FIND_BOOSTS = listOf(0 to "Off", 6 to "+6 dB", 12 to "+12 dB", 18 to "+18 dB (loudest)")

private fun describe(ctx: Context, s: Shortcut): String {
    val app = if (s.pkg.isNotEmpty()) ShortcutRunner.appName(ctx, s.pkg) else ""
    val base = when (s.type) {
        Shortcut.MEDIA -> "$app: ${s.param.ifEmpty { "toggle" }}"
        Shortcut.BUTTON -> "$app: press \"${s.param}\""
        Shortcut.OPEN -> "Open $app"
        Shortcut.BROADCAST -> "Signal for Tasker or MacroDroid" + if (app.isNotEmpty()) " ($app)" else ""
        Shortcut.FIND -> {
            val secs = Shortcut.findSeconds(s.param)
            "Find my phone, rings " + when {
                secs != 0 -> "for ${secs / 60} min"
                s.stopCode.isEmpty() -> "until you open Bridge"
                else -> "until you enter the stop code"
            }
        }
        else -> Shortcut.label(s.type)
    }
    return base + (if (s.secret.isNotEmpty()) " (key set)" else "") +
        (if (s.phrase.isNotEmpty()) " (phrase set)" else "")
}

private fun soundName(ctx: Context, uri: String): String {
    if (uri.isEmpty()) return "Default alarm sound"
    val u = Uri.parse(uri)
    return try {
        ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: RingtoneManager.getRingtone(ctx, u)?.getTitle(ctx) ?: "Chosen sound"
    } catch (_: Exception) {
        "Chosen sound"
    }
}

private fun ringtoneIntent(current: String) = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, false)
    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Find my phone sound")
    if (current.isNotEmpty()) putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(current))
}

@Composable
fun KeysScreen() {
    val ctx = LocalContext.current
    Store.version.intValue
    val list = Store.shortcuts().sortedBy { it.code }
    var editing by remember { mutableStateOf<Shortcut?>(null) }
    var adding by remember { mutableStateOf(false) }

    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        Store.bump()
    }
    val fineOn = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val allTime = Build.VERSION.SDK_INT < 29 ||
        ctx.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTitle(R.drawable.ic_key, "Keys")
        Text(
            "Text a code from the keypad phone and Bridge runs its action. Example: text find, or 5. Tap a shortcut to change it.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        list.forEach { s ->
            Row(
                Modifier.fillMaxWidth().clickable { editing = s }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ico(typeIcon(s.type), size = 26.dp, gap = 14.dp)
                Column {
                    Text(s.code, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(describe(ctx, s), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Button(onClick = { adding = true }) { IconLabel(R.drawable.ic_plus, "Add shortcut") }

        if (list.any { it.type == Shortcut.LOCATION }) {
            Text(
                "Location needs permission, and \"Allow all the time\", because the text arrives while Bridge is in the background. In App info choose Permissions, Location.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CheckRow("Location, all the time", fineOn && allTime, R.drawable.ic_pin) {
                if (!fineOn) askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                else KeepAlive.appInfo(ctx)
            }
        }
        if (list.any { it.type == Shortcut.OPEN }) {
            CheckRow("Display over other apps (to open apps)", Settings.canDrawOverlays(ctx), R.drawable.ic_open) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }
        }
    }

    if (adding || editing != null) {
        ShortcutDialog(initial = editing, onDone = { adding = false; editing = null })
    }
}

@Composable
private fun ShortcutDialog(initial: Shortcut?, onDone: () -> Unit) {
    val ctx = LocalContext.current
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var secret by remember { mutableStateOf(initial?.secret ?: "") }
    var phrase by remember { mutableStateOf(initial?.phrase ?: "") }
    var stopCode by remember { mutableStateOf(initial?.stopCode ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: Shortcut.FIND) }
    var pkg by remember { mutableStateOf(initial?.pkg ?: "") }
    var param by remember { mutableStateOf(initial?.param ?: "") }
    var sound by remember { mutableStateOf(Shortcut.findSound(initial?.param ?: "")) }
    var seconds by remember { mutableStateOf(Shortcut.findSeconds(initial?.param ?: "")) }
    var boost by remember { mutableStateOf(Shortcut.findBoost(initial?.param ?: "")) }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val pickRingtone = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        @Suppress("DEPRECATION")
        val u = r.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (u != null) sound = u.toString()
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            sound = u.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (initial == null) "New shortcut" else "Edit shortcut") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isLetterOrDigit).lowercase().take(12) },
                    label = { Text("Code you text") },
                    leadingIcon = { Ico(R.drawable.ic_key) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it.filter(Char::isLetterOrDigit).take(12) },
                    label = { Text("Secret key (optional)") },
                    leadingIcon = { Ico(R.drawable.ic_lock) },
                    supportingText = { Text("Only you know it. Then text: ${code.ifEmpty { "code" }} yourkey") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it.filter { ch -> ch.isLetterOrDigit() || ch == ' ' }.take(60) },
                    label = { Text("Phrase that works from any number (optional)") },
                    leadingIcon = { Ico(R.drawable.ic_wave) },
                    supportingText = {
                        Text("At least 8 characters. Text exactly this from any phone and the action runs. Anyone who knows it can run it, so keep it long and private.")
                    },
                )
                Text("Action", fontWeight = FontWeight.Bold)
                Shortcut.TYPES.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().clickable { type = t; param = "" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = type == t, onClick = { type = t; param = "" })
                        Ico(typeIcon(t), size = 20.dp, gap = 8.dp)
                        Text(Shortcut.label(t), fontSize = 14.sp)
                    }
                }
                if (type == Shortcut.FIND) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ico(R.drawable.ic_music, size = 20.dp, gap = 8.dp)
                        Text("Sound: ${soundName(ctx, sound)}", fontSize = 13.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickRingtone.launch(ringtoneIntent(sound)) }) { Text("Ringtone") }
                        OutlinedButton(onClick = { pickFile.launch(arrayOf("audio/*")) }) { Text("File") }
                        if (sound.isNotEmpty()) TextButton(onClick = { sound = "" }) { Text("Default") }
                    }
                    Text("How long it rings", fontWeight = FontWeight.Bold)
                    FIND_DURATIONS.forEach { (secs, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { seconds = secs },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = seconds == secs, onClick = { seconds = secs })
                            Text(label, fontSize = 14.sp)
                        }
                    }
                    OutlinedTextField(
                        value = stopCode,
                        onValueChange = { stopCode = it.filter(Char::isLetterOrDigit).take(12) },
                        label = { Text("Stop code (asked in the app)") },
                        leadingIcon = { Ico(R.drawable.ic_lock) },
                        supportingText = {
                            Text("While it rings, opening Bridge shows a popup that asks for this code. Without one, opening Bridge stops the ringing.")
                        },
                        singleLine = true,
                    )
                    Text("Extra loudness", fontWeight = FontWeight.Bold)
                    FIND_BOOSTS.forEach { (db, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { boost = db },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = boost == db, onClick = { boost = db })
                            Text(label, fontSize = 14.sp)
                        }
                    }
                    Text(
                        "On top of the alarm volume, which Bridge sets to maximum, played on the phone's own speaker. Hold the phone away from your ear when you try it.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = {
                        try {
                            ShortcutRunner.ring(ctx, sound, 5, boost, "")
                        } catch (_: Throwable) {
                            error = "Could not play that sound"
                        }
                    }) { IconLabel(R.drawable.ic_speaker, "Try it for 5 seconds") }
                    Text(
                        "You can also silence it by sending the same text again. Also switch Autostart on from the Home tab so Android does not stop Bridge while it rings.",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (Shortcut.usesApp(type)) {
                    OutlinedButton(onClick = { picking = true }) {
                        Text(
                            if (pkg.isEmpty()) (if (Shortcut.requiresApp(type)) "Choose app" else "Send to one app only (optional)")
                            else ShortcutRunner.appName(ctx, pkg),
                        )
                    }
                }
                if (type == Shortcut.MEDIA) {
                    Shortcut.MEDIA_ACTIONS.forEach { m ->
                        Row(Modifier.fillMaxWidth().clickable { param = m }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = param.ifEmpty { "toggle" } == m, onClick = { param = m })
                            Text(m, fontSize = 14.sp)
                        }
                    }
                }
                if (type == Shortcut.BUTTON) {
                    OutlinedTextField(
                        value = param, onValueChange = { param = it },
                        label = { Text("Button text, e.g. Snooze") }, singleLine = true,
                    )
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val c = code.trim().lowercase()
                val renamed = initial == null || !c.equals(initial.code, true)
                val isFind = type == Shortcut.FIND
                error = when {
                    c.isEmpty() -> "Type a code"
                    phrase.isNotBlank() && phrase.trim().length < 8 -> "The phrase needs at least 8 characters"
                    phrase.isNotBlank() && Store.shortcuts().any {
                        !it.code.equals(initial?.code ?: "", true) && it.phrase.isNotEmpty() &&
                            Shortcut.normalizePhrase(it.phrase) == Shortcut.normalizePhrase(phrase)
                    } -> "Another shortcut already uses that phrase"
                    c in Shortcut.RESERVED -> "That word is already a Bridge command"
                    renamed && Store.shortcuts().any { it.code.equals(c, true) } -> "That code is already used"
                    isFind && stopCode.isNotBlank() && stopCode.length < 4 -> "The stop code needs at least 4 characters"
                    isFind && seconds == 0 && stopCode.isBlank() -> "Set a stop code, or pick a time"
                    Shortcut.requiresApp(type) && pkg.isEmpty() -> "Choose an app"
                    type == Shortcut.BUTTON && param.isBlank() -> "Type the button's text"
                    else -> ""
                }
                if (error.isEmpty()) {
                    val p = when (type) {
                        Shortcut.MEDIA -> param.ifEmpty { "toggle" }
                        Shortcut.BUTTON -> param.trim()
                        Shortcut.FIND -> Shortcut.findParam(seconds, boost, sound)
                        else -> ""
                    }
                    if (initial != null && renamed) Store.removeShortcut(initial.code)
                    Store.putShortcut(
                        Shortcut(
                            c, type, if (Shortcut.usesApp(type)) pkg else "", p, secret, phrase.trim(),
                            if (isFind) stopCode else "",
                        )
                    )
                    onDone()
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) {
                    TextButton(onClick = { Store.removeShortcut(initial.code); onDone() }) { Text("Delete") }
                }
                TextButton(onClick = onDone) { Text("Cancel") }
            }
        },
    )

    if (picking) AppPicker(onPick = { pkg = it; picking = false }, onDismiss = { picking = false })
}

@Composable
private fun AppPicker(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val apps = remember {
        val pm = ctx.packageManager
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose app") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(apps, key = { it.first }) { (pkg, label) ->
                    Text(label, Modifier.fillMaxWidth().clickable { onPick(pkg) }.padding(vertical = 10.dp), fontSize = 15.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
