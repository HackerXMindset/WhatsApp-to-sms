package io.github.hackerxmindset.bridge.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.core.LogEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PageTitle(title: String, sub: String? = null) {
    Column {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Lcd.ink)
        if (sub != null) Text(sub, fontSize = 15.sp, color = Lcd.dim, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Lcd.dim,
    )
}

/** A white rounded card. */
@Composable
fun Panel(modifier: Modifier = Modifier, pad: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier.fillMaxWidth().background(Color.White, shape).border(1.dp, Lcd.line, shape).padding(pad),
        content = content,
    )
}

@Composable
fun CircleIcon(@DrawableRes icon: Int, size: Dp = 44.dp, bg: Color = Lcd.tint, tint: Color = Lcd.ink) {
    Box(Modifier.size(size).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Ico(icon, size = size * 0.5f, tint = tint)
    }
}

/** A shortcut code or other literal text, in monospace on a soft green chip. */
@Composable
fun CodeChip(text: String) {
    Text(
        text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Lcd.ink,
        modifier = Modifier.background(Lcd.tint, RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.height(44.dp).clip(shape).background(if (selected) Lcd.ink else Color.White, shape)
            .border(1.5.dp, if (selected) Lcd.ink else Lcd.line, shape)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = if (selected) Lcd.bg else Lcd.ink)
    }
}

@Composable
fun PrimaryButton(
    text: String, modifier: Modifier = Modifier, icon: Int? = null, compact: Boolean = false, onClick: () -> Unit,
) {
    Button(
        onClick = onClick, modifier = modifier.height(if (compact) 44.dp else 52.dp), shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Lcd.ink, contentColor = Lcd.bg),
    ) {
        if (icon != null) Ico(icon, size = 20.dp, gap = 8.dp)
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 14.sp else 16.sp)
    }
}

@Composable
fun OutlineButton(
    text: String, modifier: Modifier = Modifier, icon: Int? = null, compact: Boolean = false, onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.height(if (compact) 44.dp else 52.dp), shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.5.dp, Lcd.ink), colors = ButtonDefaults.outlinedButtonColors(contentColor = Lcd.ink),
    ) {
        if (icon != null) Ico(icon, size = 20.dp, gap = 8.dp)
        Text(text, fontWeight = FontWeight.SemiBold, fontSize = if (compact) 14.sp else 16.sp)
    }
}

/** Icon, label, then a tick when it is fine or a button to fix it. */
@Composable
fun CheckRow(label: String, ok: Boolean, icon: Int, fixText: String = "Fix", fix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(icon, size = 40.dp)
        Text(label, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        if (ok) Ico(R.drawable.ic_check, size = 26.dp, tint = Lcd.ok) else PrimaryButton(fixText, compact = true, onClick = fix)
    }
}

@Composable
fun ActionRow(label: String, icon: Int, buttonText: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(icon, size = 40.dp)
        Text(label, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 15.sp, fontWeight = FontWeight.Medium)
        OutlineButton(buttonText, compact = true, onClick = onClick)
    }
}

/** A white card of rows with hairlines between them. */
@Composable
fun SettingGroup(label: String, rows: List<@Composable () -> Unit>) {
    SectionLabel(label)
    Panel(pad = 0.dp) {
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = Lcd.line)
            row()
        }
    }
}

@Composable
fun SettingRow(label: String, value: String? = null, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val base = Modifier.fillMaxWidth().heightIn(min = 54.dp)
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f).padding(vertical = 12.dp), fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (value != null) Text(value, fontSize = 15.sp, color = Lcd.dim, modifier = Modifier.padding(start = 8.dp, end = 4.dp))
        if (trailing != null) trailing() else if (onClick != null) Ico(R.drawable.ic_chev, size = 20.dp, tint = Lcd.dim)
    }
}

@Composable
fun SwitchRow(label: String, on: Boolean, change: (Boolean) -> Unit) {
    SettingRow(label, onClick = { change(!on) }, trailing = { Switch(checked = on, onCheckedChange = change) })
}

/** A small popup with one text field. */
@Composable
fun EditDialog(
    title: String, initial: String, keyboard: KeyboardType, hint: String? = null,
    onSave: (String) -> Unit, onClose: () -> Unit,
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = v, onValueChange = { v = it }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboard), shape = RoundedCornerShape(16.dp),
                supportingText = { if (hint != null) Text(hint) },
            )
        },
        confirmButton = { TextButton(onClick = { onSave(v); onClose() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}

/** One line of the activity list: status icon, who, what, when. */
@Composable
fun ActivityRow(e: LogEntry) {
    val bad = e.result.startsWith("failed") || e.result.startsWith("no sign") ||
        e.result.startsWith("not sure") || e.result == "wrong key" || e.result.startsWith("reply failed")
    val good = e.result == "sent" || e.result == "ran" || e.result.startsWith("reply confirmed") ||
        e.result.startsWith("reply probably")
    val showResult = bad || e.text.isEmpty()
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleIcon(
            when {
                bad -> R.drawable.ic_alert
                e.chat.startsWith("Call:") -> R.drawable.ic_phone
                good -> R.drawable.ic_check
                else -> R.drawable.ic_log
            },
            bg = if (bad) Color(0xFFF6E2DC) else Lcd.tint,
            tint = when {
                bad -> Lcd.error
                good -> Lcd.ok
                else -> Lcd.dim
            },
        )
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(e.chat, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (showResult) e.result else e.text,
                fontSize = 13.sp, color = if (bad) Lcd.error else Lcd.dim,
                fontFamily = if (showResult) FontFamily.Default else FontFamily.Monospace,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(shortTime(e.time), fontSize = 13.sp, color = Lcd.dim)
    }
}

fun shortTime(t: Long): String {
    val mins = (System.currentTimeMillis() - t) / 60_000
    return when {
        mins < 1 -> "now"
        mins < 60 -> "$mins min"
        mins < 24 * 60 -> "${mins / 60} h"
        else -> Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM"))
    }
}

fun dayLabel(t: Long): String {
    val d = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (d) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> d.format(DateTimeFormatter.ofPattern("d MMM"))
    }
}
