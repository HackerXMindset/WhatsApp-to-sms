package dev.nokiabridge.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import dev.nokiabridge.core.Store
import dev.nokiabridge.shortcut.Shortcut
import dev.nokiabridge.shortcut.ShortcutRunner

private fun describe(ctx: Context, s: Shortcut): String {
    val app = if (s.pkg.isNotEmpty()) ShortcutRunner.appName(ctx, s.pkg) else ""
    return when (s.type) {
        Shortcut.MEDIA -> "$app: ${s.param.ifEmpty { "toggle" }}"
        Shortcut.BUTTON -> "$app: press \"${s.param}\""
        Shortcut.OPEN -> "Open $app"
        Shortcut.BROADCAST -> "Signal for Tasker or MacroDroid" + if (app.isNotEmpty()) " ($app)" else ""
        else -> Shortcut.label(s.type)
    }
}

private fun openAppInfo(ctx: Context) {
    ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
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
        Text("Keys", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Text a code from the Nokia and Bridge runs its action. Example: text find, or 5.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        list.forEach { s ->
            Column(Modifier.fillMaxWidth().clickable { editing = s }.padding(vertical = 8.dp)) {
                Text(s.code, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(describe(ctx, s), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Button(onClick = { adding = true }) { Text("Add shortcut") }

        if (list.any { it.type == Shortcut.LOCATION }) {
            Text("Location needs permission, and \"Allow all the time\", because the text arrives while Bridge is in the background. In App info choose Permissions, Location.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            CheckRow("Location, all the time", fineOn && allTime) {
                if (!fineOn) askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                else openAppInfo(ctx)
            }
        }
        if (list.any { it.type == Shortcut.OPEN }) {
            CheckRow("Display over other apps (to open apps)", Settings.canDrawOverlays(ctx)) {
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
    var type by remember { mutableStateOf(initial?.type ?: Shortcut.FIND) }
    var pkg by remember { mutableStateOf(initial?.pkg ?: "") }
    var param by remember { mutableStateOf(initial?.param ?: "") }
    var picking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (initial == null) "New shortcut" else "Edit shortcut") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isLetterOrDigit).lowercase().take(12) },
                    label = { Text("Code you text") },
                    singleLine = true,
                    enabled = initial == null,
                )
                Text("Action", fontWeight = FontWeight.Bold)
                Shortcut.TYPES.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().clickable { type = t; param = "" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = type == t, onClick = { type = t; param = "" })
                        Text(Shortcut.label(t), fontSize = 14.sp)
                    }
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
                error = when {
                    c.isEmpty() -> "Type a code"
                    c in Shortcut.RESERVED -> "That word is already a Bridge command"
                    initial == null && Store.shortcuts().any { it.code.equals(c, true) } -> "That code is already used"
                    Shortcut.requiresApp(type) && pkg.isEmpty() -> "Choose an app"
                    type == Shortcut.BUTTON && param.isBlank() -> "Type the button's text"
                    else -> ""
                }
                if (error.isEmpty()) {
                    val p = when (type) {
                        Shortcut.MEDIA -> param.ifEmpty { "toggle" }
                        Shortcut.BUTTON -> param.trim()
                        else -> ""
                    }
                    Store.putShortcut(Shortcut(c, type, if (Shortcut.usesApp(type)) pkg else "", p))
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
