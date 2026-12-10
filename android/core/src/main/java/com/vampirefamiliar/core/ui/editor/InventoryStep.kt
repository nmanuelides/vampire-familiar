package com.vampirefamiliar.core.ui.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.vampirefamiliar.core.ui.GothicAlertDialog
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.GothicField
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
import androidx.compose.ui.unit.dp
import com.vampirefamiliar.core.ui.ChamferShape
import androidx.compose.ui.graphics.Color
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.InventoryEntry
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.rules.CombatRules
import com.vampirefamiliar.core.rules.Movement
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.items.ItemThumb
import com.vampirefamiliar.core.ui.items.Stepper
import com.vampirefamiliar.core.ui.items.fmtMeters
import com.vampirefamiliar.core.ui.items.statLine

@Composable
fun InventoryStep(state: EditorState, vm: CharacterEditorViewModel, wide: Boolean) {
    val c = state.character
    var dropping by remember { mutableStateOf<Int?>(null) }
    var adding by remember { mutableStateOf(false) }

    AdaptiveColumns(
        wide,
        {
            SectionTitle("Inventario", "${c.inventory.sumOf { it.quantity }} objetos")
            if (c.inventory.isEmpty()) Hint("Sin objetos. El Narrador te los asigna.")
            c.inventory.forEachIndexed { i, e -> EntryRow(e, onEquip = { vm.toggleEquip(i) }, onReload = { vm.reload(i) }, onDrop = { dropping = i }) }
            if (vm.isMaster) GothicButton(onClick = { adding = true; vm.loadCatalog() }, modifier = Modifier.fillMaxWidth()) {
                Text("Agregar ítem")
            }
        },
        { CombatPanel(c) },
    )

    dropping?.let { i ->
        val e = c.inventory.getOrNull(i)
        GothicAlertDialog(
            onDismissRequest = { dropping = null },
            title = { Text("¿Soltar ${e?.item?.name}?") },
            text = { Text("Se quita del inventario de ${c.name.ifBlank { "este vampiro" }}.") },
            confirmButton = { GhostButton(onClick = { vm.dropItem(i); dropping = null }) { Text("Soltar") } },
            dismissButton = { GhostButton(onClick = { dropping = null }) { Text("Cancelar") } },
        )
    }
    if (adding) AddItemDialog(vm, onDismiss = { adding = false })
}

@Composable
private fun EntryRow(e: InventoryEntry, onEquip: () -> Unit, onReload: () -> Unit, onDrop: () -> Unit) {
    val equippable = e.item.weapon != null || e.item.armor != null
    Column(
        Modifier.fillMaxWidth()
            .border(1.dp, if (e.equipped) Palette.BloodBright else Color(0xFF3A2224), ChamferShape(6.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemThumb(e.item, 44.dp)
            Column(Modifier.weight(1f)) {
                Text(e.item.name + if (e.quantity > 1) " ×${e.quantity}" else "", style = MaterialTheme.typography.titleMedium)
                Text(e.item.statLine(), style = MaterialTheme.typography.bodySmall, color = Palette.Gold)
                e.ammo?.let { Text("Munición $it / ${e.item.weapon?.clip}", style = MaterialTheme.typography.labelSmall, color = if (it == 0) Palette.BloodBright else Palette.Ash) }
            }
            if (e.equipped) Text("EN USO", style = MaterialTheme.typography.labelSmall, color = Palette.BloodBright)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(onClick = onDrop) { Text("Soltar", color = Palette.Ash) }
            if (e.ammo != null && e.ammo < (e.item.weapon?.clip ?: 0)) GhostButton(onClick = onReload) { Text("Recargar") }
            if (equippable) GhostButton(onClick = onEquip) { Text(if (e.equipped) "Guardar" else "Equipar") }
        }
    }
}

/** What the sheet means in a fight right now: attack pools, soak, movement. */
@Composable
private fun CombatPanel(c: Character) {
    SectionTitle("En combate")
    val inHand = c.inventory.filter { it.equipped }.mapNotNull { it.item.asWeapon() }.ifEmpty { listOf(Weapon.FISTS) }
    inHand.forEach { w ->
        val plan = CombatRules.attackPool(c, w, distanceMeters = if (w.isRanged) w.rangeMeters / 2 else 1.0)
        val dmg = CombatRules.damagePool(c, w, 1)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(w.name, style = MaterialTheme.typography.titleMedium)
            StatLine("Ataque (${plan.label})", "${plan.pool} dados · dif ${plan.difficulty}")
            StatLine("Daño", "$dmg dados ${w.damageType.symbol} + 1 por éxito extra")
            if (w.isRanged) StatLine("Alcance", "${fmtMeters(w.rangeMeters)} m (máx ${fmtMeters(w.maxRangeMeters)} m)")
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StatLine("Esquivar", "${CombatRules.dodgePool(c)} dados")
        StatLine("Absorber contundente/letal", "${CombatRules.soakPool(c, DamageType.LETHAL)} dados")
        StatLine("Absorber agravado", "${CombatRules.soakPool(c, DamageType.AGGRAVATED)} dados")
        c.equippedArmor?.let { StatLine("Armadura", "+${it.rating} absorción, −${it.penalty} Destreza") }
        val m = Movement.ranges(c)
        StatLine("Mover (caminar/trotar/correr)", "${fmtMeters(m.walk)} / ${fmtMeters(m.jog)} / ${fmtMeters(m.run)} m")
    }
}

@Composable
private fun AddItemDialog(vm: CharacterEditorViewModel, onDismiss: () -> Unit) {
    val catalog by vm.catalog.collectAsState()
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Item?>(null) }
    var quantity by remember { mutableIntStateOf(1) }
    LaunchedEffect(Unit) { vm.loadCatalog() }
    GothicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar ítem") },
        text = {
            Column {
                GothicField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Buscar") }, singleLine = true)
                LazyColumn(Modifier.heightIn(max = 320.dp).padding(top = 8.dp)) {
                    items(catalog.filter { it.name.contains(query, ignoreCase = true) }, key = { it.id }) { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { picked = item }
                                .border(1.dp, if (picked == item) Palette.BloodBright else androidx.compose.ui.graphics.Color.Transparent)
                                .padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemThumb(item, 36.dp)
                            Column {
                                Text(item.name)
                                Text(item.statLine(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                            }
                        }
                    }
                }
                Stepper("Cantidad", quantity, 1..99) { quantity = it }
            }
        },
        confirmButton = { GhostButton(enabled = picked != null, onClick = { picked?.let { vm.addItem(it, quantity) }; onDismiss() }) { Text("Agregar") } },
        dismissButton = { GhostButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
