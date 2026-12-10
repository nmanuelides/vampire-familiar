package com.vampirefamiliar.core.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.rules.CombatRules
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.rules.HouseRules
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.rules.WeaponKind
import com.vampirefamiliar.core.ui.ChamferShape
import com.vampirefamiliar.core.ui.ClanIcon
import com.vampirefamiliar.core.ui.GhostButton
import com.vampirefamiliar.core.ui.GothicButton
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.editor.CountStepper
import com.vampirefamiliar.core.ui.editor.Hint
import com.vampirefamiliar.core.ui.editor.SectionTitle
import com.vampirefamiliar.core.ui.editor.Segmented
import com.vampirefamiliar.core.ui.editor.StatLine
import com.vampirefamiliar.core.ui.items.fmtMeters
import kotlin.math.hypot

/*
 * Ataque encadenado con dados físicos: la app dice qué tirar (cuántos dados y a qué dificultad)
 * y cada uno carga cuántos éxitos sacó. Con eso calcula el resto según las fichas:
 *   1. ataque (cobertura, apuntar, quemarropa, heridas…);
 *   2. si pega, el objetivo esquiva o no;
 *   3. daño (arma + Fuerza + éxitos extra; Potencia suma éxitos automáticos);
 *   4. absorción del objetivo (Resistencia + Fortaleza + armadura, según el tipo de daño);
 *   5. resultado, que se aplica solo a la ficha del objetivo.
 */

private enum class Step { SETUP, ATTACKED, DODGED, DAMAGED, SOAKED }

@Composable
fun AttackFlow(vm: SessionViewModel, attacker: BoardToken, target: BoardToken, weapon: Weapon, onClose: () -> Unit) {
    val a = attacker.row.sheet
    val d = target.row.sheet
    val distance = hypot(attacker.token.xM - target.token.xM, attacker.token.yM - target.token.yM)
    val entry = a.inventory.firstOrNull { it.item.asWeapon()?.id == weapon.id && it.ammo != null }
        ?: a.inventory.firstOrNull { it.item.asWeapon()?.id == weapon.id }
    val ammo = entry?.ammo
    val shots = if (weapon.kind == WeaponKind.FIREARM && ammo != null) 1 else 0

    var step by remember { mutableStateOf(Step.SETUP) }
    var cover by remember { mutableIntStateOf(0) }
    var aim by remember { mutableIntStateOf(0) }
    var attackHits by remember { mutableIntStateOf(0) }
    var botch by remember { mutableStateOf(false) }
    var dodgeHits by remember { mutableIntStateOf(0) }
    var dodged by remember { mutableStateOf(false) }
    var damageHits by remember { mutableIntStateOf(0) }
    var soakHits by remember { mutableIntStateOf(0) }
    var done by remember { mutableStateOf(false) }

    val plan = CombatRules.attackPool(a, weapon, distance, cover, aim)
    val net = attackHits - (if (dodged) dodgeHits else 0)
    val dodgePool = CombatRules.dodgePool(d)
    val damagePool = CombatRules.damagePool(a, weapon, net)
    val potence = CombatRules.damageAutoSuccesses(a, weapon)
    val soakPool = CombatRules.soakPool(d, weapon.damageType)
    val who = "${a.name.ifBlank { "?" }} → ${d.name.ifBlank { "?" }}"
    val defender = d.name.ifBlank { "El objetivo" }

    fun finish(applied: Int, type: DamageType, text: String) {
        if (done) return
        done = true
        vm.finishAttack(attacker.id, target.id, weapon, shots, applied, type, text)
        onClose()
    }

    Dialog(onDismissRequest = { if (step == Step.SETUP) onClose() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GothicPanel(Modifier.padding(16.dp).widthIn(max = 560.dp)) {
            Column(Modifier.heightIn(max = 720.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClanIcon(a.clan, null, Modifier.size(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(who, style = MaterialTheme.typography.titleMedium)
                        Text("${weapon.name} · ${fmtMeters(distance)} m", style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
                    }
                    ClanIcon(d.clan, null, Modifier.size(32.dp), tint = Palette.BloodBright)
                }

                // 1. Ataque -------------------------------------------------------------
                SectionTitle("1 · Ataque")
                if (step == Step.SETUP) {
                    Segmented(listOf(0, 1, 2), cover, { when (it) { 0 -> "Sin cobertura"; 1 -> "Parcial +1"; else -> "Total +2" } }) { cover = it }
                    if (weapon.isRanged) CountStepper("Apuntar (dados extra)", aim, { aim = it }, 0..a.attrEffective(Attribute.PERCEPTION))
                    if (ammo != null) StatLine("Munición", "$ammo / ${weapon.clip}")
                }
                RollOrder(a.name.ifBlank { "Atacante" }, plan.pool, plan.difficulty, plan.label + plan.notes.joinToString("") { " · $it" })
                if (step == Step.SETUP) {
                    if (ammo == 0) Hint("Sin munición: recargá desde el Inventario.", Palette.BloodBright)
                    else {
                        CountStepper("Éxitos que sacó", attackHits, { attackHits = it }, 0..(plan.pool * 2).coerceAtLeast(10))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IronButton(onClick = { botch = true; attackHits = 0; step = Step.ATTACKED }, modifier = Modifier.weight(1f)) { Text("Fracaso total") }
                            GothicButton(onClick = { botch = false; step = Step.ATTACKED }, modifier = Modifier.weight(1f)) { Text("Confirmar") }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { GhostButton(onClick = onClose) { Text("Cancelar") } }
                } else Reported(if (botch) "Fracaso total" else "$attackHits éxito(s)", attackHits > 0)

                // 2. Esquiva ------------------------------------------------------------
                if (step == Step.ATTACKED && attackHits <= 0) {
                    Text(if (botch) "¡Fracaso total! El ataque sale muy mal." else "No pega.", color = Palette.Ash)
                    GothicButton(onClick = { finish(0, weapon.damageType, "$who: ${if (botch) "fracaso total" else "falla"} con ${weapon.name}") },
                        modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
                }
                if (step.ordinal >= Step.ATTACKED.ordinal && attackHits > 0) {
                    SectionTitle("2 · Esquiva")
                    if (step == Step.ATTACKED) {
                        Text("¿$defender esquiva?", style = MaterialTheme.typography.titleSmall)
                        if (!dodged) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            IronButton(onClick = { step = Step.DODGED }, modifier = Modifier.weight(1f)) { Text("No esquiva") }
                            GothicButton(onClick = { dodged = true }, modifier = Modifier.weight(1f)) { Text("Esquiva") }
                        } else {
                            RollOrder(defender, dodgePool, 6, "Destreza + Esquivar")
                            CountStepper("Éxitos que sacó", dodgeHits, { dodgeHits = it }, 0..(dodgePool * 2).coerceAtLeast(10))
                            GothicButton(onClick = { step = Step.DODGED }, modifier = Modifier.fillMaxWidth()) { Text("Confirmar") }
                        }
                    } else Reported(if (dodged) "$dodgeHits éxito(s) de esquiva" else "No esquiva", false)
                }
                if (step == Step.DODGED) {
                    if (net <= 0) {
                        Text("Lo esquiva.", color = Palette.Ash)
                        GothicButton(onClick = { finish(0, weapon.damageType, "$who: lo esquiva (${weapon.name})") }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar") }
                    } else Text("Pega con $net éxito(s): ${if (net > 1) "${net - 1} dado(s) más de daño." else "daño base."}",
                        style = MaterialTheme.typography.titleSmall, color = Palette.Gold)
                }

                // 3. Daño ---------------------------------------------------------------
                if (step.ordinal >= Step.DODGED.ordinal && net > 0) {
                    SectionTitle("3 · Daño ${weapon.damageType.label.lowercase()}")
                    RollOrder(a.name.ifBlank { "Atacante" }, damagePool, 6,
                        "Arma ${weapon.damage}" + (if (weapon.addsStrength) " + Fuerza" else "") + (if (net > 1) " + ${net - 1} por éxitos extra" else "") +
                            if (potence > 0) " · Potencia suma $potence éxito(s) solos" else "")
                    if (step == Step.DODGED) {
                        CountStepper("Éxitos que sacó", damageHits, { damageHits = it }, 0..(damagePool * 2).coerceAtLeast(10))
                        GothicButton(onClick = { step = Step.DAMAGED }, modifier = Modifier.fillMaxWidth()) { Text("Confirmar") }
                    } else Reported("$damageHits éxito(s)" + if (potence > 0) " + $potence de Potencia" else "", true)
                }

                // 4. Absorción ------------------------------------------------------------
                if (step.ordinal >= Step.DAMAGED.ordinal) {
                    SectionTitle("4 · Absorción")
                    if (soakPool == 0) {
                        Hint(if (weapon.damageType == DamageType.AGGRAVATED) "$defender no tiene Fortaleza: el daño agravado no se absorbe." else "$defender no tiene con qué absorber.")
                        if (step == Step.DAMAGED) GothicButton(onClick = { soakHits = 0; step = Step.SOAKED }, modifier = Modifier.fillMaxWidth()) { Text("Ver resultado") }
                    } else {
                        RollOrder(defender, soakPool, 6, soakLabel(d, weapon.damageType))
                        if (step == Step.DAMAGED) {
                            CountStepper("Éxitos que sacó", soakHits, { soakHits = it }, 0..(soakPool * 2).coerceAtLeast(10))
                            GothicButton(onClick = { step = Step.SOAKED }, modifier = Modifier.fillMaxWidth()) { Text("Confirmar") }
                        } else Reported("$soakHits éxito(s)", false)
                    }
                }

                // 5. Resultado ------------------------------------------------------------
                if (step == Step.SOAKED) {
                    val outcome = CombatRules.resolveDamage(damageHits + potence, soakHits, weapon.damageType, isVampire = true, HouseRules())
                    val after = Health.level(Health.applyDamage(d.damage, outcome.type, outcome.applied))
                    SectionTitle("Resultado")
                    Text(
                        if (outcome.applied > 0) "${outcome.applied} de daño ${outcome.type.label.lowercase()}" else "No le hace daño",
                        style = MaterialTheme.typography.headlineMedium, color = if (outcome.applied > 0) Palette.BloodBright else Palette.Ash,
                    )
                    Hint(outcome.note + if (outcome.applied > 0) " · $defender queda ${after?.label?.lowercase() ?: "ileso"}" else "")
                    GothicButton(onClick = {
                        finish(outcome.applied, outcome.type,
                            if (outcome.applied > 0) "$who: ${outcome.applied} de daño ${outcome.type.label.lowercase()} con ${weapon.name}"
                            else "$who: pega con ${weapon.name} pero no hace daño")
                    }, modifier = Modifier.fillMaxWidth()) { Text(if (outcome.applied > 0) "Aplicar daño" else "Cerrar") }
                }
            }
        }
    }
}

/** Qué hay que tirar, bien grande: quién, cuántos dados y a qué dificultad. */
@Composable
private fun RollOrder(who: String, pool: Int, difficulty: Int, detail: String) {
    Column(
        Modifier.fillMaxWidth().background(Color(0x664A070D), ChamferShape(8.dp)).border(1.dp, Palette.Crimson, ChamferShape(8.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(who, style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$pool dados", style = MaterialTheme.typography.headlineMedium, color = Palette.Bone)
            Text("dificultad $difficulty", style = MaterialTheme.typography.titleMedium, color = Palette.Gold, modifier = Modifier.padding(bottom = 3.dp))
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = Palette.Ash)
    }
}

/** Lo que ya se cargó en un paso anterior. */
@Composable
private fun Reported(text: String, good: Boolean) =
    Text("✓ $text", style = MaterialTheme.typography.titleSmall, color = if (good) Palette.Gold else Palette.Ash)

private fun soakLabel(d: com.vampirefamiliar.core.model.Character, type: DamageType): String {
    val fort = d.disc(com.vampirefamiliar.core.model.Discipline.FORTITUDE)
    val armor = d.equippedArmor?.rating ?: 0
    return when (type) {
        DamageType.AGGRAVATED -> "Fortaleza $fort (el agravado solo se absorbe con Fortaleza)"
        else -> "Resistencia ${d.attrEffective(Attribute.STAMINA)}" + (if (fort > 0) " + Fortaleza $fort" else "") + (if (armor > 0) " + armadura $armor" else "") +
            if (type == DamageType.BASHING) " · el contundente se reduce a la mitad" else ""
    }
}
