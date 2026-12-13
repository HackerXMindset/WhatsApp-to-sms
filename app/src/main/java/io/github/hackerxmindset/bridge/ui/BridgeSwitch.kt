package io.github.hackerxmindset.bridge.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Bridge's own on/off switch. The thumb slides and the track changes colour over a quarter of a second, with a
 * light tap you can feel, so a change is never missed. It moves the moment you touch it, not when the setting is saved.
 */
@Composable
fun BridgeSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, big: Boolean = false) {
    var shown by remember(checked) { mutableStateOf(checked) }
    val haptic = LocalHapticFeedback.current
    val w = if (big) 64.dp else 52.dp
    val h = if (big) 38.dp else 32.dp
    val k = if (big) 30.dp else 24.dp
    val pad = (h - k) / 2
    val thumbX by animateDpAsState(if (shown) w - k - pad else pad, tween(260), label = "thumb")
    val track by animateColorAsState(if (shown) Lcd.ink else Color(0xFFCFCDBE), tween(260), label = "track")

    Box(
        modifier.size(w + 8.dp, 48.dp).toggleable(
            value = shown,
            role = Role.Switch,
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onValueChange = {
                shown = it
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            },
        ),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(w, h).background(track, RoundedCornerShape(h / 2))) {
            Box(Modifier.offset(x = thumbX, y = pad).size(k).background(Color.White, CircleShape))
        }
    }
}
