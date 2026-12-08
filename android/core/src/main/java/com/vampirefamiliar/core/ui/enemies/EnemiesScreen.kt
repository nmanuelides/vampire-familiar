@file:OptIn(ExperimentalLayoutApi::class)

package com.vampirefamiliar.core.ui.enemies

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.EnemyTemplates
import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.rules.EnemyPower
import com.vampirefamiliar.core.rules.EnemyRole
import com.vampirefamiliar.core.rules.Sex
import com.vampirefamiliar.core.ui.BannerCard
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.OrnateDivider
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import com.vampirefamiliar.core.ui.editor.CharacterEditor

/** Sección Enemigos del Narrador: generador, plantillas y enemigos guardados. */
@Composable
fun EnemiesScreen(onEditorOpen: (Boolean) -> Unit = {}) {
    val vm: EnemiesViewModel = viewModel()
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<CharacterRow?>(null) }
    var deleting by remember { mutableStateOf<CharacterRow?>(null) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    editing?.let { row ->
        CharacterEditor(row, isMaster = true) { editing = null; vm.reload(); onEditorOpen(false) }
        return
    }

    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1.1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Generator(vm, state)
                Templates(vm)
            }
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 80.dp),
            ) {
                if (state.drafts.isNotEmpty()) {
                    item { Header("Generados", "Revisalos antes de guardar") }
                    itemsIndexed(state.drafts) { i, c -> DraftCard(c, onReroll = { vm.reroll(i) }, onDiscard = { vm.discard(i) }) }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IronButton(onClick = { vm.saveDrafts(toMap = false) }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text("Guardar") }
                            GothicButton(onClick = { vm.saveDrafts(toMap = true) }, enabled = !state.busy, modifier = Modifier.weight(1.4f)) {
                                Icon(Icons.Filled.Map, null); Text("Guardar y al mapa")
                            }
                        }
                    }
                }
                item { Header("Guardados", if (state.saved.isEmpty()) "Todavía no hay enemigos" else "${state.saved.size} en tu crónica") }
                items(state.saved, key = { it.id!! }) { row ->
                    BannerCard(
                        title = row.sheet.name.ifBlank { "Sin nombre" },
                        subtitle = "${row.sheet.concept} · ${row.sheet.generation}ª gen.",
                        onClick = { editing = row; onEditorOpen(true) },
                        modifier = Modifier.fillMaxWidth(),
                        medallion = { Image(painterResource(clanIcon(row.sheet.clan)), null, Modifier.size(44.dp)) },
                        trailing = {
                            IconButton(onClick = { vm.addToMap(row) }, enabled = !state.busy) { Icon(Icons.Filled.Map, "Poner en el mapa", tint = Palette.Bone) }
                            IconButton(onClick = { deleting = row }) { Icon(Icons.Filled.Delete, "Eliminar", tint = Palette.Ash) }
                        },
                    )
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    deleting?.let { row ->
        GothicAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Eliminar enemigo") },
            text = { Text("¿Eliminar a ${row.sheet.name}? También sale de los mapas donde esté.") },
            confirmButton = { GothicButton(onClick = { vm.delete(row); deleting = null }) { Text("Eliminar") } },
            dismissButton = { GhostButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Generator(vm: EnemiesViewModel, state: EnemiesState) {
    val spec = state.spec
    GothicPanel(Modifier.fillMaxWidth(), crest = true) {
        Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Header("Generador", "Fichas coherentes con el clan")
            Label("Clan")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Chip("Al azar", spec.clan == null) { vm.setSpec(spec.copy(clan = null)) }
                Clan.entries.forEach { c -> Chip(c.label, spec.clan == c) { vm.setSpec(spec.copy(clan = c)) } }
            }
            Label("Rol")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Chip("Según el clan", spec.role == null) { vm.setSpec(spec.copy(role = null)) }
                EnemyRole.entries.forEach { r -> Chip(r.label, spec.role == r) { vm.setSpec(spec.copy(role = r)) } }
            }
            Text(
                spec.role?.blurb ?: spec.clan?.let { "Elige entre: " + com.vampirefamiliar.core.rules.EnemyGenerator.profileRoles(it).joinToString { r -> r.label.lowercase() } }
                    ?: "Cada clan elige un rol que le queda natural.",
                color = Palette.Ash, style = MaterialTheme.typography.bodyMedium,
            )
            Label("Poder")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EnemyPower.entries.forEach { p -> Chip("${p.label} · ${p.generation}ª", spec.power == p) { vm.setSpec(spec.copy(power = p)) } }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column {
                    Label("Sexo")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Sex.entries.forEach { s -> Chip(s.label, spec.sex == s) { vm.setSpec(spec.copy(sex = s)) } }
                    }
                }
                Column {
                    Label("Cantidad")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GhostButton(onClick = { vm.setCount(state.count - 1) }, enabled = state.count > 1) { Text("−") }
                        Text("${state.count}", style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(32.dp))
                        GhostButton(onClick = { vm.setCount(state.count + 1) }, enabled = state.count < 8) { Text("+") }
                    }
                }
            }
            GothicButton(onClick = vm::generate, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Casino, null); Text(if (state.count == 1) "Generar enemigo" else "Generar ${state.count} enemigos")
            }
        }
    }
}

@Composable
private fun Templates(vm: EnemiesViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Header("Plantillas", "Antagonistas listos; cada toque genera uno nuevo")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(EnemyTemplates.all) { t ->
                GothicPanel(Modifier.width(220.dp).clickable { vm.fromTemplate(t) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            t.spec.clan?.let { Image(painterResource(clanIcon(it)), null, Modifier.size(28.dp)) }
                            Text(t.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        }
                        Text(t.blurb, style = MaterialTheme.typography.bodyMedium, color = Palette.Ash, minLines = 2, maxLines = 2)
                        Text(t.spec.power.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright)
                    }
                }
            }
        }
    }
}

/** Resumen de un enemigo generado: lo justo para decidir si sirve. */
@Composable
private fun DraftCard(c: Character, onReroll: () -> Unit, onDiscard: () -> Unit) {
    GothicPanel(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painterResource(clanIcon(c.clan)), null, Modifier.size(40.dp))
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.titleLarge)
                    Text("${c.concept} · ${c.clan.label} · ${c.generation}ª gen.".uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                }
                IconButton(onClick = onReroll) { Icon(Icons.Filled.Casino, "Volver a tirar", tint = Palette.Bone) }
                IconButton(onClick = onDiscard) { Icon(Icons.Filled.Close, "Descartar", tint = Palette.Ash) }
            }
            OrnateDivider()
            TraitGroup.entries.forEach { g ->
                StatLine(g.label, Attribute.entries.filter { it.group == g }.joinToString("  ") { "${it.label.take(3)} ${c.attr(it)}" })
            }
            StatLine("Disciplinas", c.disciplines.entries.sortedByDescending { it.value }.joinToString { "${it.key.label} ${it.value}" }.ifBlank { "—" })
            StatLine("Habilidades", c.abilities.entries.sortedByDescending { it.value }.take(6).joinToString { "${it.key.label} ${it.value}" })
            StatLine("Equipo", c.inventory.joinToString { it.item.name }.ifBlank { "Puños y colmillos" })
            StatLine(
                "Reservas",
                "Sangre ${c.bloodCurrent} · Voluntad ${c.effectiveWillpowerMax} · Humanidad ${c.effectiveHumanity} · Esquivar ${c.attr(Attribute.DEXTERITY) + c.abil(Ability.DODGE)}",
            )
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright, modifier = Modifier.width(104.dp).padding(top = 2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Header(title: String, subtitle: String) {
    Column {
        Text(title.uppercase(), style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
    }
}

@Composable
private fun Label(text: String) = Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = Palette.Ash)

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected, onClick, label = { Text(label) },
    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Palette.Crimson, selectedLabelColor = Palette.Bone),
)
