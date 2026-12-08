package com.vampirefamiliar.master

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vampirefamiliar.core.R
import com.vampirefamiliar.core.ui.AuthGate
import com.vampirefamiliar.core.ui.BloodBackground
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicRail
import com.vampirefamiliar.core.ui.GothicTitle
import com.vampirefamiliar.core.ui.Medallion
import com.vampirefamiliar.core.ui.NavEntry
import com.vampirefamiliar.core.ui.NavMedallion
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.VampireTheme
import com.vampirefamiliar.core.ui.VampiresScreen
import com.vampirefamiliar.core.ui.items.ItemsScreen
import com.vampirefamiliar.core.ui.map.MasterSessionHost
import com.vampirefamiliar.core.update.UpdatePanel
import com.vampirefamiliar.core.update.UpdatePrompts
import com.vampirefamiliar.core.update.UpdateState
import com.vampirefamiliar.core.update.Updates

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Updates.init(this, BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME, "vampire-familiar-narrador.apk")
        setContent {
            VampireTheme {
                Box(Modifier.fillMaxSize()) {
                    AuthGate("Mesa del Narrador") { MasterHome() }
                    UpdatePrompts()
                }
            }
        }
    }
}

private enum class Section(val label: String, val icon: ImageVector) {
    SESSION("Sesión", Icons.Filled.Whatshot),
    VAMPIRES("Vampiros", Icons.Filled.Person),
    ITEMS("Ítems", Icons.Filled.Inventory2),
    MAPS("Mapas", Icons.Filled.Map),
    ENEMIES("Enemigos", Icons.Filled.Groups),
}

@Composable
private fun MasterHome() {
    var section by rememberSaveable { mutableStateOf(Section.VAMPIRES) }
    var fullScreen by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    val update by Updates.state.collectAsStateWithLifecycle()
    BloodBackground {
        Row(Modifier.fillMaxSize().safeDrawingPadding()) {
            if (!fullScreen) GothicRail(
                Section.entries.map { NavEntry(it.label, it.icon) },
                selected = section.ordinal,
                onSelect = { section = Section.entries[it] },
                header = {
                    Medallion(size = 64.dp) {
                        Image(painterResource(R.drawable.app_logo), null, Modifier.size(40.dp))
                    }
                },
                footer = {
                    NavMedallion(
                        NavEntry("Versión", Icons.Filled.SystemUpdate), active = false, size = 44.dp,
                        badge = update is UpdateState.Found,
                    ) { about = true }
                },
            )
            Column(Modifier.fillMaxSize()) {
                if (!fullScreen && section != Section.SESSION) GothicTitle(
                    section.label, Modifier.padding(start = 24.dp, top = 18.dp, bottom = 4.dp),
                )
                when (section) {
                    Section.VAMPIRES -> VampiresScreen(isMaster = true, columns = 2) { fullScreen = it }
                    Section.ITEMS -> ItemsScreen(columns = 2)
                    Section.SESSION -> MasterSessionHost()
                    Section.MAPS -> MapsSection { fullScreen = it }
                    else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Próximamente", color = Palette.Ash, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
    if (about) GothicAlertDialog(
        onDismissRequest = { about = false },
        title = { Text("Vampire Familiar") },
        text = { UpdatePanel() },
        confirmButton = { GhostButton(onClick = { about = false }) { Text("Cerrar") } },
    )
}
