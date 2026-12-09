package com.vampirefamiliar.core.ui.map

import com.vampirefamiliar.core.ui.ClanIcon
import com.vampirefamiliar.core.data.friendly
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.data.AuthRepository
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.ChronicleRepository
import com.vampirefamiliar.core.data.SessionRepository
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import kotlinx.coroutines.launch

private fun prefs(context: Context) = context.getSharedPreferences("vf", Context.MODE_PRIVATE)

/** Reuses the master's last session (or opens one) and shows the control screen. */
@Composable
fun MasterSessionHost() {
    val context = LocalContext.current
    var sessionId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var generation by remember { mutableIntStateOf(0) }
    LaunchedEffect(generation) {
        runCatching {
            val chronicle = ChronicleRepository().ensureMine()
            val repo = SessionRepository()
            val fresh = generation > 0
            val existing = if (fresh) null else repo.latestFor(chronicle.id!!)
            (existing ?: repo.create(chronicle.id!!)).id!!
        }.onSuccess { id -> sessionId = id; prefs(context).edit().putString("master_session", id).apply() }
            .onFailure { error = it.friendly() }
    }
    val id = sessionId
    when {
        error != null -> Centered("No se pudo abrir la sesión:\n$error")
        id == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else -> MasterSessionScreen(id, onNewSession = { sessionId = null; generation++ })
    }
}

/** Player: join with a code once, then the map; the session is remembered between launches. */
@Composable
fun PlayerSessionHost(onExit: () -> Unit) {
    val context = LocalContext.current
    var sessionId by remember { mutableStateOf(prefs(context).getString("player_session", null)) }
    val id = sessionId
    if (id == null) {
        JoinSessionScreen(onJoined = { sid -> prefs(context).edit().putString("player_session", sid).apply(); sessionId = sid }, onCancel = onExit)
    } else {
        PlayerSessionScreen(id, onLeave = { prefs(context).edit().remove("player_session").apply(); sessionId = null; onExit() })
    }
}

@Composable
private fun JoinSessionScreen(onJoined: (String) -> Unit, onCancel: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var mine by remember { mutableStateOf<List<CharacterRow>>(emptyList()) }
    var picked by remember { mutableStateOf<CharacterRow?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val me = AuthRepository().currentUserId
        mine = runCatching { CharacterRepository().list() }.getOrDefault(emptyList()).filter { it.ownerId == me }
        picked = mine.singleOrNull()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Unirse a la sesión", style = MaterialTheme.typography.headlineMedium)
        GothicField(
            code, { code = it.uppercase().take(6) }, Modifier.fillMaxWidth(), label = { Text("Código del Narrador") }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        )
        Text("¿Con qué vampiro?", style = MaterialTheme.typography.labelLarge, color = Palette.Ash)
        if (mine.isEmpty()) Text("Primero creá un vampiro.", color = Palette.Ash)
        mine.forEach { r ->
            val sel = r == picked
            GothicPanel(Modifier.fillMaxWidth().border(if (sel) 2.dp else 0.dp, if (sel) Palette.BloodBright else Color.Transparent).clickable { picked = r }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ClanIcon(r.sheet.clan, null, Modifier.size(36.dp))
                    Text(r.sheet.name.ifBlank { "Sin nombre" }, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        GothicButton(
            enabled = code.length == 6 && picked != null && !busy, modifier = Modifier.fillMaxWidth(),
            onClick = {
                busy = true; error = null
                scope.launch {
                    runCatching { SessionRepository().join(code, picked!!) }
                        .onSuccess { onJoined(it.id!!) }
                        .onFailure { error = it.friendly() }
                    busy = false
                }
            },
        ) { Text(if (busy) "Entrando…" else "Entrar") }
        androidx.compose.material3.TextButton(onClick = onCancel) { Text("Volver", color = Palette.Ash) }
    }
}

@Composable
private fun Centered(text: String) =
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(text, color = MaterialTheme.colorScheme.error) }
