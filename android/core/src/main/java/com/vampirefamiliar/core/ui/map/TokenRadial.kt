package com.vampirefamiliar.core.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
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

/** The token's radial menu + the dialogs it opens. */
@Composable
fun TokenRadial(vm: SessionViewModel, token: BoardToken, center: Offset, inCombat: Boolean, onDismiss: () -> Unit) {
    var expanded by remember(token.id) { mutableStateOf<Discipline?>(null) }
    var modal by remember(token.id) { mutableStateOf<RadialModal?>(null) }
    val c = token.row.sheet
    val locked = c.turn.actionsLocked && !vm.isMaster

    val inner = buildList {
        add(RadialItem("blood", "Sangre", Icons.Filled.WaterDrop, "${c.bloodCurrent}/${BloodRules.maxPool(c)}", tint = Palette.BloodBright))
        add(RadialItem("wp", "Voluntad", Icons.Filled.SelfImprovement, "${c.effectiveWillpower}/${c.effectiveWillpowerMax}", tint = Palette.Willpower))
        add(RadialItem("health", Health.level(c.damage)?.label ?: "Ileso", face = { HealthFace(c.damage.size) }))
        c.disciplines.filterValues { it > 0 }.toSortedMap().forEach { (d, dots) ->
            add(RadialItem("disc:${d.name}", d.label, d.vector(), "●".repeat(dots), enabled = !locked, tint = Palette.Gold))
        }
        add(RadialItem("abilities", "Habilidades", Icons.Filled.Checklist, enabled = !locked))
        add(RadialItem("attack", "Atacar", Icons.Filled.SportsMma, enabled = !locked, tint = Palette.BloodBright))
        add(RadialItem("inventory", "Inventario", Icons.Filled.Backpack))
        add(RadialItem("sheet", "Hoja", Icons.Filled.Description))
        if (vm.isMaster && c.turn.actionsLocked) add(RadialItem("unlock", "Desbloquear", Icons.Filled.LockOpen, tint = Palette.Gold))
    }
    val outer = expanded?.let { d ->
        DisciplineCatalog.powersFor(d, c.disc(d)).map { p ->
            RadialItem("power:${p.level}", p.name, d.vector(), "Nv ${p.level}", tint = Palette.Gold)
        }
    }

    RadialMenu(
        center = center,
        inner = inner,
        outer = outer,
        outerAnchor = expanded?.let { "disc:${it.name}" },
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
                item.key.startsWith("disc:") -> {
                    val d = Discipline.valueOf(item.key.removePrefix("disc:"))
                    if (d.hasLevelPowers) expanded = d
                    else DisciplineCatalog.scaling(d, c.disc(d))?.let { modal = RadialModal.Power(it) }
                }
            }
        },
        onOuter = { item ->
            val d = expanded ?: return@RadialMenu
            val level = item.key.removePrefix("power:").toInt()
            DisciplineCatalog.powersFor(d, c.disc(d)).firstOrNull { it.level == level }?.let { modal = RadialModal.Power(it) }
        },
        onDismissOuter = { expanded = null },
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
