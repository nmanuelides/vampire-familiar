@file:OptIn(ExperimentalLayoutApi::class)

package com.vampirefamiliar.core.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.IronButton
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.HealthLevel
import com.vampirefamiliar.core.rules.BloodResult
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.rules.DisciplineRules
import com.vampirefamiliar.core.rules.Generation
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.rules.InventoryRules
import com.vampirefamiliar.core.rules.Movement
import com.vampirefamiliar.core.rules.WillpowerRules
import com.vampirefamiliar.core.ui.DotRating
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.RollPanel
import com.vampirefamiliar.core.ui.editor.CharacterEditor
import com.vampirefamiliar.core.ui.editor.SectionTitle
import com.vampirefamiliar.core.ui.editor.StatLine
import com.vampirefamiliar.core.ui.items.ItemThumb
import com.vampirefamiliar.core.ui.items.Stepper
import com.vampirefamiliar.core.ui.items.fmtMeters
import com.vampirefamiliar.core.ui.items.statLine

@Composable
fun RadialDialogs(vm: SessionViewModel, token: BoardToken, modal: RadialModal, inCombat: Boolean, onClose: () -> Unit) {
    if (modal == RadialModal.Sheet) {
        Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(Palette.Abyss)) {
                CharacterEditor(token.row, vm.isMaster) { onClose(); vm.reload() }
            }
        }
        return
    }
    val c = token.row.sheet
    Frame(onClose) {
        when (modal) {
            RadialModal.Blood -> BloodContent(vm, token, c, inCombat)
            RadialModal.Willpower -> WillpowerContent(vm, token, c)
            RadialModal.Health -> HealthContent(vm, token, c)
            RadialModal.Abilities -> AbilitiesContent(vm, token, c)
            RadialModal.Inventory -> InventoryContent(vm, token, c)
            RadialModal.Attack -> AttackContent(vm, token, c, onClose)
            is RadialModal.Power -> PowerContent(vm, token, c, modal)
            RadialModal.Sheet -> Unit
        }
    }
}

@Composable
private fun Frame(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GothicPanel(Modifier.padding(16.dp).widthIn(max = 560.dp)) {
            Column(Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { GhostButton(onClick = onClose) { Text("Cerrar") } }
            }
        }
    }
}

@Composable
private fun Feedback(text: String?) {
    if (text != null) Text(text, color = Palette.Gold, modifier = Modifier.fillMaxWidth().border(1.dp, Palette.DeepRed).padding(8.dp))
}

/** Row of cells: filled = current, outlined = empty, faded = above max of the pool display. */
@Composable
private fun PoolBar(current: Int, max: Int, color: Color) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(max) { i ->
            Box(Modifier.size(width = 16.dp, height = 22.dp).border(1.dp, color).background(if (i < current) color else Color.Transparent))
        }
    }
}

// ---------------------------------------------------------------- Blood

private enum class BloodPage { MAIN, SPEND, HEAL, BOOST, OTHER }

@Composable
private fun BloodContent(vm: SessionViewModel, token: BoardToken, c: Character, inCombat: Boolean) {
    var page by remember { mutableStateOf(BloodPage.MAIN) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val gen = Generation.of(c.generation)
    fun run(op: (Character) -> BloodResult) { feedback = vm.apply(token.id, op) }

    SectionTitle("Sangre", "${c.bloodCurrent} / ${gen.bloodPool}", Palette.BloodBright)
    PoolBar(c.bloodCurrent, gen.bloodPool, Palette.Crimson)
    Text("Generación ${gen.generation}ª: podés gastar hasta ${gen.bloodPerTurn} por turno. Disponible ahora: ${BloodRules.availableThisTurn(c)}.",
        style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
    Feedback(feedback)
    when (page) {
        BloodPage.MAIN -> {
            GothicButton(onClick = { page = BloodPage.SPEND }, modifier = Modifier.fillMaxWidth(), enabled = c.bloodCurrent > 0) { Text("Gastar sangre") }
            if (vm.isMaster) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IronButton(onClick = { vm.edit(token.id) { it.copy(bloodCurrent = (it.bloodCurrent + 1).coerceAtMost(gen.bloodPool)) } }) { Text("Alimentarse +1") }
                IronButton(onClick = { vm.edit(token.id) { it.copy(bloodCurrent = (it.bloodCurrent - 1).coerceAtLeast(0)) } }) { Text("Quitar −1") }
            }
        }
        BloodPage.SPEND -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Curar", "Cerrar heridas", Modifier.weight(1f)) { page = BloodPage.HEAL }
                Choice("Aumentar", "Atributos físicos", Modifier.weight(1f)) { page = BloodPage.BOOST }
            }
            GhostButton(onClick = { page = BloodPage.OTHER }) { Text("Otro uso (rubor de vida, despertar…)", color = Palette.Ash) }
        }
        BloodPage.HEAL -> {
            var levels by remember { mutableIntStateOf(1) }
            val healable = c.damage.count { it != DamageType.AGGRAVATED }
            Text("Cada punto de sangre cura un nivel de daño contundente o letal." +
                if (inCombat) " En combate solo podés curar 1 nivel por turno y curarte ocupa todo tu turno: el resto de tus acciones queda bloqueado hasta el próximo turno." else "")
            Text("El daño agravado cuesta 5 de sangre y 1 de FV por nivel, y solo se cura descansando.", style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
            DamageBoxes(c.damage)
            if (!inCombat && healable > 1) Stepper("Niveles a curar", levels, 1..healable) { levels = it }
            GothicButton(enabled = healable > 0, onClick = { run { BloodRules.heal(it, levels, inCombat) } }, modifier = Modifier.fillMaxWidth()) {
                Text(if (inCombat) "Curar 1 nivel (usa el turno)" else "Curar $levels nivel(es)")
            }
            if (vm.isMaster && DamageType.AGGRAVATED in c.damage) IronButton(onClick = { run { BloodRules.healAggravated(it) } }, modifier = Modifier.fillMaxWidth()) {
                Text("Curar 1 agravado (descanso)")
            }
            GhostButton(onClick = { page = BloodPage.SPEND }) { Text("← Volver") }
        }
        BloodPage.BOOST -> {
            Text("+1 por punto de sangre hasta el final de la escena. Tope: ${gen.maxTrait} (tu generación).")
            listOf(Attribute.STRENGTH, Attribute.DEXTERITY, Attribute.STAMINA).forEach { a ->
                val eff = c.attrEffective(a)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(a.label, style = MaterialTheme.typography.titleMedium)
                        Text(if (eff > c.attr(a)) "Base ${c.attr(a)} · ahora $eff" else "Base ${c.attr(a)}", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                    }
                    DotRating(eff, max = maxOf(5, gen.maxTrait))
                    GhostButton(enabled = eff < gen.maxTrait, onClick = { run { BloodRules.boost(it, a, 1) } }) { Text("+1") }
                }
            }
            GhostButton(onClick = { page = BloodPage.SPEND }) { Text("← Volver") }
        }
        BloodPage.OTHER -> {
            var amount by remember { mutableIntStateOf(1) }
            var reason by remember { mutableStateOf("Rubor de vida") }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Rubor de vida", "Despertar", "Ritual", "Otro").forEach { r -> FilterChip(r == reason, { reason = r }, label = { Text(r) }) }
            }
            Stepper("Cantidad", amount, 1..gen.bloodPerTurn) { amount = it }
            GothicButton(onClick = { run { BloodRules.spendBlood(it, amount, reason) } }, modifier = Modifier.fillMaxWidth()) { Text("Gastar $amount") }
            GhostButton(onClick = { page = BloodPage.SPEND }) { Text("← Volver") }
        }
    }
}

@Composable
private fun Choice(title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.border(1.dp, Palette.Crimson).background(Palette.DeepRed.copy(alpha = 0.4f)).clickable(onClick = onClick).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
    }
}

@Composable
private fun DamageBoxes(damage: List<DamageType>) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(Health.LEVELS) { i ->
            Box(Modifier.size(28.dp).border(1.dp, Palette.Ash), contentAlignment = Alignment.Center) {
                damage.getOrNull(i)?.let { Text(it.symbol, color = Palette.BloodBright, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

// ---------------------------------------------------------------- Willpower

@Composable
private fun WillpowerContent(vm: SessionViewModel, token: BoardToken, c: Character) {
    var feedback by remember { mutableStateOf<String?>(null) }
    SectionTitle("Fuerza de Voluntad", "${c.effectiveWillpower} / ${c.effectiveWillpowerMax}", Palette.Willpower)
    PoolBar(c.effectiveWillpower, c.effectiveWillpowerMax, Palette.Willpower)
    Text("Máximo 1 punto por turno. Se recupera 1 por sesión o cuando el Narrador lo otorga.", style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
    Feedback(feedback)
    WillpowerRules.Use.entries.forEach { use ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(use.label, style = MaterialTheme.typography.titleMedium)
                Text(use.description, style = MaterialTheme.typography.bodyMedium, color = Palette.Ash)
            }
            GhostButton(onClick = { feedback = vm.apply(token.id) { WillpowerRules.spend(it, use) } }) { Text("Usar") }
        }
    }
    if (vm.isMaster) IronButton(onClick = { vm.edit(token.id) { WillpowerRules.regain(it) } }) { Text("Recuperar 1") }
}

// ---------------------------------------------------------------- Health

@Composable
private fun HealthContent(vm: SessionViewModel, token: BoardToken, c: Character) {
    SectionTitle("Salud", Health.level(c.damage)?.label ?: "Ileso")
    HealthLevel.entries.forEachIndexed { i, level ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(level.label, Modifier.weight(1f))
            Text(if (level.penalty < 0) "${level.penalty}" else "", Modifier.width(32.dp), color = Palette.Ash)
            Box(Modifier.size(24.dp).border(1.dp, Palette.Ash), contentAlignment = Alignment.Center) {
                c.damage.getOrNull(i)?.let { Text(it.symbol, color = Palette.BloodBright) }
            }
        }
    }
    HorizontalDivider(color = Palette.DeepRed)
    StatLine("Penalización a las tiradas", "${Health.dicePenalty(c.damage)} dados")
    StatLine("Movimiento máximo", "${fmtMeters(Movement.limit(c))} m")
    if (vm.isMaster) {
        var type by remember { mutableStateOf(DamageType.LETHAL) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DamageType.entries.forEach { t -> FilterChip(t == type, { type = t }, label = { Text("${t.symbol} ${t.label}") }) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IronButton(onClick = { vm.edit(token.id) { it.copy(damage = Health.applyDamage(it.damage, type, 1)) } }) { Text("Dañar 1") }
            IronButton(onClick = { vm.edit(token.id) { it.copy(damage = Health.heal(it.damage, type, 1)) } }) { Text("Curar 1") }
        }
    }
}

// ---------------------------------------------------------------- Discipline power

@Composable
private fun PowerContent(vm: SessionViewModel, token: BoardToken, c: Character, modal: RadialModal.Power) {
    val p = modal.power
    var feedback by remember { mutableStateOf<String?>(null) }
    var paid by remember { mutableStateOf(!p.activatable) }
    SectionTitle(p.name, "${p.discipline.label} ${p.level}", Palette.Gold)
    Text(p.description)
    val costs = listOfNotNull(
        p.blood.takeIf { it > 0 }?.let { "$it sangre" },
        p.willpower.takeIf { it > 0 }?.let { "$it FV" },
    )
    if (costs.isNotEmpty()) Text("Costo: ${costs.joinToString(" + ")}", color = Palette.BloodBright)
    p.roll?.let { r -> Text("Tirada: ${r.label} = ${r.dice(c)} dados · Dificultad ${r.difficultyText}", color = Palette.Gold) }
        ?: Text("No requiere tirada.", color = Palette.Ash)
    Feedback(feedback)
    if (p.activatable && !paid) {
        GothicButton(onClick = {
            val t = vm.token(token.id) ?: return@GothicButton
            when (val r = DisciplineRules.use(t.row.sheet, p)) {
                is BloodResult.Ok -> { vm.updateSheet(token.id, r.character); feedback = r.message; paid = true }
                is BloodResult.Denied -> feedback = r.reason
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Usar") }
    }
    val roll = p.roll
    if (roll != null && paid) {
        RollPanel(
            pool = roll.dice(c), difficulty = roll.difficulty ?: 6, label = "${roll.label} · dif ${roll.difficultyText}",
            canSpendWillpower = c.effectiveWillpower > 0 && !c.turn.willpowerSpentThisTurn,
            onWillpower = { vm.apply(token.id) { WillpowerRules.spend(it, WillpowerRules.Use.AUTO_SUCCESS) }.also { feedback = it }; true },
        )
    }
}

// ---------------------------------------------------------------- Abilities (free roll builder)

@Composable
private fun AbilitiesContent(vm: SessionViewModel, token: BoardToken, c: Character) {
    var attr by remember { mutableStateOf(Attribute.DEXTERITY) }
    var abil by remember { mutableStateOf<Ability?>(null) }
    SectionTitle("Habilidades", "Armá la tirada")
    Text("Atributo", style = MaterialTheme.typography.labelLarge, color = Palette.Ash)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Attribute.entries.forEach { a -> FilterChip(a == attr, { attr = a }, label = { Text("${a.label} ${c.attrEffective(a)}") }) }
    }
    Text("Habilidad", style = MaterialTheme.typography.labelLarge, color = Palette.Ash)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(abil == null, { abil = null }, label = { Text("Ninguna") })
        Ability.entries.sortedByDescending { c.abil(it) }.forEach { a ->
            FilterChip(a == abil, { abil = a }, label = { Text("${a.label} ${c.abil(a)}") })
        }
    }
    val pool = (c.attrEffective(attr) + (abil?.let { c.abilEffective(it) } ?: 0) + Health.dicePenalty(c.damage)).coerceAtLeast(0)
    val label = attr.label + (abil?.let { " + ${it.label}" } ?: "")
    RollPanel(
        pool = pool, difficulty = 6, label = label,
        canSpendWillpower = c.effectiveWillpower > 0 && !c.turn.willpowerSpentThisTurn,
        onWillpower = { vm.apply(token.id) { WillpowerRules.spend(it, WillpowerRules.Use.AUTO_SUCCESS) }; true },
    )
}

// ---------------------------------------------------------------- Inventory

@Composable
private fun InventoryContent(vm: SessionViewModel, token: BoardToken, c: Character) {
    var feedback by remember { mutableStateOf<String?>(null) }
    SectionTitle("Inventario")
    Feedback(feedback)
    if (c.inventory.isEmpty()) Text("Sin objetos.", color = Palette.Ash)
    c.inventory.forEachIndexed { i, e ->
        Row(Modifier.fillMaxWidth().border(1.dp, if (e.equipped) Palette.BloodBright else Palette.DeepRed).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ItemThumb(e.item, 40.dp)
            Column(Modifier.weight(1f)) {
                Text(e.item.name + if (e.quantity > 1) " ×${e.quantity}" else "")
                Text(e.item.statLine(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                e.ammo?.let { Text("Munición $it / ${e.item.weapon?.clip}", style = MaterialTheme.typography.labelSmall, color = Palette.Gold) }
            }
            if (e.ammo != null && e.ammo < (e.item.weapon?.clip ?: 0)) GhostButton(onClick = { vm.edit(token.id) { InventoryRules.reload(it, i) } }) { Text("Recargar") }
            if (e.item.weapon != null || e.item.armor != null) GhostButton(onClick = {
                val (next, err) = InventoryRules.toggleEquip(c, i)
                if (err != null) feedback = err else vm.updateSheet(token.id, next)
            }) { Text(if (e.equipped) "Guardar" else "Equipar") }
        }
    }
}

// ---------------------------------------------------------------- Ataque

/** Elegir con qué atacar: las armas en mano, puños y mordisco. Después se elige el objetivo en el mapa. */
@Composable
private fun AttackContent(vm: SessionViewModel, token: BoardToken, c: Character, onClose: () -> Unit) {
    SectionTitle("Atacar", "Elegí el arma")
    // Primero las que tiene en mano; después las que lleva encima.
    val carried = c.inventory.sortedByDescending { it.equipped }.mapNotNull { e -> e.item.asWeapon()?.let { it to e.ammo } }
        .distinctBy { it.first.id }
    val options = carried + listOf(com.vampirefamiliar.core.rules.Weapon.FISTS to null, com.vampirefamiliar.core.rules.Weapon.BITE to null)
    if (carried.isEmpty()) Text("No lleva armas: el Narrador se las agrega desde el Inventario.", style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
    options.forEach { (w, ammo) ->
        val plan = com.vampirefamiliar.core.rules.CombatRules.attackPool(c, w, if (w.isRanged) w.rangeMeters / 2 else 1.0)
        Row(
            Modifier.fillMaxWidth().border(1.dp, Palette.DeepRed).clickable(enabled = ammo != 0) {
                vm.startTargeting(token.id, w); onClose()
            }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(w.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${plan.pool} dados · dif ${plan.difficulty} · daño ${w.damage}${if (w.addsStrength) "+Fue" else ""} ${w.damageType.symbol}" +
                        if (w.isRanged) " · ${fmtMeters(w.rangeMeters)} m" else " · cuerpo a cuerpo",
                    style = MaterialTheme.typography.bodySmall, color = Palette.Ash,
                )
            }
            ammo?.let { Text(if (it == 0) "Sin balas" else "$it balas", style = MaterialTheme.typography.bodySmall, color = if (it == 0) Palette.BloodBright else Palette.Gold) }
        }
    }
}
