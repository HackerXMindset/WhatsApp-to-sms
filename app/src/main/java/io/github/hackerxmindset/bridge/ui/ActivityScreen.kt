package io.github.hackerxmindset.bridge.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.core.Store

@Composable
fun ActivityScreen(onBack: () -> Unit) {
    Store.version.intValue
    val entries = Store.log()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 12.dp, top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) { Ico(R.drawable.ic_back, size = 24.dp) }
            Text("Activity", Modifier.weight(1f).padding(start = 4.dp), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { Store.clearLog() }) { Text("Clear", fontWeight = FontWeight.SemiBold, color = Lcd.ink) }
        }
        if (entries.isEmpty()) {
            Text(
                "Nothing yet. Send a test message from Home to check the link.",
                Modifier.padding(22.dp), fontSize = 14.sp, color = Lcd.dim,
            )
        }
        LazyColumn(Modifier.padding(horizontal = 22.dp)) {
            var last = ""
            entries.forEach { e ->
                val day = dayLabel(e.time)
                if (day != last) {
                    item(key = "day-$day") { SectionLabel(day) }
                    last = day
                }
                item(key = e.id) { ActivityRow(e) }
            }
        }
    }
}
