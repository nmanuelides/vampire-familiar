package com.vampirefamiliar.companion

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.ui.AuthGate
import com.vampirefamiliar.core.ui.BloodBackground
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.GothicTabBar
import com.vampirefamiliar.core.ui.GothicTitle
import com.vampirefamiliar.core.ui.NavEntry
import com.vampirefamiliar.core.ui.VampireTheme
import com.vampirefamiliar.core.ui.VampiresScreen
import com.vampirefamiliar.core.ui.map.PlayerSessionHost
import com.vampirefamiliar.core.update.UpdatePanel
import com.vampirefamiliar.core.update.UpdatePrompts
import com.vampirefamiliar.core.update.Updates

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Updates.init(this, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME, "vampire-familiar-jugador.apk")
        setContent {
            VampireTheme {
                Box(Modifier.fillMaxSize()) {
                    AuthGate("Compañero del jugador") { CompanionHome() }
                    UpdatePrompts()
                }
            }
        }
    }
}

private val tabs = listOf(
    NavEntry("Vampiros", Icons.Filled.Person),
    NavEntry("Sesión", Icons.Filled.Map),
    NavEntry("Ajustes", Icons.Filled.Settings),
)

@Composable
private fun CompanionHome() {
    val context = LocalContext.current
    val inSession = remember { context.getSharedPreferences("vf", Context.MODE_PRIVATE).getString("player_session", null) != null }
    var tab by rememberSaveable { mutableStateOf(if (inSession) 1 else 0) }
    var editorOpen by remember { mutableStateOf(false) }
    BloodBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    0 -> Column {
                        if (!editorOpen) GothicTitle("Mis vampiros", Modifier.padding(start = 16.dp, top = 16.dp))
                        VampiresScreen(isMaster = false, columns = 1) { editorOpen = it }
                    }
                    1 -> PlayerSessionHost(onExit = { tab = 0 })
                    else -> Column(Modifier.padding(16.dp)) {
                        GothicTitle("Ajustes", Modifier.padding(bottom = 16.dp))
                        GothicPanel(Modifier.fillMaxWidth(), crest = true) { UpdatePanel(Modifier.padding(top = 8.dp)) }
                    }
                }
            }
            if (!editorOpen) GothicTabBar(tabs, tab, { tab = it })
        }
    }
}
