package io.github.hackerxmindset.bridge.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Bridge's palette: warm paper, white cards, dark ink, and one soft LCD green. */
object Lcd {
    val bg = Color(0xFFF6F5EF)      // paper
    val panel = Color.White
    val glass = Color(0xFFC3CF9A)   // the LCD green, used for the hero card
    val ink = Color(0xFF1F2814)
    val dim = Color(0xFF5C6552)
    val sub = Color(0xFF34402A)     // text on the green card
    val tint = Color(0xFFE7ECD2)    // soft green behind icons
    val line = Color(0xFFE3E1D4)
    val ok = Color(0xFF2F6B2F)
    val warn = Color(0xFF8A5A00)
    val error = Color(0xFFA3361F)
    val fieldBg = Color(0xFFE9E7DA)
}

private val scheme = lightColorScheme(
    primary = Lcd.ink, onPrimary = Lcd.bg,
    secondary = Lcd.dim, onSecondary = Color.White,
    secondaryContainer = Lcd.tint, onSecondaryContainer = Lcd.ink,
    background = Lcd.bg, onBackground = Lcd.ink,
    surface = Lcd.bg, onSurface = Lcd.ink,
    surfaceVariant = Lcd.fieldBg, onSurfaceVariant = Lcd.dim,
    surfaceContainerLowest = Color.White, surfaceContainerLow = Lcd.bg,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Lcd.fieldBg,
    outline = Color(0xFFA9A79A), outlineVariant = Lcd.line,
    error = Lcd.error, onError = Color.White,
)

@Composable
fun BridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
