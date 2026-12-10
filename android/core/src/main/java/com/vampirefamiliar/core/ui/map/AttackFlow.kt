package com.vampirefamiliar.core.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.rules.CombatRules
import com.vampirefamiliar.core.rules.Dice
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.rules.HouseRules
import com.vampirefamiliar.core.rules.RollResult
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.rules.WeaponKind
import com.vampirefamiliar.core.ui.ClanIcon
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.RollFaces
import com.vampirefamiliar.core.ui.editor.CountStepper
import com.vampirefamiliar.core.ui.editor.Hint
import com.vampirefamiliar.core.ui.editor.SectionTitle
import com.vampirefamiliar.core.ui.editor.Segmented
import com.vampirefamiliar.core.ui.editor.StatLine
import com.vampirefamiliar.core.ui.items.fmtMeters
import kotlin.math.hypot

/*
 * Ataque encadenado, todo en una misma ventana y paso a paso:
 *   1. preparar (cobertura, apuntar) y tirar el ataque;
 *   2. si pega, el objetivo esquiva o no;
 *   3. tirada de daño (arma + Fuerza, + éxitos extra; Potencia suma éxitos automáticos);
 *   4. absorción del objetivo (Resistencia + Fortaleza + armadura, según el tipo de daño);
 *   5. resultado, que se aplica solo a la ficha del objetivo.
 */

private enum class Step { SETUP, ATTACKED, DODGED, DAMAGED, SOAKED }

@Composable
fun AttackFlow(vm: SessionViewModel, attacker: BoardToken, target: BoardToken, weapon: Weapon, onClose: () -> Unit) {
    val a = attacker.row.sheet
    val d = target.row.sheet
    val distance = hypot(attacker.token.xM - target.token.xM, attacker.token.yM - target.token.yM)
    val entry = a.inventory.firstOrNull { it.equipped && it.item.asWeapon()?.id == weapon.id }
    val ammo = entry?.ammo
    val shots = if (weapon.kind == WeaponKind.FIREARM && ammo != null) 1 else 0

    var step by remember { mutableStateOf(Step.SETUP) }
    var cover by remember { mutableIntStateOf(0) }
    var aim by remember { mutableIntStateOf(0) }
    var attack by remember { mutableStateOf<RollResult?>(null) }
    var dodge by remember { mutableStateOf<RollResult?>(null) }
    var damage by remember { mutableStateOf<RollResult?>(null) }
    var soak by remember { mutableStateOf<RollResult?>(null) }
    var done by remember { mutableStateOf(false) }

    val plan = CombatRules.attackPool(a, weapon, distance, cover, aim)
    val net = (attack?.successes ?: 0) - (dodge?.successes ?: 0)
    val who = "${a.name.ifBlank { "?" }} → ${d.name.ifBlank { "?" }}"

    fun finish(applied: Int, type: DamageType, text: String) {
        if (done) return
        done = true
        vm.finishAttack(attacker.id, target.id, weapon, shots, applied, type, text)
    }

    Dialog(onDismissRequest = { if (step == Step.SETUP || done) onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GothicPanel(Modifier.padding(16.dp).widthIn(max = 560.dp)) {
            Column(Modifier.heightIn(max = 680.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClanIcon(a.clan, null, Modifier.size(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(who, style = MaterialTheme.typography.titleMedium)
                        Text("${weapon.name} · ${fmtMeters(distance)} m", style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
                    }
                    ClanIcon(d.clan, null, Modifier.size(32.dp), tint = Palette.BloodBright)
                }

                // 1. Ataque ---------------------------------------------------------
                SectionTitle("Ataque", "${plan.pool} dados · dif ${plan.difficulty}", Palette.Gold)
                if (step == Step.SETUP) {
                    Hint(plan.label + plan.notes.joinToString("") { " · $it" })
                    Segmented(listOf(0, 1, 2), cover, { when (it) { 0 -> "Sin cobertura"; 1 -> "Parcial +1"; else -> "Total +2" } }) { cover = it }
                    if (weapon.isRanged) CountStepper("Apuntar (dados extra)", aim, { aim = it }, 0..a.attrEffective(Attribute.PERCEPTION))
                    if (ammo != null) StatLine("Munición", "$ammo / ${weapon.clip}")
                    val empty = ammo == 0
                    if (empty) Hint("Sin munición: recargá desde el Inventario.", Palette.BloodBright)
                    GothicButton(
                        onClick = { attack = Dice.roll(plan.pool, plan.difficulty); step = Step.ATTACKED },
                        enabled = !empty, modifier = Modifier.fillMaxWidth(),
                    ) { Text("Tirar ataque") }
                } else attack?.let { RollFaces(it) }

                // 2. Esquiva --------------------------------------------------------
                val hit = (attack?.successes ?: 0) > 0
                if (step == Step.ATTACKED && !hit) {
                    val botch = attack?.botch == true
                    Text(if (botch) "¡Fracaso total! El ataque sale muy mal." else "No pega.", color = Palette.Ash)
                    GothicButton(onClick = { finish(0, weapon.damageType, "$who: ${if (botch) "fracaso total" else "falla"} con ${weapon.name}"); onClose() },
                        modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
                }
                if (step == Step.ATTACKED && hit) {
                    val pool = CombatRules.dodgePool(d)
                    Text("¿${d.name.ifBlank { "El objetivo" }} esquiva?", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IronButton(onClick = { step = Step.DODGED }, modifier = Modifier.weight(1f)) { Text("No esquiva") }
                        GothicButton(onClick = { dodge = Dice.roll(pool, Dice.DEFAULT_DIFFICULTY); step = Step.DODGED }, modifier = Modifier.weight(1f)) {
                            Text("Esquiva ($pool)")
                        }
                    }
                }
                if (step.ordinal >= Step.DODGED.ordinal && dodge != null) {
                    SectionTitle("Esquiva", "${CombatRules.dodgePool(d)} dados · dif 6")
                    dodge?.let { RollFaces(it) }
                }
                if (step == Step.DODGED) {
                    if (net <= 0) {
                        Text("Lo esquiva.", color = Palette.Ash)
                        GothicButton(onClick = { finish(0, weapon.damageType, "$who: lo esquiva (${weapon.name})"); onClose() },
                            modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
                    } else {
                        Text("Pega con $net éxito(s).", style = MaterialTheme.typography.titleSmall, color = Palette.Gold)
                        GothicButton(onClick = {
                            damage = Dice.roll(CombatRules.damagePool(a, weapon, net), Dice.DEFAULT_DIFFICULTY,
                                autoSuccesses = CombatRules.damageAutoSuccesses(a, weapon))
                            step = Step.DAMAGED
                        }, modifier = Modifier.fillMaxWidth()) { Text("Tirar daño") }
                    }
                }

                // 3. Daño -----------------------------------------------------------
                if (step.ordinal >= Step.DAMAGED.ordinal) {
                    val auto = CombatRules.damageAutoSuccesses(a, weapon)
                    SectionTitle("Daño ${weapon.damageType.label.lowercase()}",
                        "${CombatRules.damagePool(a, weapon, net)} dados" + if (auto > 0) " + $auto Potencia" else "", Palette.BloodBright)
                    damage?.let { RollFaces(it) }
                }
                if (step == Step.DAMAGED) GothicButton(onClick = {
                    soak = Dice.roll(CombatRules.soakPool(d, weapon.damageType), Dice.DEFAULT_DIFFICULTY)
                    step = Step.SOAKED
                }, modifier = Modifier.fillMaxWidth()) { Text("Tirar absorción") }

                // 4–5. Absorción y resultado ------------------------------------------
                if (step == Step.SOAKED) {
                    val soakPool = CombatRules.soakPool(d, weapon.damageType)
                    SectionTitle("Absorción", "$soakPool dados · dif 6")
                    if (soakPool == 0) Hint(if (weapon.damageType == DamageType.AGGRAVATED) "El daño agravado solo se absorbe con Fortaleza." else "No tiene con qué absorber.")
                    soak?.let { if (soakPool > 0) RollFaces(it) }
                    val outcome = CombatRules.resolveDamage(damage?.successes ?: 0, soak?.successes ?: 0, weapon.damageType, isVampire = true, HouseRules())
                    val after = Health.level(Health.applyDamage(d.damage, outcome.type, outcome.applied))
                    Text(
                        if (outcome.applied > 0) "${outcome.applied} de daño ${outcome.type.label.lowercase()}" else "No le hace daño",
                        style = MaterialTheme.typography.titleLarge, color = if (outcome.applied > 0) Palette.BloodBright else Palette.Ash,
                    )
                    Hint(outcome.note + if (outcome.applied > 0) " · queda ${after?.label?.lowercase() ?: "ileso"}" else "")
                    GothicButton(onClick = {
                        val text = if (outcome.applied > 0) "$who: ${outcome.applied} de daño ${outcome.type.label.lowercase()} con ${weapon.name}"
                        else "$who: pega con ${weapon.name} pero no hace daño"
                        finish(outcome.applied, outcome.type, text)
                        onClose()
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (outcome.applied > 0) "Aplicar daño" else "Cerrar") }
                }

                if (step == Step.SETUP) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GhostButton(onClick = onClose) { Text("Cancelar") }
                }
            }
        }
    }
}
