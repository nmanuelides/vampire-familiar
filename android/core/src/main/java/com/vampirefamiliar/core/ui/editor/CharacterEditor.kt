package com.vampirefamiliar.core.ui.editor

import com.vampirefamiliar.core.ui.ClanIcon
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.Lore
import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.AbilityGroup
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Background
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.MeritFlaw
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.model.Virtue
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.rules.CreationRules
import com.vampirefamiliar.core.rules.Generation
import com.vampirefamiliar.core.rules.Trait
import com.vampirefamiliar.core.rules.XpRules
import com.vampirefamiliar.core.ui.BloodBackground
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import com.vampirefamiliar.core.ui.readScaledJpeg

@Composable
fun CharacterEditor(row: CharacterRow?, isMaster: Boolean, onClose: () -> Unit) {
    val vm: CharacterEditorViewModel = viewModel(key = "editor-${row?.id ?: "new"}") { CharacterEditorViewModel(row, isMaster) }
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var confirmExit by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }
    BackHandler { if (state.dirty) confirmExit = true else onClose() }
    if (confirmExit) GothicAlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("¿Salir sin guardar?") },
        text = { Text("Hay cambios en la ficha que todavía no guardaste.") },
        confirmButton = { GhostButton(onClick = onClose) { Text("Salir") } },
        dismissButton = { GhostButton(onClick = { confirmExit = false }) { Text("Seguir editando") } },
    )

    BloodBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbar) },
            modifier = Modifier.safeDrawingPadding(),
            topBar = { EditorTopBar(state, vm, onBack = { if (state.dirty) confirmExit = true else onClose() }) },
        ) { pad ->
            BoxWithConstraints(Modifier.padding(pad).fillMaxSize()) {
                val wide = maxWidth >= 840.dp
                Column(Modifier.fillMaxSize()) {
                    PrimaryScrollableTabRow(selectedTabIndex = state.step.ordinal, containerColor = Color.Transparent, edgePadding = 16.dp) {
                        EditorStep.entries.forEach { s ->
                            Tab(state.step == s, { vm.goTo(s) }, text = { Text(s.label.uppercase(), style = MaterialTheme.typography.labelLarge) })
                        }
                    }
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        when (state.step) {
                            EditorStep.CONCEPT -> ConceptStep(state, vm, wide)
                            EditorStep.ATTRIBUTES -> AttributesStep(state, vm, wide)
                            EditorStep.ABILITIES -> AbilitiesStep(state, vm, wide)
                            EditorStep.ADVANTAGES -> AdvantagesStep(state, vm, wide)
                            EditorStep.FREEBIES -> FreebiesStep(state, vm, wide)
                            EditorStep.SUMMARY -> SummaryStep(state, vm, wide)
                            EditorStep.INVENTORY -> InventoryStep(state, vm, wide)
                        }
                        Spacer(Modifier.height(16.dp))
                        StepNav(state, vm)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorTopBar(state: EditorState, vm: CharacterEditorViewModel, onBack: () -> Unit) {
    val c = state.character
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
        Column(Modifier.weight(1f)) {
            Text(c.name.ifBlank { "Nuevo vampiro" }, style = MaterialTheme.typography.titleLarge)
            Text("${c.clan.label} · ${c.generation}ª gen.".uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
        }
        val badge = when (state.mode) {
            EditMode.CREATION -> "Gratuitos ${state.summary.freebiesRemaining}"
            EditMode.EXPERIENCE -> "PX ${XpRules.available(c)}"
            EditMode.MASTER_FREE -> "Edición libre"
        }
        Text(badge.uppercase(), style = MaterialTheme.typography.labelLarge,
            color = if (state.mode == EditMode.CREATION && state.summary.freebiesRemaining < 0) Palette.BloodBright else Palette.Gold)
        if (vm.isMaster) {
            Spacer(Modifier.width(12.dp))
            Text("LIBRE", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
            Switch(state.masterFree, vm::setMasterFree)
        }
        Spacer(Modifier.width(12.dp))
        GothicButton(onClick = { vm.save() }, enabled = !state.saving && state.dirty) { Text("Guardar") }
    }
}

@Composable
private fun StepNav(state: EditorState, vm: CharacterEditorViewModel) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val prev = EditorStep.entries.getOrNull(state.step.ordinal - 1)
        val next = EditorStep.entries.getOrNull(state.step.ordinal + 1)
        if (prev != null) IronButton(onClick = { vm.goTo(prev) }) { Text("← ${prev.label}") } else Spacer(Modifier)
        if (next != null) GothicButton(onClick = { vm.goTo(next) }) { Text("${next.label} →") }
    }
}

// ---------------------------------------------------------------- Concept

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConceptStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val c = state.character
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { readScaledJpeg(context, it) }?.let(vm::uploadAvatar)
    }
    AdaptiveColumns(
        wide,
        {
            SectionTitle("Identidad")
            Box(
                Modifier.padding(vertical = 12.dp).size(120.dp).clip(CircleShape).border(2.dp, Palette.Crimson, CircleShape)
                    .background(Palette.Night).clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.align(Alignment.CenterHorizontally),
                contentAlignment = Alignment.Center,
            ) {
                if (c.avatarUrl != null) AsyncImage(c.avatarUrl, "Avatar", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Filled.AddAPhoto, "Elegir avatar", tint = Palette.Ash)
            }
            GothicField(c.name, vm::setName, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
            GothicField(c.player, vm::setPlayer, Modifier.fillMaxWidth(), label = { Text("Jugador") }, singleLine = true)
            GothicField(c.concept, vm::setConcept, Modifier.fillMaxWidth(), label = { Text("Concepto") }, singleLine = true)
            GothicField(c.sire, vm::setSire, Modifier.fillMaxWidth(), label = { Text("Sire") }, singleLine = true)
            Picker("Naturaleza", c.nature.ifBlank { null }, Lore.archetypes, { it }, vm::setNature)
            Picker("Conducta", c.demeanor.ifBlank { null }, Lore.archetypes, { it }, vm::setDemeanor)
        },
        {
            SectionTitle("Clan")
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Clan.entries.forEach { clan ->
                    val selected = clan == c.clan
                    Column(
                        Modifier.width(84.dp).border(if (selected) 2.dp else 1.dp, if (selected) Palette.BloodBright else Palette.DeepRed)
                            .background(if (selected) Palette.DeepRed else Color.Transparent)
                            .clickable { vm.setClan(clan) }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ClanIcon(clan, clan.label, Modifier.size(48.dp))
                        Text(clan.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        },
        {
            SectionTitle(c.clan.label)
            Text(Lore.clanBlurb[c.clan].orEmpty(), Modifier.padding(top = 12.dp))
            Spacer(Modifier.height(12.dp))
            Text("DEBILIDAD", style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright)
            Text(Lore.clanWeakness[c.clan].orEmpty())
            Spacer(Modifier.height(12.dp))
            Text("DISCIPLINAS DE CLAN", style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright)
            Text(if (c.clan == Clan.CAITIFF) "Cualquiera" else c.clan.disciplines.joinToString { it.label })
            if (c.clan == Clan.NOSFERATU) {
                Spacer(Modifier.height(12.dp))
                Text("Los Nosferatu tienen Apariencia 0.", color = Palette.Gold)
            }
        },
    )
}


// ---------------------------------------------------------------- Attributes & abilities

private fun dotMax(state: EditorState) =
    if (state.mode == EditMode.CREATION) 5 else maxOf(5, Generation.of(state.character.generation).maxTrait)

@Composable
private fun AttributesStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val s = state.summary
    val c = state.character
    val sections = TraitGroup.entries.map { g ->
        @Composable { _: androidx.compose.foundation.layout.ColumnScope ->
            PoolTitle(g.label, s.attributes.getValue(g))
            if (state.mode == EditMode.CREATION) {
                PriorityPicker(c.creation.attributePriority.getValue(g), CreationRules.attributeBudget) { vm.setAttributePriority(g, it) }
            }
            Attribute.entries.filter { it.group == g }.forEach { a ->
                TraitRow(a.label, Trait.Attr(a), vm, dotMax(state), enabled = !CreationRules.isLocked(c, a) || state.masterFree, mode = state.mode)
            }
        }
    }
    AdaptiveColumns(wide, { sections[0](this) }, { sections[1](this) }, { sections[2](this) })
}

@Composable
private fun AbilitiesStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val s = state.summary
    val c = state.character
    val sections = AbilityGroup.entries.map { g ->
        @Composable { _: androidx.compose.foundation.layout.ColumnScope ->
            PoolTitle(g.label, s.abilities.getValue(g))
            if (state.mode == EditMode.CREATION) {
                PriorityPicker(c.creation.abilityPriority.getValue(g), CreationRules.abilityBudget) { vm.setAbilityPriority(g, it) }
                Text("Máx. 3 por habilidad; el 4º y 5º cuestan gratuitos.", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
            }
            Ability.entries.filter { it.group == g }.forEach { a -> TraitRow(a.label, Trait.Abil(a), vm, dotMax(state), mode = state.mode) }
        }
    }
    AdaptiveColumns(wide, { sections[0](this) }, { sections[1](this) }, { sections[2](this) })
}

// ---------------------------------------------------------------- Advantages

@Composable
private fun AdvantagesStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val s = state.summary
    val c = state.character
    var showOthers by remember { mutableStateOf(c.disciplines.keys.any { !c.clan.isClanDiscipline(it) }) }
    AdaptiveColumns(
        wide,
        {
            PoolTitle("Disciplinas", s.disciplines)
            val clanDiscs = if (c.clan == Clan.CAITIFF) Discipline.entries else c.clan.disciplines
            clanDiscs.forEach { d -> TraitRow(d.label, Trait.Disc(d), vm, dotMax(state), mode = state.mode) }
            if (c.clan != Clan.CAITIFF) {
                GhostButton(onClick = { showOthers = !showOthers }) {
                    Text(if (showOthers) "Ocultar otras disciplinas" else "Otras disciplinas…", color = Palette.Ash)
                }
                if (showOthers) {
                    if (state.mode == EditMode.CREATION) Text("Fuera de clan: cada punto cuesta 7 gratuitos.", style = MaterialTheme.typography.labelSmall, color = Palette.Gold)
                    Discipline.entries.filter { it !in c.clan.disciplines }.forEach { d ->
                        TraitRow(d.label, Trait.Disc(d), vm, dotMax(state), mode = state.mode)
                    }
                }
            }
        },
        {
            PoolTitle("Trasfondos", s.backgrounds)
            Background.entries.forEach { b -> TraitRow(b.label, Trait.Bg(b), vm, 5, mode = state.mode) }
            Text("Cada punto de Generación baja una generación (13ª base).", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
        },
        {
            PoolTitle("Virtudes", s.virtues)
            Virtue.entries.forEach { v -> TraitRow(v.label, Trait.Virt(v), vm, 5, mode = state.mode) }
            Spacer(Modifier.height(8.dp))
            StatLine("Humanidad (Conciencia + Autocontrol)", c.effectiveHumanity.toString())
            StatLine("Fuerza de Voluntad (Coraje)", c.effectiveWillpowerMax.toString())
        },
    )
}

// ---------------------------------------------------------------- Freebies

@Composable
private fun FreebiesStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val s = state.summary
    val c = state.character
    AdaptiveColumns(
        wide,
        {
            SectionTitle("Gratuitos", "${s.freebiesRemaining} / ${s.freebiesTotal}", if (s.freebiesRemaining < 0) Palette.BloodBright else Palette.Gold)
            Spacer(Modifier.height(8.dp))
            val attrDots = s.attributes.values.sumOf { it.overflow }
            val abilDots = s.abilities.values.sumOf { it.overflow } + s.abilityDotsAboveCap
            val discDots = s.disciplines.overflow + s.outOfClanDisciplineDots
            StatLine("Atributos ($attrDots × 5)", "${attrDots * 5}")
            StatLine("Habilidades ($abilDots × 2)", "${abilDots * 2}")
            StatLine("Disciplinas ($discDots × 7)", "${discDots * 7}")
            StatLine("Trasfondos (${s.backgrounds.overflow} × 1)", "${s.backgrounds.overflow}")
            StatLine("Virtudes (${s.virtues.overflow} × 2)", "${s.virtues.overflow * 2}")
            StatLine("Humanidad (${s.extraHumanity} × 1)", "${s.extraHumanity}")
            StatLine("Fuerza de Voluntad (${s.extraWillpower} × 1)", "${s.extraWillpower}")
            StatLine("Méritos", "${c.meritsFlaws.filter { !it.isFlaw }.sumOf { it.points }}")
            StatLine("Defectos (máx. +7)", "+${minOf(7, c.meritsFlaws.filter { it.isFlaw }.sumOf { it.points })}")
            if (vm.isMaster) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Gratuitos extra del Narrador", Modifier.weight(1f), color = Palette.Ash)
                    GhostButton(onClick = { vm.setBonusFreebies(c.creation.bonusFreebies - 1) }) { Text("−") }
                    Text("${c.creation.bonusFreebies}")
                    GhostButton(onClick = { vm.setBonusFreebies(c.creation.bonusFreebies + 1) }) { Text("+") }
                }
            }
            Text("Podés gastar gratuitos en cualquier paso: lo que pase del límite de cada prioridad se cobra solo.",
                style = MaterialTheme.typography.labelSmall, color = Palette.Ash, modifier = Modifier.padding(top = 8.dp))
        },
        {
            SectionTitle("Humanidad y Voluntad")
            TraitRow("Humanidad", Trait.Humanity, vm, 10, mode = state.mode)
            TraitRow("Fuerza de Voluntad", Trait.Willpower, vm, 10, mode = state.mode)
        },
        { MeritsFlawsSection(state, vm) },
    )
}

@Composable
private fun MeritsFlawsSection(state: EditorState, vm: CharacterEditorViewModel) {
    var name by remember { mutableStateOf("") }
    var points by remember { mutableIntStateOf(1) }
    var isFlaw by remember { mutableStateOf(false) }
    SectionTitle("Méritos y Defectos")
    state.character.meritsFlaws.forEach { m ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (m.isFlaw) "Defecto" else "Mérito", Modifier.width(72.dp), style = MaterialTheme.typography.labelSmall,
                color = if (m.isFlaw) Palette.BloodBright else Palette.Gold)
            Text(m.name, Modifier.weight(1f))
            Text("${m.points}")
            IconButton(onClick = { vm.removeMeritFlaw(m) }) { Icon(Icons.Filled.Close, "Quitar", tint = Palette.Ash) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(!isFlaw, { isFlaw = false }, label = { Text("Mérito") })
        FilterChip(isFlaw, { isFlaw = true }, label = { Text("Defecto") })
    }
    GothicField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Puntos", Modifier.weight(1f), color = Palette.Ash)
        GhostButton(onClick = { points = (points - 1).coerceAtLeast(1) }) { Text("−") }
        Text("$points")
        GhostButton(onClick = { points = (points + 1).coerceAtMost(7) }) { Text("+") }
    }
    GothicButton(
        enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(),
        onClick = { vm.addMeritFlaw(MeritFlaw(name.trim(), points, isFlaw)); name = ""; points = 1 },
    ) { Text("Agregar") }
}

// ---------------------------------------------------------------- Summary

@Composable
private fun SummaryStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val c = state.character
    val s = state.summary
    val gen = Generation.of(c.generation)
    var xp by remember { mutableIntStateOf(1) }
    AdaptiveColumns(
        wide,
        {
            SectionTitle("Sangre")
            StatLine("Generación", "${gen.generation}ª")
            StatLine("Reserva de sangre", "${if (c.creation.finalized) c.bloodCurrent else gen.bloodPool} / ${BloodRules.maxPool(c)}")
            StatLine("Sangre por turno", "${gen.bloodPerTurn}")
            StatLine("Rasgo máximo", "${gen.maxTrait}")
            StatLine("Humanidad", "${c.effectiveHumanity}")
            StatLine("Fuerza de Voluntad", "${c.effectiveWillpower} / ${c.effectiveWillpowerMax}")
        },
        {
            SectionTitle("Estado de la ficha")
            Spacer(Modifier.height(8.dp))
            if (c.creation.finalized) {
                Text("Ficha finalizada. Los puntos nuevos se compran con experiencia.", color = Palette.Gold)
                StatLine("Experiencia", "${XpRules.available(c)} disponibles / ${c.experienceTotal} totales")
            } else {
                if (s.blockers.isEmpty()) Text("Todo en orden: podés finalizar la ficha.", color = Palette.Gold)
                s.blockers.forEach { Text("• $it", color = Palette.BloodBright) }
                s.warnings.forEach { Text("• $it", color = Palette.Gold) }
                Spacer(Modifier.height(12.dp))
                GothicButton(onClick = vm::finalize, enabled = s.blockers.isEmpty() && !state.saving, modifier = Modifier.fillMaxWidth()) {
                    Text("Finalizar ficha")
                }
                IronButton(onClick = vm::reset, modifier = Modifier.fillMaxWidth()) { Text("Reiniciar puntos") }
            }
        },
        {
            SectionTitle("Narrador")
            if (vm.isMaster) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Otorgar PX", Modifier.weight(1f), color = Palette.Ash)
                    GhostButton(onClick = { xp = (xp - 1).coerceAtLeast(1) }) { Text("−") }
                    Text("$xp")
                    GhostButton(onClick = { xp += 1 }) { Text("+") }
                    GothicButton(onClick = { vm.grantXp(xp) }) { Text("Dar") }
                }
                if (c.creation.finalized) IronButton(onClick = vm::reopen, modifier = Modifier.fillMaxWidth()) { Text("Reabrir creación") }
                Text("El interruptor LIBRE arriba permite editar cualquier valor sin reglas.", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
            } else {
                Text("El Narrador puede otorgarte experiencia y corregir la ficha.", color = Palette.Ash)
            }
            GothicField(c.notes, vm::setNotes, Modifier.fillMaxWidth().padding(top = 12.dp).height(140.dp), label = { Text("Notas") })
        },
    )
}
