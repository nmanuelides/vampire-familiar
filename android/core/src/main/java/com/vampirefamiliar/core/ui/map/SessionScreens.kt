package com.vampirefamiliar.core.ui.map

import com.vampirefamiliar.core.ui.ClanIcon
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import com.vampirefamiliar.core.ui.ChamferShape
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.model.LocationIcon
import com.vampirefamiliar.core.model.MapLocation
import com.vampirefamiliar.core.model.TokenSide
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import com.vampirefamiliar.core.ui.editor.Picker
import com.vampirefamiliar.core.ui.editor.SectionTitle
import com.vampirefamiliar.core.ui.editor.StatLine
import com.vampirefamiliar.core.ui.items.fmtMeters
import java.util.UUID

@Composable
fun rememberSessionViewModel(sessionId: String, isMaster: Boolean): SessionViewModel =
    viewModel(key = "session-$sessionId") { SessionViewModel(sessionId, isMaster) }

/**
 * Tablet: control panel on the left, live board on the right. With [prepMap] it prepares that map
 * outside the game (no code, combat or publishing); what's placed is copied when the map is used.
 */
@Composable
fun MasterSessionScreen(sessionId: String, onNewSession: () -> Unit = {}, prepMap: String? = null, onClose: () -> Unit = {}) {
    val vm = rememberSessionViewModel(sessionId, isMaster = true)
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var adding by remember { mutableStateOf(false) }
    var newLocation by remember { mutableStateOf<MapLocation?>(null) }
    var openLocation by remember { mutableStateOf<MapLocation?>(null) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(340.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (prepMap != null) GothicPanel(Modifier.fillMaxWidth(), crest = true) {
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle("Preparando", prepMap)
                    Text(
                        "Poné jugadores, enemigos y marcadores. Cuando elijas este mapa en la Sesión, todo esto se copia ahí.",
                        style = MaterialTheme.typography.bodyMedium, color = Palette.Ash,
                    )
                    Text("Mantené presionado el mapa para marcar una locación.", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                    IronButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text("Listo") }
                }
            }
            if (prepMap == null) GothicPanel(Modifier.fillMaxWidth()) {
                Column {
                    SectionTitle("Código de sesión")
                    Text(state.session?.code ?: "…", style = MaterialTheme.typography.displayLarge, color = Palette.BloodBright)
                    Text("Los jugadores lo ingresan en su celular.", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                    GhostButton(onClick = onNewSession) { Text("Nueva sesión (código nuevo)", color = Palette.Ash) }
                }
            }
            if (prepMap == null) GothicPanel(Modifier.fillMaxWidth()) {
                Column {
                    val combat = state.session?.combat
                    SectionTitle("Combate", if (combat?.active == true) "Ronda ${combat.round}" else "Fuera de combate")
                    if (combat?.active == true) {
                        val now = state.tokens.firstOrNull { it.id == state.currentTokenId }
                        Text("Turno de ${now?.row?.sheet?.name?.ifBlank { "?" } ?: "—"}", Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.titleSmall, color = Palette.Gold)
                    } else Text("Al iniciar se tira la iniciativa de todos los que están en el mapa.", Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        if (combat?.active == true) {
                            GothicButton(onClick = vm::nextTurn) { Text("Siguiente") }
                            IronButton(onClick = vm::endCombat) { Text("Terminar") }
                        } else {
                            GothicButton(onClick = vm::startCombat, enabled = state.tokens.isNotEmpty()) { Text("Iniciar combate") }
                        }
                    }
                    GhostButton(onClick = vm::endScene) { Text("Fin de escena (se pierden los aumentos de sangre)", color = Palette.Ash) }
                }
            }
            if (prepMap == null) GothicPanel(Modifier.fillMaxWidth()) {
                Column {
                    SectionTitle("Mapa")
                    Picker("Mapa de la sesión", state.maps.firstOrNull { it.id == state.session?.mapId }, state.maps, { it.name }) { vm.useMap(it.id) }
                    if (state.maps.isEmpty()) Text("Capturá un mapa en la sección Mapas.", color = Palette.Ash)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Visible para los jugadores", Modifier.weight(1f))
                        Switch(state.session?.mapPublished == true, vm::publish, enabled = state.session?.mapId != null)
                    }
                    Text("Mantené presionado el mapa para marcar una locación.", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                }
            }
            GothicPanel(Modifier.fillMaxWidth()) {
                Column {
                    SectionTitle("En el mapa", "${state.tokens.size}")
                    state.tokens.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.select(t.id) }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(10.dp).background(t.token.side.color()))
                            Text(t.row.sheet.name.ifBlank { "Sin nombre" }, Modifier.weight(1f).padding(start = 8.dp),
                                color = if (t.id == state.selectedId) Palette.Bone else Palette.Ash)
                            if (t.token.hidden) Text("OCULTO", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                        }
                    }
                    GothicButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Agregar al mapa") }
                }
            }
            if (state.log.isNotEmpty()) GothicPanel(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle("Registro")
                    state.log.takeLast(8).asReversed().forEach { e ->
                        Text(e.payload.text, style = MaterialTheme.typography.bodySmall,
                            color = if (e.kind == "attack" && e.payload.amount > 0) Palette.Bone else Palette.Ash)
                    }
                }
            }
            state.selected?.let { t ->
                TokenCard(t) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IronButton(onClick = { vm.setHidden(t.id, !t.token.hidden) }) { Text(if (t.token.hidden) "Mostrar" else "Ocultar") }
                        IronButton(onClick = { vm.removeToken(t.id) }) { Text("Quitar") }
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            Board(state, vm, onLongPressEmpty = { x, y -> newLocation = MapLocation(UUID.randomUUID().toString(), LocationIcon.OBJECTIVE, "", xM = x, yM = y) },
                onLocationTap = { openLocation = it })
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }

    if (adding) AddTokensDialog(vm, onDismiss = { adding = false })
    newLocation?.let { LocationDialog(it, onDismiss = { newLocation = null }, onSave = { l -> vm.saveLocation(l); newLocation = null }) }
    openLocation?.let { loc ->
        LocationDialog(loc, onDismiss = { openLocation = null }, onSave = { vm.saveLocation(it); openLocation = null },
            onDelete = { vm.deleteLocation(loc); openLocation = null })
    }
}

/** Phone: the board fills the screen; the selected token shows a summary card. */
@Composable
fun PlayerSessionScreen(sessionId: String, onLeave: () -> Unit) {
    val vm = rememberSessionViewModel(sessionId, isMaster = false)
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var location by remember { mutableStateOf<MapLocation?>(null) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    Box(Modifier.fillMaxSize()) {
        Board(state, vm, onLocationTap = { location = it })
        Row(
            Modifier.fillMaxWidth().background(Palette.Abyss.copy(alpha = 0.8f)).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("SESIÓN ${state.session?.code ?: ""}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            GhostButton(onClick = onLeave) { Text("Salir") }
        }
        state.selected?.takeIf { !vm.canControl(it) }?.let { t ->
            Box(Modifier.align(Alignment.BottomCenter).padding(12.dp)) { TokenCard(t) {} }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    location?.let { l ->
        GothicAlertDialog(
            onDismissRequest = { location = null },
            icon = { Icon(l.icon.vector(), null, tint = Palette.Gold) },
            title = { Text(l.name.ifBlank { l.icon.label }) },
            text = { Text(l.note.ifBlank { l.icon.label }) },
            confirmButton = { GhostButton(onClick = { location = null }) { Text("Cerrar") } },
        )
    }
}

@Composable
private fun Board(
    state: SessionState,
    vm: SessionViewModel,
    onLongPressEmpty: (Double, Double) -> Unit = { _, _ -> },
    onLocationTap: (MapLocation) -> Unit,
) {
    val map = state.map
    val image = state.image
    if (map == null || image == null) {
        Box(Modifier.fillMaxSize().background(Palette.Abyss), contentAlignment = Alignment.Center) {
            Text(
                when {
                    state.loading -> "Cargando…"
                    vm.isMaster -> "Elegí un mapa para la sesión."
                    else -> "Esperando que el Narrador muestre el mapa…"
                },
                style = MaterialTheme.typography.titleMedium, color = Palette.Ash,
            )
        }
        return
    }
    var attackOn by remember { mutableStateOf<String?>(null) }
    val targeting = state.targeting
    Box(Modifier.fillMaxSize()) {
        MapBoard(
            map, image, state.tokens, vm.isMaster, state.selectedId,
            canDrag = vm::canDrag, onSelect = vm::select, onMove = vm::move, onMessage = vm::say,
            onLongPressEmpty = onLongPressEmpty, onLocationTap = onLocationTap,
            selectedOverlay = { t, center ->
                if (vm.canControl(t)) TokenRadial(vm, t, center, state.inCombat, onDismiss = { vm.select(null) })
            },
            loadTile = { vm.tile(map, it) },
            onViewCenter = vm::setViewCenter,
            targeting = targeting?.let { TargetingView(it.attackerId, it.weapon.rangeMeters.takeIf { r -> it.weapon.isRanged && r > 0 } ?: it.weapon.maxRangeMeters, it.weapon.maxRangeMeters) },
            onTarget = { attackOn = it },
            currentTurnId = state.currentTokenId,
        )
        if (state.inCombat) InitiativeStrip(state, vm.isMaster, Modifier.align(Alignment.TopCenter).padding(top = if (vm.isMaster) 12.dp else 60.dp))
        if (targeting != null && attackOn == null) TargetingBanner(state, targeting, vm::cancelTargeting, Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
    }
    val attacker = targeting?.let { vm.token(it.attackerId) }
    val target = attackOn?.let { vm.token(it) }
    if (targeting != null && attacker != null && target != null) {
        AttackFlow(vm, attacker, target, targeting.weapon, onClose = { attackOn = null; vm.cancelTargeting() })
    }
}

/** Orden de iniciativa arriba del mapa; el que tiene el turno, resaltado. */
@Composable
private fun InitiativeStrip(state: SessionState, isMaster: Boolean, modifier: Modifier) {
    val combat = state.combat
    Row(
        modifier.background(Palette.Abyss.copy(alpha = 0.88f), ChamferShape(8.dp)).border(1.dp, Palette.DeepRed, ChamferShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("RONDA ${combat.round}", style = MaterialTheme.typography.labelLarge, color = Palette.BloodBright)
        combat.order.forEachIndexed { i, e ->
            val t = state.tokens.firstOrNull { it.id == e.tokenId } ?: return@forEachIndexed
            if (t.token.hidden && !isMaster) return@forEachIndexed
            val now = i == combat.current
            Row(
                Modifier.then(if (now) Modifier.background(Color(0xCC5E0910), ChamferShape(5.dp)).border(1.dp, Palette.Gold, ChamferShape(5.dp)) else Modifier)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(8.dp).background(t.token.side.color(), CircleShape))
                Text(t.row.sheet.name.ifBlank { "?" }, style = MaterialTheme.typography.bodySmall, color = if (now) Palette.Bone else Palette.Ash, maxLines = 1)
                Text("${e.value}", style = MaterialTheme.typography.labelLarge, color = if (now) Palette.Gold else Palette.Ash)
            }
        }
    }
}

/** Aviso mientras se elige objetivo, con la opción de cancelar. */
@Composable
private fun TargetingBanner(state: SessionState, t: Targeting, onCancel: () -> Unit, modifier: Modifier) {
    val name = state.tokens.firstOrNull { it.id == t.attackerId }?.row?.sheet?.name.orEmpty()
    Row(
        modifier.background(Palette.Abyss.copy(alpha = 0.92f), ChamferShape(8.dp)).border(1.dp, Palette.BloodBright, ChamferShape(8.dp))
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text("Elegí a quién ataca $name", style = MaterialTheme.typography.titleSmall)
            Text("${t.weapon.name} · alcance ${fmtMeters(t.weapon.maxRangeMeters)} m", style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
        }
        GhostButton(onClick = onCancel) { Text("Cancelar") }
    }
}

/** First level of token info (the radial menu builds on top of this). */
@Composable
fun TokenCard(t: BoardToken, actions: @Composable () -> Unit) {
    val c = t.row.sheet
    GothicPanel(Modifier.width(300.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClanIcon(c.clan, null, Modifier.size(32.dp))
                Column(Modifier.padding(start = 8.dp)) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                    Text("${c.clan.label} · ${t.token.side.label}".uppercase(), style = MaterialTheme.typography.labelSmall, color = t.token.side.color())
                }
            }
            HorizontalDivider(color = Palette.DeepRed)
            StatLine("Sangre", "${c.bloodCurrent} / ${BloodRules.maxPool(c)}")
            StatLine("Fuerza de Voluntad", "${c.effectiveWillpower} / ${c.effectiveWillpowerMax}")
            StatLine("Salud", Health.level(c.damage)?.label ?: "Ileso")
            actions()
        }
    }
}

@Composable
private fun AddTokensDialog(vm: SessionViewModel, onDismiss: () -> Unit) {
    var rows by remember { mutableStateOf<List<CharacterRow>>(emptyList()) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var side by remember { mutableStateOf(TokenSide.ALLY) }
    LaunchedEffect(Unit) { rows = runCatching { vm.allCharacters() }.getOrDefault(emptyList()) }
    GothicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar al mapa") },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TokenSide.entries.forEach { s -> FilterChip(s == side, { side = s }, label = { Text(s.label) }) }
                }
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(rows.filter { it.id != null }, key = { it.id!! }) { r ->
                        val id = r.id!!
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = if (id in selected) selected - id else selected + id },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(id in selected, { selected = if (it) selected + id else selected - id })
                            ClanIcon(r.sheet.clan, null, Modifier.size(28.dp))
                            Text(r.sheet.name.ifBlank { "Sin nombre" }, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            GhostButton(enabled = selected.isNotEmpty(), onClick = { vm.addTokens(rows.filter { it.id in selected }, side); onDismiss() }) { Text("Agregar") }
        },
        dismissButton = { GhostButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationDialog(initial: MapLocation, onDismiss: () -> Unit, onSave: (MapLocation) -> Unit, onDelete: (() -> Unit)? = null) {
    var loc by remember { mutableStateOf(initial) }
    GothicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (onDelete == null) "Nueva locación" else "Locación") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LocationIcon.entries.forEach { icon ->
                        val sel = icon == loc.icon
                        Box(
                            Modifier.size(40.dp).border(if (sel) 2.dp else 1.dp, if (sel) Palette.Gold else Palette.DeepRed)
                                .clickable { loc = loc.copy(icon = icon) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(icon.vector(), icon.label, tint = if (sel) Palette.Gold else Palette.Ash) }
                    }
                }
                Text(loc.icon.label, style = MaterialTheme.typography.labelSmall, color = Palette.Gold)
                GothicField(loc.name, { loc = loc.copy(name = it) }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
                GothicField(loc.note, { loc = loc.copy(note = it) }, Modifier.fillMaxWidth(), label = { Text("Nota") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Oculta para los jugadores", Modifier.weight(1f))
                    Switch(loc.hidden, { loc = loc.copy(hidden = it) })
                }
                Text("Posición: ${fmtMeters(Math.round(loc.xM).toDouble())} m E, ${fmtMeters(Math.round(loc.yM).toDouble())} m S", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
            }
        },
        confirmButton = { GhostButton(onClick = { onSave(loc) }) { Text("Guardar") } },
        dismissButton = {
            Row {
                if (onDelete != null) GhostButton(onClick = onDelete) { Text("Borrar", color = Palette.BloodBright) }
                Spacer(Modifier.width(8.dp))
                GhostButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
