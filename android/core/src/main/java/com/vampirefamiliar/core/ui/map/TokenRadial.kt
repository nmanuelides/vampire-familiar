package com.vampirefamiliar.core.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.data.DisciplineCatalog
import com.vampirefamiliar.core.data.DisciplinePower
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.ui.Palette

fun Discipline.vector(): ImageVector = when (this) {
    Discipline.ANIMALISM -> Icons.Filled.Pets
    Discipline.AUSPEX -> Icons.Filled.Visibility
    Discipline.CELERITY -> Icons.Filled.Bolt
    Discipline.CHIMERSTRY -> Icons.Filled.AutoAwesome
    Discipline.DEMENTATION -> Icons.Filled.Psychology
    Discipline.DOMINATE -> Icons.Filled.RecordVoiceOver
    Discipline.FORTITUDE -> Icons.Filled.Shield
    Discipline.NECROMANCY -> Icons.Filled.Dangerous
    Discipline.OBFUSCATE -> Icons.Filled.VisibilityOff
    Discipline.OBTENEBRATION -> Icons.Filled.DarkMode
    Discipline.POTENCE -> Icons.Filled.FitnessCenter
    Discipline.PRESENCE -> Icons.Filled.Stars
    Discipline.PROTEAN -> Icons.Filled.Transform
    Discipline.QUIETUS -> Icons.Filled.Science
    Discipline.SERPENTIS -> Icons.Filled.Gesture
    Discipline.THAUMATURGY -> Icons.Filled.Bloodtype
    Discipline.VICISSITUDE -> Icons.Filled.Face
}

/** What the radial opened, shown as a dialog over the board. */
sealed interface RadialModal {
    data object Blood : RadialModal
    data object Willpower : RadialModal
    data object Health : RadialModal
    data object Abilities : RadialModal
    data object Inventory : RadialModal
    data object Sheet : RadialModal
    data object Attack : RadialModal
    data class Power(val power: DisciplinePower) : RadialModal
}

/** Qué muestra el segundo anillo: la lista de disciplinas o los poderes de una. */
private sealed interface OuterRing {
    data object Disciplines : OuterRing
    data class Powers(val discipline: Discipline) : OuterRing
}

/** The token's radial menu + the dialogs it opens. */
@Composable
fun TokenRadial(vm: SessionViewModel, token: BoardToken, center: Offset, inCombat: Boolean, onDismiss: () -> Unit) {
    var ring by remember(token.id) { mutableStateOf<OuterRing?>(null) }
    var modal by remember(token.id) { mutableStateOf<RadialModal?>(null) }
    val c = token.row.sheet
    val locked = c.turn.actionsLocked && !vm.isMaster

    val inner = buildList {
        add(RadialItem("blood", "Sangre", Icons.Filled.WaterDrop, "${c.bloodCurrent}/${BloodRules.maxPool(c)}", tint = Palette.BloodBright))
        add(RadialItem("wp", "Voluntad", Icons.Filled.SelfImprovement, "${c.effectiveWillpower}/${c.effectiveWillpowerMax}", tint = Palette.Willpower))
        add(RadialItem("health", Health.level(c.damage)?.label ?: "Ileso", face = { HealthFace(c.damage.size) }))
        val known = c.disciplines.count { it.value > 0 }
        if (known > 0) add(RadialItem("disciplines", "Disciplinas", Icons.Filled.AutoAwesome, "$known", enabled = !locked, tint = Palette.Gold))
        add(RadialItem("abilities", "Habilidades", Icons.Filled.Checklist, enabled = !locked))
        add(RadialItem("attack", "Atacar", Icons.Filled.SportsMma, enabled = !locked && vm.canAct(token), tint = Palette.BloodBright))
        add(RadialItem("inventory", "Inventario", Icons.Filled.Backpack))
        add(RadialItem("sheet", "Hoja", Icons.Filled.Description))
        if (vm.isMaster && c.turn.actionsLocked) add(RadialItem("unlock", "Desbloquear", Icons.Filled.LockOpen, tint = Palette.Gold))
    }
    val outer = when (val r = ring) {
        null -> null
        OuterRing.Disciplines -> c.disciplines.filterValues { it > 0 }.toSortedMap().map { (d, dots) ->
            RadialItem("disc:${d.name}", d.label, d.vector(), "●".repeat(dots), tint = Palette.Gold)
        }
        is OuterRing.Powers -> listOf(RadialItem("back", "Volver", Icons.AutoMirrored.Filled.ArrowBack, tint = Palette.Ash)) +
            DisciplineCatalog.powersFor(r.discipline, c.disc(r.discipline)).map { p ->
                RadialItem("power:${p.level}", p.name, r.discipline.vector(), "Nv ${p.level}", tint = Palette.Gold)
            }
    }

    RadialMenu(
        center = center,
        inner = inner,
        outer = outer,
        outerAnchor = ring?.let { "disciplines" },
        centerLabel = when {
            c.turn.actionsLocked -> "BLOQUEADO: ${c.turn.lockReason.ifBlank { "turno" }.uppercase()}"
            c.turn.extraActions > 0 -> "+${c.turn.extraActions} ACCIÓN(ES)"
            else -> null
        },
        onInner = { item ->
            when {
                item.key == "blood" -> modal = RadialModal.Blood
                item.key == "wp" -> modal = RadialModal.Willpower
                item.key == "health" -> modal = RadialModal.Health
                item.key == "abilities" -> modal = RadialModal.Abilities
                item.key == "attack" -> modal = RadialModal.Attack
                item.key == "inventory" -> modal = RadialModal.Inventory
                item.key == "sheet" -> modal = RadialModal.Sheet
                item.key == "unlock" -> vm.unlock(token.id)
                item.key == "disciplines" -> ring = OuterRing.Disciplines
            }
        },
        onOuter = { item ->
            when {
                item.key == "back" -> ring = OuterRing.Disciplines
                item.key.startsWith("disc:") -> {
                    val d = Discipline.valueOf(item.key.removePrefix("disc:"))
                    if (d.hasLevelPowers) ring = OuterRing.Powers(d)
                    else DisciplineCatalog.scaling(d, c.disc(d))?.let { modal = RadialModal.Power(it) }
                }
                item.key.startsWith("power:") -> {
                    val d = (ring as? OuterRing.Powers)?.discipline ?: return@RadialMenu
                    val level = item.key.removePrefix("power:").toInt()
                    DisciplineCatalog.powersFor(d, c.disc(d)).firstOrNull { it.level == level }?.let { modal = RadialModal.Power(it) }
                }
            }
        },
        // Tocar afuera: de los poderes vuelve a las disciplinas; de ahí, cierra el anillo.
        onDismissOuter = { ring = if (ring is OuterRing.Powers) OuterRing.Disciplines else null },
        depth = if (ring is OuterRing.Powers) 2 else 1,
        onDismiss = onDismiss,
    )

    modal?.let { m -> RadialDialogs(vm, token, m, inCombat, onClose = { modal = null }) }
}

@Composable
private fun HealthFace(damage: Int) {
    Row {
        repeat(Health.LEVELS) { i ->
            Box(Modifier.padding(horizontal = 0.5.dp).size(4.dp, 12.dp).background(if (i < damage) Palette.BloodBright else Palette.Bone.copy(alpha = 0.7f)))
        }
    }
}
