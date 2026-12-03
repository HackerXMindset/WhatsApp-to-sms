package io.github.hackerxmindset.bridge.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** Palette taken from a feature-phone LCD: green-grey glass, dark ink. */
object Lcd {
    val bg = Color(0xFFC3CF9A)
    val panel = Color(0xFFB3C088)
    val glass = Color(0xFFA9BA7C)
    val ink = Color(0xFF1F2814)
    val dim = Color(0xFF4D5E33)
    val error = Color(0xFF8B2E1F)
}

private val scheme = lightColorScheme(
    primary = Lcd.ink, onPrimary = Lcd.bg,
    secondary = Lcd.dim, onSecondary = Lcd.bg,
    secondaryContainer = Lcd.glass, onSecondaryContainer = Lcd.ink,
    background = Lcd.bg, onBackground = Lcd.ink,
    surface = Lcd.bg, onSurface = Lcd.ink,
    surfaceVariant = Lcd.panel, onSurfaceVariant = Lcd.dim,
    surfaceContainerLowest = Lcd.bg, surfaceContainerLow = Lcd.bg,
    surfaceContainer = Lcd.panel, surfaceContainerHigh = Lcd.panel,
    surfaceContainerHighest = Lcd.panel,
    outline = Lcd.dim, outlineVariant = Color(0xFF8FA064),
    error = Lcd.error, onError = Lcd.bg,
)

private fun mono(t: Typography): Typography {
    val f = FontFamily.Monospace
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = f),
        displayMedium = t.displayMedium.copy(fontFamily = f),
        displaySmall = t.displaySmall.copy(fontFamily = f),
        headlineLarge = t.headlineLarge.copy(fontFamily = f),
        headlineMedium = t.headlineMedium.copy(fontFamily = f),
        headlineSmall = t.headlineSmall.copy(fontFamily = f),
        titleLarge = t.titleLarge.copy(fontFamily = f),
        titleMedium = t.titleMedium.copy(fontFamily = f),
        titleSmall = t.titleSmall.copy(fontFamily = f),
        bodyLarge = t.bodyLarge.copy(fontFamily = f),
        bodyMedium = t.bodyMedium.copy(fontFamily = f),
        bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f),
        labelMedium = t.labelMedium.copy(fontFamily = f),
        labelSmall = t.labelSmall.copy(fontFamily = f),
    )
}

@Composable
fun BridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = mono(Typography()), content = content)
}
