package io.github.hackerxmindset.bridge.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.shortcut.Shortcut

/** One of Bridge's own line icons. It takes the colour of the text around it unless told otherwise. */
@Composable
fun Ico(@DrawableRes id: Int, size: Dp = 22.dp, tint: Color = LocalContentColor.current, gap: Dp = 0.dp) {
    Icon(painterResource(id), contentDescription = null, modifier = Modifier.padding(end = gap).size(size), tint = tint)
}

@Composable
fun ScreenTitle(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ico(icon, size = 28.dp, gap = 12.dp)
        Text(text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Heading(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ico(icon, size = 24.dp, gap = 10.dp)
        Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

/** Icon and text side by side, for inside buttons. */
@Composable
fun IconLabel(@DrawableRes icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Ico(icon, size = 18.dp, gap = 8.dp)
        Text(text)
    }
}

@DrawableRes
fun typeIcon(type: String): Int = when (type) {
    Shortcut.FIND -> R.drawable.ic_speaker
    Shortcut.BATTERY -> R.drawable.ic_battery
    Shortcut.LOCATION -> R.drawable.ic_pin
    Shortcut.MEDIA -> R.drawable.ic_music
    Shortcut.BUTTON -> R.drawable.ic_touch
    Shortcut.BROADCAST -> R.drawable.ic_wave
    Shortcut.OPEN -> R.drawable.ic_open
    else -> R.drawable.ic_key
}
