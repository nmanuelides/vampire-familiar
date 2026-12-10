package com.vampirefamiliar.core.ui.editor

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.Lore
import com.vampirefamiliar.core.data.TraitInfo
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
import com.vampirefamiliar.core.ui.ChamferShape
import com.vampirefamiliar.core.ui.ClanIcon
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.GothicField
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.readScaledJpeg

/*
 * Hoja del vampiro. Estructura fija para que nada salte:
 *  - arriba, la cabecera con avatar, nombre, saldo (gratuitos o PX) y Guardar;
 *  - a la izquierda (tablet) o arriba (celular), los pasos;
 *  - en el medio, el paso actual en columnas que se ajustan al ancho;
 *  - abajo, una barra fija con Anterior y Siguiente siempre en el mismo lugar y del mismo ancho.
 */

@Composable
fun CharacterEditor(row: CharacterRow?, isMaster: Boolean, onClose: () -> Unit) {
    val vm: CharacterEditorViewModel = viewModel(key = "editor-${row?.id ?: "new"}") { CharacterEditorViewModel(row, isMaster) }
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var confirmExit by remember { mutableStateOf(false) }
    val back = { if (state.dirty) confirmExit = true else onClose() }

    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }
    BackHandler(onBack = back)
    if (confirmExit) GothicAlertDialog(
        onDismissRequest = { confirmExit = false },
        title = { Text("¿Salir sin guardar?") },
        text = { Text("Hay cambios en la ficha que todavía no guardaste.") },
        confirmButton = { GhostButton(onClick = onClose) { Text("Salir") } },
        dismissButton = { GhostButton(onClick = { confirmExit = false }) { Text("Seguir editando") } },
    )

    BloodBackground {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.fillMaxSize()) {
                Header(state, vm, onBack = back)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    if (maxWidth >= 900.dp) Row(Modifier.fillMaxSize()) {
                        StepRail(state.step, vm::goTo)
                        StepContent(state, vm, Modifier.weight(1f))
                    } else Column(Modifier.fillMaxSize()) {
                        StepTabs(state.step, vm::goTo)
                        StepContent(state, vm, Modifier.weight(1f))
                    }
                }
                BottomNav(state.step, vm::goTo)
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp))
        }
    }
}

// ---------------------------------------------------------------- Estructura

private val BarBrush = Brush.verticalGradient(listOf(Color(0xF20E090A), Color(0xE6070405)))

@Composable
private fun Header(state: EditorState, vm: CharacterEditorViewModel, onBack: () -> Unit) {
    val c = state.character
    Row(
        Modifier.fillMaxWidth().background(BarBrush).bottomRule().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver") }
        Box(Modifier.size(48.dp).clip(CircleShape).background(Palette.Night).border(1.5.dp, Palette.Crimson, CircleShape), contentAlignment = Alignment.Center) {
            if (c.avatarUrl != null) AsyncImage(c.avatarUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else ClanIcon(c.clan, null, Modifier.size(30.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(c.name.ifBlank { "Nuevo vampiro" }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${c.clan.label} · ${c.generation}ª generación", style = MaterialTheme.typography.bodySmall, color = Palette.Ash, maxLines = 1)
        }
        val (badge, color) = when (state.mode) {
            EditMode.CREATION -> "${state.summary.freebiesRemaining} gratuitos" to
                if (state.summary.freebiesRemaining < 0) Palette.BloodBright else Palette.Gold
            EditMode.EXPERIENCE -> "${XpRules.available(c)} PX" to Palette.Gold
            EditMode.MASTER_FREE -> "Edición libre" to Palette.BloodBright
        }
        Text(
            badge, style = MaterialTheme.typography.labelLarge, color = color,
            modifier = Modifier.border(1.dp, color.copy(alpha = 0.6f), ChamferShape(6.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        )
        if (vm.isMaster) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Libre", style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
            Switch(
                state.masterFree, vm::setMasterFree,
                colors = SwitchDefaults.colors(checkedTrackColor = Palette.Crimson, checkedThumbColor = Palette.Bone, uncheckedTrackColor = Palette.Night),
            )
        }
        GothicButton(onClick = { vm.save() }, enabled = !state.saving && state.dirty) { Text("Guardar") }
    }
}

/** Pasos en columna (tablet): número, nombre y el actual resaltado con una barra roja. */
@Composable
private fun StepRail(step: EditorStep, onPick: (EditorStep) -> Unit) {
    Column(
        Modifier.width(220.dp).fillMaxHeight().background(Color(0xB30A0607)).padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        EditorStep.entries.forEach { s ->
            val on = s == step
            Row(
                Modifier.fillMaxWidth().height(52.dp).clickable { onPick(s) }
                    .background(if (on) Brush.horizontalGradient(listOf(Color(0xCC5E0910), Color.Transparent)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                    .drawBehind { if (on) drawRect(Palette.BloodBright, size = size.copy(width = 3.dp.toPx())) }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("${s.ordinal + 1}", Modifier.width(18.dp), style = MaterialTheme.typography.titleSmall,
                    color = if (on) Palette.BloodBright else Palette.Ash, textAlign = TextAlign.Center)
                Text(s.label, style = MaterialTheme.typography.titleMedium, color = if (on) Palette.Bone else Palette.Ash)
            }
        }
    }
}

/** Pasos en fila (celular), con subrayado rojo en el actual. */
@Composable
private fun StepTabs(step: EditorStep, onPick: (EditorStep) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xB30A0607)).horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
    ) {
        EditorStep.entries.forEach { s ->
            val on = s == step
            Box(
                Modifier.height(48.dp).clickable { onPick(s) }
                    .drawBehind { if (on) drawRect(Palette.BloodBright, Offset(0f, size.height - 2.dp.toPx()), size.copy(height = 2.dp.toPx())) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(s.label.uppercase(), style = MaterialTheme.typography.labelLarge, color = if (on) Palette.Bone else Palette.Ash)
            }
        }
    }
}

@Composable
private fun StepContent(state: EditorState, vm: CharacterEditorViewModel, modifier: Modifier) {
    val scroll = rememberScrollState()
    LaunchedEffect(state.step) { scroll.scrollTo(0) }
    Box(modifier.fillMaxHeight().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 20.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 1280.dp).fillMaxWidth()) {
            when (state.step) {
                EditorStep.CONCEPT -> ConceptStep(state, vm)
                EditorStep.ATTRIBUTES -> AttributesStep(state, vm)
                EditorStep.ABILITIES -> AbilitiesStep(state, vm)
                EditorStep.ADVANTAGES -> AdvantagesStep(state, vm)
                EditorStep.FREEBIES -> FreebiesStep(state, vm)
                EditorStep.SUMMARY -> SummaryStep(state, vm)
                EditorStep.INVENTORY -> InventoryStep(state, vm, wide = true)
            }
        }
    }
}

/** Barra fija: Anterior a la izquierda, Siguiente a la derecha, mismo ancho siempre. */
@Composable
private fun BottomNav(step: EditorStep, onPick: (EditorStep) -> Unit) {
    val prev = EditorStep.entries.getOrNull(step.ordinal - 1)
    val next = EditorStep.entries.getOrNull(step.ordinal + 1)
    Row(
        Modifier.fillMaxWidth().background(BarBrush).topRule().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IronButton(onClick = { prev?.let(onPick) }, enabled = prev != null, modifier = Modifier.width(200.dp)) {
            Text("← ${prev?.label ?: "Anterior"}", maxLines = 1)
        }
        Text(
            "Paso ${step.ordinal + 1} de ${EditorStep.entries.size}", Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall, color = Palette.Ash, textAlign = TextAlign.Center,
        )
        GothicButton(onClick = { next?.let(onPick) }, enabled = next != null, modifier = Modifier.width(200.dp)) {
            Text("${next?.label ?: "Siguiente"} →", maxLines = 1)
        }
    }
}

private fun Modifier.bottomRule() = drawBehind {
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Palette.DeepRed, Palette.BloodBright, Palette.DeepRed, Color.Transparent)),
        Offset(0f, size.height - 1.dp.toPx()), size.copy(height = 1.dp.toPx()))
}

private fun Modifier.topRule() = drawBehind {
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Palette.DeepRed, Palette.BloodBright, Palette.DeepRed, Color.Transparent)),
        Offset.Zero, size.copy(height = 1.dp.toPx()))
}

// ---------------------------------------------------------------- Concepto

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConceptStep(state: EditorState, vm: CharacterEditorViewModel) {
    val c = state.character
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { readScaledJpeg(context, it) }?.let(vm::uploadAvatar)
    }
    SheetColumns(
        {
            SectionTitle("Identidad")
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(96.dp).clip(CircleShape).background(Palette.Night).border(2.dp, Palette.Crimson, CircleShape)
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (c.avatarUrl != null) AsyncImage(c.avatarUrl, "Avatar", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Filled.AddAPhoto, "Elegir avatar", tint = Palette.Ash)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GothicField(c.name, vm::setName, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
                    GothicField(c.player, vm::setPlayer, Modifier.fillMaxWidth(), label = { Text("Jugador") }, singleLine = true)
                }
            }
            GothicField(c.concept, vm::setConcept, Modifier.fillMaxWidth(), label = { Text("Concepto") }, singleLine = true)
            GothicField(c.sire, vm::setSire, Modifier.fillMaxWidth(), label = { Text("Sire") }, singleLine = true)
            Picker("Naturaleza", c.nature.ifBlank { null }, Lore.archetypes, { it }, TraitInfo::archetype, vm::setNature)
            Picker("Conducta", c.demeanor.ifBlank { null }, Lore.archetypes, { it }, TraitInfo::archetype, vm::setDemeanor)
        },
        {
            SectionTitle("Clan")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Clan.entries.forEach { clan ->
                    val on = clan == c.clan
                    Column(
                        Modifier.width(92.dp)
                            .background(if (on) Color(0xCC5E0910) else Color(0x66000000), ChamferShape(6.dp))
                            .border(if (on) 1.5.dp else 1.dp, if (on) Palette.BloodBright else Color(0xFF3A2224), ChamferShape(6.dp))
                            .clickable { vm.setClan(clan) }.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ClanIcon(clan, clan.label, Modifier.size(40.dp), tint = if (on) Palette.Bone else Palette.Ash)
                        Text(clan.label, style = MaterialTheme.typography.bodySmall, color = if (on) Palette.Bone else Palette.Ash,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        },
        {
            SectionTitle(c.clan.label)
            Text(Lore.clanBlurb[c.clan].orEmpty(), style = MaterialTheme.typography.bodyMedium)
            LabeledText("Debilidad", Lore.clanWeakness[c.clan].orEmpty())
            LabeledText("Disciplinas de clan", if (c.clan == Clan.CAITIFF) "Cualquiera" else c.clan.disciplines.joinToString { it.label })
            if (c.clan == Clan.NOSFERATU) Hint("Los Nosferatu tienen Apariencia 0.", Palette.Gold)
        },
    )
}

@Composable
private fun LabeledText(label: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------------------------------------------------------------- Atributos y habilidades

private fun dotMax(state: EditorState) =
    if (state.mode == EditMode.CREATION) 5 else maxOf(5, Generation.of(state.character.generation).maxTrait)

@Composable
private fun AttributesStep(state: EditorState, vm: CharacterEditorViewModel) {
    val s = state.summary
    val c = state.character
    val sections = TraitGroup.entries.map { g ->
        @Composable { _: androidx.compose.foundation.layout.ColumnScope ->
            PoolTitle(g.label, s.attributes.getValue(g))
            if (state.mode == EditMode.CREATION) {
                PriorityPicker(c.creation.attributePriority.getValue(g), CreationRules.attributeBudget) { vm.setAttributePriority(g, it) }
            }
            Column {
                Attribute.entries.filter { it.group == g }.forEach { a ->
                    TraitRow(a.label, Trait.Attr(a), vm, dotMax(state), enabled = !CreationRules.isLocked(c, a) || state.masterFree, mode = state.mode)
                }
            }
        }
    }
    SheetColumns({ sections[0](this) }, { sections[1](this) }, { sections[2](this) })
}

@Composable
private fun AbilitiesStep(state: EditorState, vm: CharacterEditorViewModel) {
    val s = state.summary
    val c = state.character
    val sections = AbilityGroup.entries.map { g ->
        @Composable { _: androidx.compose.foundation.layout.ColumnScope ->
            PoolTitle(g.label, s.abilities.getValue(g))
            if (state.mode == EditMode.CREATION) {
                PriorityPicker(c.creation.abilityPriority.getValue(g), CreationRules.abilityBudget) { vm.setAbilityPriority(g, it) }
                Hint("Máximo 3 por habilidad; el 4º y el 5º cuestan gratuitos.")
            }
            Column {
                Ability.entries.filter { it.group == g }.forEach { a -> TraitRow(a.label, Trait.Abil(a), vm, dotMax(state), mode = state.mode) }
            }
        }
    }
    SheetColumns({ sections[0](this) }, { sections[1](this) }, { sections[2](this) })
}

// ---------------------------------------------------------------- Ventajas

@Composable
private fun AdvantagesStep(state: EditorState, vm: CharacterEditorViewModel) {
    val s = state.summary
    val c = state.character
    var showOthers by remember { mutableStateOf(c.disciplines.keys.any { !c.clan.isClanDiscipline(it) }) }
    SheetColumns(
        {
            PoolTitle("Disciplinas", s.disciplines)
            val clanDiscs = if (c.clan == Clan.CAITIFF) Discipline.entries else c.clan.disciplines
            Column { clanDiscs.forEach { d -> TraitRow(d.label, Trait.Disc(d), vm, dotMax(state), mode = state.mode) } }
            if (c.clan != Clan.CAITIFF) {
                IronButton(onClick = { showOthers = !showOthers }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (showOthers) "Ocultar otras disciplinas" else "Otras disciplinas")
                }
                if (showOthers) {
                    if (state.mode == EditMode.CREATION) Hint("Fuera de clan: cada punto cuesta 7 gratuitos.", Palette.Gold)
                    Column {
                        Discipline.entries.filter { it !in c.clan.disciplines }.forEach { d ->
                            TraitRow(d.label, Trait.Disc(d), vm, dotMax(state), mode = state.mode)
                        }
                    }
                }
            }
        },
        {
            PoolTitle("Trasfondos", s.backgrounds)
            Column { Background.entries.forEach { b -> TraitRow(b.label, Trait.Bg(b), vm, 5, mode = state.mode) } }
            Hint("Cada punto de Generación baja una generación (13ª de base).")
        },
        {
            PoolTitle("Virtudes", s.virtues)
            Column { Virtue.entries.forEach { v -> TraitRow(v.label, Trait.Virt(v), vm, 5, mode = state.mode) } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatLine("Humanidad (Conciencia + Autocontrol)", c.effectiveHumanity.toString())
                StatLine("Fuerza de Voluntad (Coraje)", c.effectiveWillpowerMax.toString())
            }
        },
    )
}

// ---------------------------------------------------------------- Gratuitos

@Composable
private fun FreebiesStep(state: EditorState, vm: CharacterEditorViewModel) {
    val s = state.summary
    val c = state.character
    SheetColumns(
        {
            SectionTitle("Gratuitos", "${s.freebiesRemaining} de ${s.freebiesTotal}", if (s.freebiesRemaining < 0) Palette.BloodBright else Palette.Gold)
            val attrDots = s.attributes.values.sumOf { it.overflow }
            val abilDots = s.abilities.values.sumOf { it.overflow } + s.abilityDotsAboveCap
            val discDots = s.disciplines.overflow + s.outOfClanDisciplineDots
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatLine("Atributos ($attrDots × 5)", "${attrDots * 5}")
                StatLine("Habilidades ($abilDots × 2)", "${abilDots * 2}")
                StatLine("Disciplinas ($discDots × 7)", "${discDots * 7}")
                StatLine("Trasfondos (${s.backgrounds.overflow} × 1)", "${s.backgrounds.overflow}")
                StatLine("Virtudes (${s.virtues.overflow} × 2)", "${s.virtues.overflow * 2}")
                StatLine("Humanidad (${s.extraHumanity} × 1)", "${s.extraHumanity}")
                StatLine("Fuerza de Voluntad (${s.extraWillpower} × 1)", "${s.extraWillpower}")
                StatLine("Méritos", "${c.meritsFlaws.filter { !it.isFlaw }.sumOf { it.points }}")
                StatLine("Defectos (máx. +7)", "+${minOf(7, c.meritsFlaws.filter { it.isFlaw }.sumOf { it.points })}")
            }
            if (vm.isMaster) CountStepper("Gratuitos extra del Narrador", c.creation.bonusFreebies, vm::setBonusFreebies)
            Hint("Podés gastar gratuitos en cualquier paso: lo que pase del límite de cada prioridad se cobra solo.")
        },
        {
            SectionTitle("Humanidad y Voluntad")
            Column {
                TraitRow("Humanidad", Trait.Humanity, vm, 10, mode = state.mode)
                TraitRow("Fuerza de Voluntad", Trait.Willpower, vm, 10, mode = state.mode)
            }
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
    if (state.character.meritsFlaws.isEmpty()) Hint("Todavía no tiene méritos ni defectos.")
    state.character.meritsFlaws.forEach { m ->
        Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (m.isFlaw) "Defecto" else "Mérito", Modifier.width(64.dp), style = MaterialTheme.typography.bodySmall,
                color = if (m.isFlaw) Palette.BloodBright else Palette.Gold)
            Text(m.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text("${m.points}", style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { vm.removeMeritFlaw(m) }) { Icon(Icons.Filled.Close, "Quitar", tint = Palette.Ash) }
        }
    }
    Spacer(Modifier.height(4.dp))
    Segmented(listOf(false, true), isFlaw, { if (it) "Defecto" else "Mérito" }) { isFlaw = it }
    GothicField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
    CountStepper("Puntos", points, { points = it }, 1..7)
    GothicButton(
        enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth(),
        onClick = { vm.addMeritFlaw(MeritFlaw(name.trim(), points, isFlaw)); name = ""; points = 1 },
    ) { Text(if (isFlaw) "Agregar defecto" else "Agregar mérito") }
}

// ---------------------------------------------------------------- Resumen

@Composable
private fun SummaryStep(state: EditorState, vm: CharacterEditorViewModel) {
    val c = state.character
    val s = state.summary
    val gen = Generation.of(c.generation)
    var xp by remember { mutableIntStateOf(1) }
    val sections = buildList<@Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit> {
        add {
            SectionTitle("Sangre y voluntad")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StatLine("Generación", "${gen.generation}ª")
                StatLine("Reserva de sangre", "${if (c.creation.finalized) c.bloodCurrent else gen.bloodPool} / ${BloodRules.maxPool(c)}")
                StatLine("Sangre por turno", "${gen.bloodPerTurn}")
                StatLine("Rasgo máximo", "${gen.maxTrait}")
                StatLine("Humanidad", "${c.effectiveHumanity}")
                StatLine("Fuerza de Voluntad", "${c.effectiveWillpower} / ${c.effectiveWillpowerMax}")
            }
        }
        add {
            SectionTitle("Estado de la ficha")
            if (c.creation.finalized) {
                Text("Ficha finalizada. Los puntos nuevos se compran con experiencia.", style = MaterialTheme.typography.bodyMedium, color = Palette.Gold)
                StatLine("Experiencia disponible", "${XpRules.available(c)} de ${c.experienceTotal}")
            } else {
                if (s.blockers.isEmpty()) Text("Todo en orden: podés finalizar la ficha.", style = MaterialTheme.typography.bodyMedium, color = Palette.Gold)
                if (s.blockers.isNotEmpty() || s.warnings.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    s.blockers.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = Palette.BloodBright) }
                    s.warnings.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = Palette.Gold) }
                }
                GothicButton(onClick = vm::finalize, enabled = s.blockers.isEmpty() && !state.saving, modifier = Modifier.fillMaxWidth()) {
                    Text("Finalizar ficha")
                }
                IronButton(onClick = vm::reset, modifier = Modifier.fillMaxWidth()) { Text("Reiniciar puntos") }
            }
        }
        if (vm.isMaster) add {
            SectionTitle("Narrador")
            CountStepper("Experiencia a otorgar", xp, { xp = it }, 1..50)
            GothicButton(onClick = { vm.grantXp(xp) }, modifier = Modifier.fillMaxWidth()) { Text("Dar $xp PX") }
            if (c.creation.finalized) IronButton(onClick = vm::reopen, modifier = Modifier.fillMaxWidth()) { Text("Reabrir creación") }
            Hint("El interruptor «Libre» de arriba permite cambiar cualquier valor sin reglas.")
        }
        add {
            SectionTitle("Notas")
            if (!vm.isMaster) Hint("El Narrador puede otorgarte experiencia y corregir la ficha.")
            GothicField(c.notes, vm::setNotes, Modifier.fillMaxWidth(), placeholder = { Text("Historia, contactos, deudas…") }, minLines = 5)
        }
    }
    SheetColumns(*sections.toTypedArray())
}
