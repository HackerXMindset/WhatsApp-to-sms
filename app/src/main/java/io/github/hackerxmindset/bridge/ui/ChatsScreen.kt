package io.github.hackerxmindset.bridge.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.hackerxmindset.bridge.R
import io.github.hackerxmindset.bridge.capture.Apps
import io.github.hackerxmindset.bridge.core.Chat
import io.github.hackerxmindset.bridge.core.Store

@Composable
fun ChatsScreen() {
    Store.version.intValue
    var filter by remember { mutableIntStateOf(0) }
    val current = Store.chats()
    // The order is fixed while this tab is open, so a chat stays where it is when you switch it, instead of jumping away.
    val order = remember { current.sortedWith(compareByDescending<Chat> { it.enabled }.thenByDescending { it.lastSeen }).map { it.id } }
    val byId = current.associateBy { it.id }
    val all = current.filter { it.id !in order }.sortedByDescending { it.lastSeen } + order.mapNotNull { byId[it] }
    val chats = when (filter) {
        1 -> all.filter { it.app == Apps.WHATSAPP }
        2 -> all.filter { it.app == Apps.TELEGRAM }
        else -> all
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 8.dp)) {
            PageTitle("Chats", "On means it goes to your keypad phone.")
            Box(Modifier.padding(top = 20.dp)) { Segmented(listOf("All", "WhatsApp", "Telegram"), filter) { filter = it } }
        }
        if (chats.isEmpty()) {
            Text(
                if (all.isEmpty()) "No chats yet. A chat shows up here the first time it sends you a WhatsApp or Telegram message while notification access is on."
                else "No chats here yet.",
                Modifier.padding(horizontal = 22.dp, vertical = 12.dp), fontSize = 14.sp, color = Lcd.dim,
            )
        }
        LazyColumn(Modifier.padding(horizontal = 22.dp)) {
            items(chats, key = { it.id }) { ChatRow(it, Modifier.animateItem()) }
        }
    }
}

@Composable
private fun Segmented(items: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().background(Lcd.fieldBg, RoundedCornerShape(24.dp)).padding(4.dp)) {
        items.forEachIndexed { i, label ->
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp))
                    .background(if (i == selected) Color.White else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, fontSize = 14.sp, fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (i == selected) Lcd.ink else Lcd.dim,
                )
            }
        }
    }
}

@Composable
private fun Avatar(c: Chat) {
    Box(Modifier.size(46.dp)) {
        Box(Modifier.size(46.dp).background(Lcd.tint, CircleShape), contentAlignment = Alignment.Center) {
            Text(c.title.take(1).uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Lcd.ink)
        }
        Box(
            Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp).size(20.dp)
                .background(Color.White, CircleShape).border(1.dp, Lcd.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) { Ico(if (c.app == Apps.TELEGRAM) R.drawable.ic_plane else R.drawable.ic_chat, size = 12.dp) }
    }
}

@Composable
private fun ChatRow(c: Chat, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    var block by remember(c.id) { mutableStateOf(c.block) }
    Column(modifier.fillMaxWidth().clickable { open = !open }) {
        Row(Modifier.heightIn(min = 66.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(c.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "${c.app}" + (if (c.isGroup) ", group" else "") + (if (c.block.isNotBlank()) ", blocks: ${c.block}" else ""),
                    fontSize = 13.sp, color = Lcd.dim, modifier = Modifier.padding(top = 2.dp),
                )
            }
            BridgeSwitch(checked = c.enabled, onCheckedChange = { Store.setEnabled(c.id, it) })
        }
        if (open) {
            OutlinedTextField(
                value = block,
                onValueChange = { block = it; Store.setBlock(c.id, it) },
                label = { Text("Don't forward messages containing") },
                supportingText = { Text("Words separated by commas") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }
}
