package com.vampirefamiliar.core.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.vampirefamiliar.core.ui.BloodBar
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.Palette

/** Va una vez arriba de todo en cada app: busca al abrir y muestra el aviso cuando hay versión nueva. */
@Composable
fun UpdatePrompts() {
    LaunchedEffect(Unit) { Updates.auto() }
    val state by Updates.state.collectAsStateWithLifecycle()
    val postponed by Updates.postponed.collectAsStateWithLifecycle()
    val release = when (val s = state) {
        is UpdateState.Found -> s.release
        is UpdateState.Downloading -> s.release
        is UpdateState.Failed -> s.release
        else -> null
    }
    if (release != null && !postponed) UpdateDialog(release, state)
}

@Composable
private fun UpdateDialog(release: Release, state: UpdateState) {
    // Al volver de los ajustes de "instalar apps desconocidas" se vuelve a preguntar.
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val allowed = remember(resumed) { Updates.canInstall() }
    val downloading = state as? UpdateState.Downloading
    GothicAlertDialog(
        onDismissRequest = { if (downloading == null) Updates.postpone() },
        title = { Text("Nueva versión") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${release.name.ifBlank { "Versión ${release.code}" }} · ${mb(release.sizeBytes)}",
                    color = Palette.Ash, style = MaterialTheme.typography.labelLarge,
                )
                if (release.notes.isNotBlank()) Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                    Text(release.notes, style = MaterialTheme.typography.bodyMedium)
                }
                (state as? UpdateState.Failed)?.let { Text(it.message, color = Palette.BloodBright) }
                if (downloading != null) {
                    BloodBar(downloading.progress, Modifier.fillMaxWidth())
                    Text("Bajando ${(downloading.progress * 100).toInt()} %", color = Palette.Ash, style = MaterialTheme.typography.labelSmall)
                } else if (!allowed) {
                    Text(
                        "Para instalarla, Android tiene que permitirle a esta app instalar actualizaciones.",
                        color = Palette.Ash, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            if (downloading == null) GothicButton(onClick = {
                if (allowed) Updates.install(release) else Updates.openInstallPermission()
            }) { Text(if (allowed) "Actualizar" else "Permitir") }
        },
        dismissButton = { if (downloading == null) GhostButton(onClick = Updates::postpone) { Text("Después") } },
    )
}

/** Versión instalada + "Buscar actualizaciones" (en Ajustes del teléfono y en el riel de la tablet). */
@Composable
fun UpdatePanel(modifier: Modifier = Modifier) {
    val state by Updates.state.collectAsStateWithLifecycle()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Versión ${Updates.versionName}", style = MaterialTheme.typography.titleMedium)
        when (val s = state) {
            UpdateState.Checking -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Palette.BloodBright, strokeWidth = 2.dp)
                Text("Buscando…", color = Palette.Ash)
            }
            UpdateState.Latest -> Text("Tenés la última versión.", color = Palette.Ash)
            is UpdateState.Failed -> if (s.release == null) Text(s.message, color = Palette.BloodBright)
            is UpdateState.Found -> Text("Hay una versión nueva lista para instalar.", color = Palette.Bone)
            else -> Unit
        }
        val found = state as? UpdateState.Found
        if (found != null) GothicButton(onClick = Updates::reopenOrInstall, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.SystemUpdate, null); Text("Instalar")
        } else IronButton(onClick = Updates::checkNow, enabled = state != UpdateState.Checking, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.SystemUpdate, null); Text("Buscar actualizaciones")
        }
    }
}

private fun mb(bytes: Long) = if (bytes <= 0) "" else "%.1f MB".format(bytes / 1_048_576f)
