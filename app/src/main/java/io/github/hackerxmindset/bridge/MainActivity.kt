package io.github.hackerxmindset.bridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.hackerxmindset.bridge.core.Store
import io.github.hackerxmindset.bridge.shortcut.ShortcutRunner
import io.github.hackerxmindset.bridge.ui.BridgeTheme
import io.github.hackerxmindset.bridge.ui.ActivityScreen
import io.github.hackerxmindset.bridge.ui.ChatsScreen
import io.github.hackerxmindset.bridge.ui.HomeScreen
import io.github.hackerxmindset.bridge.ui.Ico
import io.github.hackerxmindset.bridge.ui.KeysScreen
import io.github.hackerxmindset.bridge.ui.Lcd
import io.github.hackerxmindset.bridge.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BridgeTheme {
                RingGate()
                var tab by remember { mutableIntStateOf(0) }
                var showActivity by remember { mutableStateOf(false) }
                val tabs = listOf(
                    "Home" to R.drawable.ic_home,
                    "Chats" to R.drawable.ic_chat,
                    "Keys" to R.drawable.ic_key,
                    "Settings" to R.drawable.ic_sliders,
                )
                if (showActivity) {
                    BackHandler { showActivity = false }
                    Box(Modifier.fillMaxSize().background(Lcd.bg)) { ActivityScreen(onBack = { showActivity = false }) }
                } else {
                    Scaffold(
                        containerColor = Lcd.bg,
                        bottomBar = {
                            NavigationBar(containerColor = Color.White) {
                                tabs.forEachIndexed { i, (label, icon) ->
                                    NavigationBarItem(
                                        selected = tab == i,
                                        onClick = { tab = i },
                                        icon = { Ico(icon, size = 24.dp) },
                                        label = { Text(label, fontWeight = if (tab == i) FontWeight.SemiBold else FontWeight.Medium) },
                                    )
                                }
                            }
                        },
                    ) { pad ->
                        Box(Modifier.padding(pad)) {
                            when (tab) {
                                0 -> HomeScreen(onSeeAll = { showActivity = true })
                                1 -> ChatsScreen()
                                2 -> KeysScreen()
                                else -> SettingsScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    // Coming back from the system settings screens re-checks the permissions.
    override fun onResume() {
        super.onResume()
        // Find my phone with no stop code: opening Bridge silences it. With a code, RingGate asks for it.
        if (ShortcutRunner.ringing.value == "") ShortcutRunner.stopFind()
        Store.bump()
    }
}

/** While find my phone rings with a stop code set, this popup blocks the app until the right code is typed. */
@Composable
private fun RingGate() {
    val stop = ShortcutRunner.ringing.value
    if (stop.isNullOrEmpty()) return
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var fails by remember { mutableIntStateOf(0) }
    var lockedUntil by remember { mutableLongStateOf(0L) }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = { Ico(R.drawable.ic_speaker, size = 30.dp) },
        title = { Text("Your phone is ringing") },
        text = {
            Column {
                Text("Enter the stop code to silence it.", fontSize = 14.sp)
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.filter(Char::isLetterOrDigit).take(12); message = "" },
                    label = { Text("Stop code") },
                    leadingIcon = { Ico(R.drawable.ic_lock) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (message.isNotEmpty()) {
                    Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val now = System.currentTimeMillis()
                if (now < lockedUntil) {
                    message = "Too many tries. Wait ${(lockedUntil - now) / 1000 + 1} s."
                } else if (code.equals(stop, ignoreCase = true)) {
                    code = ""
                    message = ""
                    ShortcutRunner.stopFind()
                } else {
                    fails++
                    code = ""
                    if (fails >= 3) {
                        lockedUntil = now + 30_000L * (fails - 2)
                        message = "Wrong code. Locked for ${30 * (fails - 2)} s."
                    } else {
                        message = "Wrong code."
                    }
                }
            }) { Text("Stop ringing") }
        },
    )
}
