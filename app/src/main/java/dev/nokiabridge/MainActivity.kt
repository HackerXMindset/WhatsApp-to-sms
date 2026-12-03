package dev.nokiabridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.nokiabridge.core.Store
import dev.nokiabridge.shortcut.ShortcutRunner
import dev.nokiabridge.ui.ChatsScreen
import dev.nokiabridge.ui.HomeScreen
import dev.nokiabridge.ui.KeysScreen
import dev.nokiabridge.ui.Lcd
import dev.nokiabridge.ui.LogScreen
import dev.nokiabridge.ui.NokiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NokiaTheme {
                var tab by remember { mutableIntStateOf(0) }
                Scaffold(
                    containerColor = Lcd.bg,
                    bottomBar = {
                        NavigationBar(containerColor = Lcd.panel) {
                            listOf("Home", "Chats", "Keys", "Log").forEachIndexed { i, label ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = {},
                                    label = { Text(label) },
                                )
                            }
                        }
                    },
                ) { pad ->
                    Box(Modifier.padding(pad)) {
                        when (tab) {
                            0 -> HomeScreen()
                            1 -> ChatsScreen()
                            2 -> KeysScreen()
                            else -> LogScreen()
                        }
                    }
                }
            }
        }
    }

    // Coming back from the system settings screens re-checks the permissions.
    override fun onResume() {
        super.onResume()
        ShortcutRunner.stopFind() // opening Bridge ends find-my-phone
        Store.bump()
    }
}
