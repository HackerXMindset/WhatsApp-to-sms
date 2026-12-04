package io.github.hackerxmindset.bridge.ui

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.util.KeepAlive
import kotlinx.coroutines.delay

private class GuideStep(val kind: Int, val title: String, val body: String)

private const val TOGGLE_GREYED = 0
private const val APP_INFO = 1
private const val MENU = 2
private const val CONFIRM = 3
private const val TOGGLE_ON = 4

/**
 * An animated walk-through of "Allow restricted settings", the step Android 13 and newer asks for
 * before an app installed from outside the Play Store may read notifications.
 */
@Composable
fun RestrictedGuide(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val sdk = Build.VERSION.SDK_INT
    val maker = Build.MANUFACTURER.lowercase()
    val xiaomi = maker.contains("xiaomi") || maker.contains("redmi") || maker.contains("poco")
    val samsung = maker.contains("samsung")
    val screenName = if (xiaomi) "Notification read, reply and control" else "Notification access"

    val steps = remember(sdk, screenName) {
        if (sdk < 33) {
            listOf(GuideStep(TOGGLE_ON, "Switch it on", "Open $screenName and switch Bridge on. Then Bridge is listening should show a tick on the Home tab."))
        } else {
            listOf(
                GuideStep(TOGGLE_GREYED, "Tap the greyed switch once", "Open $screenName and tap Bridge's switch. A message says the setting is restricted. This also makes the menu in the next step appear."),
                GuideStep(APP_INFO, "Open Bridge's App info", "Settings, Apps, Bridge. Tap the three dots at the top right."),
                GuideStep(MENU, "Choose Allow restricted settings", "It is in the three-dot menu."),
                GuideStep(CONFIRM, "Tap Allow", "Confirm in the popup."),
                GuideStep(TOGGLE_ON, "Switch it on", "Go back to $screenName and switch Bridge on. Then Bridge is listening should show a tick on the Home tab."),
            )
        }
    }
    var step by remember { mutableIntStateOf(0) }
    // Each step plays for a few seconds, then the next one. Tapping a dot jumps and restarts the timer.
    LaunchedEffect(step) {
        delay(3200)
        step = (step + 1) % steps.size
    }

    AlertDialog(
        onDismissRequest = onClose,
        icon = { Ico(R.drawable.ic_lock, size = 28.dp) },
        title = { Text("Allow restricted settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (sdk < 33) "Your phone runs Android ${Build.VERSION.RELEASE}. This version does not block Bridge, so there is only one step."
                    else "Your phone runs Android ${Build.VERSION.RELEASE}. It blocks notification access for apps installed from outside the Play Store until you allow it once. The steps are the same on Android 13, 14, 15 and 16.",
                    fontSize = 13.sp,
                )
                Box(Modifier.fillMaxWidth().height(190.dp).background(Lcd.bg).border(3.dp, Lcd.ink).padding(12.dp)) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = {
                            (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 4 }) togetherWith fadeOut(tween(200))
                        },
                        label = "guide",
                    ) { s -> MockScreen(steps[s].kind, screenName) }
                }
                Text("${step + 1}. ${steps[step].title}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(steps[step].body, fontSize = 13.sp)
                if (steps.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        steps.indices.forEach { i ->
                            Box(
                                Modifier.size(12.dp)
                                    .background(if (i == step) Lcd.ink else Lcd.dim.copy(alpha = 0.35f), CircleShape)
                                    .clickable { step = i },
                            )
                        }
                    }
                }
                if (xiaomi) Text("Xiaomi, Redmi and POCO also need Autostart switched on. The button is on the Home tab.", fontSize = 12.sp)
                if (samsung) Text("Samsung: if installing or the switch is refused, Auto Blocker may be on. It is under Settings, Security and privacy.", fontSize = 12.sp)
                Text("Only do this for apps you trust: it switches off a safety check for this app.", fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                Text("Notification access")
            }
        },
        dismissButton = {
            Row {
                if (sdk >= 33) TextButton(onClick = { KeepAlive.appInfo(ctx) }) { Text("App info") }
                TextButton(onClick = onClose) { Text("Close") }
            }
        },
    )
}

@Composable
private fun MockScreen(kind: Int, screenName: String) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.9f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "ring",
    )
    when (kind) {
        TOGGLE_GREYED, TOGGLE_ON -> ToggleMock(kind == TOGGLE_ON, screenName, pulse)
        APP_INFO -> AppInfoMock(pulse)
        MENU -> MenuMock(pulse)
        else -> ConfirmMock(pulse)
    }
}

/** A pulsing red ring: "tap here". */
@Composable
private fun TapRing(scale: Float) {
    Box(Modifier.size(36.dp).scale(scale).border(3.dp, Lcd.error, CircleShape))
}

/** A highlight whose border fades in and out with the pulse. */
private fun Modifier.pulseBorder(scale: Float): Modifier {
    val a = ((scale - 0.9f) / 0.4f).coerceIn(0f, 1f)
    return this.border(2.dp, Lcd.error.copy(alpha = a))
}

@Composable
private fun ToggleMock(done: Boolean, screenName: String, pulse: Float) {
    var checked by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        checked = false
        if (done) {
            delay(900)
            checked = true
        }
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(screenName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        HorizontalDivider(color = Lcd.dim)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Bridge", fontSize = 15.sp, color = if (done) Lcd.ink else Lcd.dim)
                if (!done) Text("Restricted setting", fontSize = 11.sp, color = Lcd.dim)
            }
            Box(contentAlignment = Alignment.Center) {
                Switch(checked = checked, onCheckedChange = null, enabled = done)
                if (!checked) TapRing(pulse)
            }
        }
        if (!done) Text("Tap the greyed switch once.", fontSize = 11.sp, color = Lcd.dim)
    }
}

@Composable
private fun AppInfoMock(pulse: Float) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("App info", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Box(contentAlignment = Alignment.Center) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(3) { Box(Modifier.size(4.dp).background(Lcd.ink, CircleShape)) }
                }
                TapRing(pulse)
            }
        }
        HorizontalDivider(color = Lcd.dim)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.logo_mark), contentDescription = null, modifier = Modifier.size(36.dp))
            Text("Bridge", Modifier.padding(start = 10.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Text("Notifications    Permissions    Battery", fontSize = 11.sp, color = Lcd.dim)
    }
}

@Composable
private fun MenuMock(pulse: Float) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.align(Alignment.TopEnd).width(210.dp).background(Lcd.glass).border(2.dp, Lcd.ink).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Uninstall", fontSize = 13.sp, color = Lcd.dim)
            Text("Force stop", fontSize = 13.sp, color = Lcd.dim)
            Text(
                "Allow restricted settings", fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.pulseBorder(pulse).padding(4.dp),
            )
        }
    }
}

@Composable
private fun ConfirmMock(pulse: Float) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth().background(Lcd.glass).border(2.dp, Lcd.ink).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Allow restricted settings?", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("Only for apps you trust.", fontSize = 12.sp, color = Lcd.dim)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("Cancel", fontSize = 13.sp, color = Lcd.dim, modifier = Modifier.padding(8.dp))
                Text("Allow", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.pulseBorder(pulse).padding(8.dp))
            }
        }
    }
}
