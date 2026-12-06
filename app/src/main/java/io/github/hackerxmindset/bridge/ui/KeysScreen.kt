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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.shortcut.Shortcut
import io.github.hackerxmindset.bridge.shortcut.ShortcutRunner
import io.github.hackerxmindset.bridge.util.KeepAlive

private val FIND_DURATIONS = listOf(
    0 to "Until I enter the code", 60 to "1 min", 300 to "5 min", 900 to "15 min", 3600 to "1 hour",
)

private val FIND_BOOSTS = listOf(0 to "Off", 6 to "+6 dB", 12 to "+12 dB", 18 to "Max")

private fun describe(ctx: Context, s: Shortcut): String {
    val app = if (s.pkg.isNotEmpty()) ShortcutRunner.appName(ctx, s.pkg) else ""
    val base = when (s.type) {
        Shortcut.MEDIA -> "$app: ${s.param.ifEmpty { "toggle" }}"
        Shortcut.BUTTON -> "$app: press \"${s.param}\""
        Shortcut.OPEN -> "Open $app"
        Shortcut.BROADCAST -> "Signal for Tasker or MacroDroid" + if (app.isNotEmpty()) " ($app)" else ""
        Shortcut.FIND -> {
            val secs = Shortcut.findSeconds(s.param)
            "Rings loudly " + when {
                secs != 0 -> "for ${secs / 60} min"
                s.stopCode.isEmpty() -> "until you open Bridge"
                else -> "until you enter the stop code"
            }
        }
        else -> Shortcut.label(s.type)
    }
    return base + (if (s.secret.isNotEmpty()) ", key set" else "") + (if (s.phrase.isNotEmpty()) ", phrase set" else "")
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
    val needsLocation = list.any { it.type == Shortcut.LOCATION }
    val needsOverlay = list.any { it.type == Shortcut.OPEN }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PageTitle("Keys", "Text a code to your Android to make it do something.")
            Spacer(Modifier.height(2.dp))
            list.forEach { s -> KeyCard(ctx, s) { editing = s } }
            if (needsLocation || needsOverlay) {
                Panel(Modifier.padding(top = 6.dp)) {
                    if (needsLocation) {
                        Text(
                            "Location needs permission, and \"Allow all the time\", because the text arrives while Bridge is in the background. In App info choose Permissions, Location.",
                            fontSize = 13.sp, color = Lcd.dim, modifier = Modifier.padding(bottom = 6.dp),
                        )
                        CheckRow("Location, all the time", fineOn && allTime, R.drawable.ic_pin) {
                            if (!fineOn) askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            else KeepAlive.appInfo(ctx)
                        }
                    }
                    if (needsOverlay) {
                        CheckRow("Display over other apps", Settings.canDrawOverlays(ctx), R.drawable.ic_open) {
                            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
            containerColor = Lcd.ink, contentColor = Lcd.bg, shape = RoundedCornerShape(28.dp),
        ) {
            Ico(R.drawable.ic_plus, size = 22.dp, gap = 8.dp)
            Text("Add shortcut", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }

    if (adding || editing != null) {
        ShortcutSheet(initial = editing, onDone = { adding = false; editing = null })
    }
}

@Composable
private fun KeyCard(ctx: Context, s: Shortcut, onClick: () -> Unit) {
    Panel(Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIcon(typeIcon(s.type))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                CodeChip(s.code)
                Text(describe(ctx, s), fontSize = 14.sp, color = Lcd.dim, modifier = Modifier.padding(top = 7.dp))
            }
            Ico(R.drawable.ic_chev, size = 20.dp, tint = Lcd.dim)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ShortcutSheet(initial: Shortcut?, onDone: () -> Unit) {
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
    var more by remember { mutableStateOf((initial?.secret ?: "").isNotEmpty() || (initial?.phrase ?: "").isNotEmpty()) }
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
    val field = RoundedCornerShape(16.dp)

    ModalBottomSheet(
        onDismissRequest = onDone,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(typeIcon(type))
                Text(
                    if (initial == null) "New shortcut" else Shortcut.label(type),
                    Modifier.weight(1f).padding(start = 12.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold,
                )
            }
            OutlinedTextField(
                value = code, onValueChange = { code = it.filter(Char::isLetterOrDigit).lowercase().take(12) },
                label = { Text("Code you text") }, leadingIcon = { Ico(R.drawable.ic_key) },
                singleLine = true, shape = field, modifier = Modifier.fillMaxWidth(),
            )

            if (initial == null) {
                SectionLabel("Action", Modifier.padding(top = 4.dp))
                Shortcut.TYPES.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().clickable { type = t; param = "" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = type == t, onClick = { type = t; param = "" })
                        Ico(typeIcon(t), size = 20.dp, gap = 10.dp)
                        Text(Shortcut.label(t), fontSize = 15.sp)
                    }
                }
            }

            if (type == Shortcut.FIND) {
                SectionLabel("Sound", Modifier.padding(top = 4.dp, bottom = 0.dp))
                Row(
                    Modifier.fillMaxWidth().border(1.dp, Lcd.line, field).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Ico(R.drawable.ic_music, size = 20.dp, gap = 10.dp)
                    Text(soundName(ctx, sound), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Chip("Ringtone", false) { pickRingtone.launch(ringtoneIntent(sound)) }
                    Chip("File", false) { pickFile.launch(arrayOf("audio/*")) }
                    if (sound.isNotEmpty()) Chip("Default", false) { sound = "" }
                }
                SectionLabel("Rings", Modifier.padding(top = 4.dp, bottom = 0.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FIND_DURATIONS.forEach { (secs, label) -> Chip(label, seconds == secs) { seconds = secs } }
                }
                OutlinedTextField(
                    value = stopCode, onValueChange = { stopCode = it.filter(Char::isLetterOrDigit).take(12) },
                    label = { Text("Stop code") }, leadingIcon = { Ico(R.drawable.ic_lock) },
                    supportingText = { Text("Opening Bridge while it rings asks for this code. Without one, opening Bridge stops it.") },
                    singleLine = true, shape = field, modifier = Modifier.fillMaxWidth(),
                )
                SectionLabel("Loudness", Modifier.padding(top = 4.dp, bottom = 0.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FIND_BOOSTS.forEach { (db, label) -> Chip(label, boost == db) { boost = db } }
                }
                Text(
                    "On top of the alarm volume, which Bridge sets to maximum, on the phone's own speaker. Hold the phone away from your ear when you try it.",
                    fontSize = 12.sp, color = Lcd.dim,
                )
                OutlineButton("Try it for 5 seconds", Modifier.fillMaxWidth(), icon = R.drawable.ic_speaker) {
                    try {
                        ShortcutRunner.ring(ctx, sound, 5, boost, "")
                    } catch (_: Throwable) {
                        error = "Could not play that sound"
                    }
                }
                Text(
                    "You can also silence it by sending the same text again. Switch Autostart on under Settings, Setup and help, so Android does not stop Bridge while it rings.",
                    fontSize = 12.sp, color = Lcd.dim,
                )
            }

            if (Shortcut.usesApp(type)) {
                OutlineButton(
                    if (pkg.isEmpty()) (if (Shortcut.requiresApp(type)) "Choose app" else "Send to one app only (optional)")
                    else ShortcutRunner.appName(ctx, pkg),
                    Modifier.fillMaxWidth(),
                ) { picking = true }
            }
            if (type == Shortcut.MEDIA) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Shortcut.MEDIA_ACTIONS.forEach { m -> Chip(m, param.ifEmpty { "toggle" } == m) { param = m } }
                }
            }
            if (type == Shortcut.BUTTON) {
                OutlinedTextField(
                    value = param, onValueChange = { param = it },
                    label = { Text("Button text, e.g. Snooze") }, singleLine = true, shape = field,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                Modifier.fillMaxWidth().clickable { more = !more }.heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("More protection", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Key, phrase", fontSize = 13.sp, color = Lcd.dim, modifier = Modifier.padding(end = 6.dp))
                Box(Modifier.rotate(if (more) 90f else 0f)) { Ico(R.drawable.ic_chev, size = 20.dp, tint = Lcd.dim) }
            }
            if (more) {
                OutlinedTextField(
                    value = secret, onValueChange = { secret = it.filter(Char::isLetterOrDigit).take(12) },
                    label = { Text("Secret key (optional)") }, leadingIcon = { Ico(R.drawable.ic_lock) },
                    supportingText = { Text("Only you know it. Then text: ${code.ifEmpty { "code" }} yourkey") },
                    singleLine = true, shape = field, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phrase, onValueChange = { phrase = it.filter { ch -> ch.isLetterOrDigit() || ch == ' ' }.take(60) },
                    label = { Text("Phrase that works from any number") }, leadingIcon = { Ico(R.drawable.ic_wave) },
                    supportingText = {
                        Text("At least 8 characters. Text exactly this from any phone and the action runs. Anyone who knows it can run it, so keep it long and private.")
                    },
                    shape = field, modifier = Modifier.fillMaxWidth(),
                )
            }

            if (error.isNotEmpty()) Text(error, color = Lcd.error, fontSize = 14.sp)
            PrimaryButton("Save", Modifier.fillMaxWidth().padding(top = 6.dp)) {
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
            }
            if (initial != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { Store.removeShortcut(initial.code); onDone() }) {
                        Text("Delete shortcut", color = Lcd.error, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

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
                    Text(label, Modifier.fillMaxWidth().clickable { onPick(pkg) }.padding(vertical = 12.dp), fontSize = 15.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
