package com.vampirefamiliar.core.ui.items

import com.vampirefamiliar.core.data.friendly
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.vampirefamiliar.core.ui.GothicButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.IronButton
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.vampirefamiliar.core.ui.GhostButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vampirefamiliar.core.model.Armor
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.rules.WeaponKind
import com.vampirefamiliar.core.ui.GothicPanel
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.readScaledJpeg
import java.util.UUID
import kotlinx.coroutines.launch

private val defaultWeapon = Weapon("", "", WeaponKind.MELEE, 1, DamageType.LETHAL, 6)

/** Create/edit an item. [uploadImage] returns a public URL. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemEditorDialog(
    initial: Item?,
    uploadImage: suspend (ByteArray) -> String,
    onDismiss: () -> Unit,
    onSave: (Item) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: ItemCategory.WEAPON) }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl) }
    var weapon by remember { mutableStateOf(initial?.weapon ?: defaultWeapon) }
    var armor by remember { mutableStateOf(initial?.armor ?: Armor(1, 0)) }
    var rangeText by remember { mutableStateOf(fmtMeters(weapon.rangeMeters)) }
    var uploading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val bytes = uri?.let { readScaledJpeg(context, it) } ?: return@rememberLauncherForActivityResult
        uploading = true
        scope.launch {
            runCatching { uploadImage(bytes) }.onSuccess { imageUrl = it }.onFailure { error = it.friendly() }
            uploading = false
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GothicPanel(Modifier.widthIn(max = 640.dp).padding(16.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (initial == null) "Nuevo ítem" else "Editar ítem", style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ItemThumb(Item("preview", name, category, imageUrl = imageUrl, weapon = weapon.takeIf { category == ItemCategory.WEAPON }), 72.dp)
                    IronButton(enabled = !uploading, onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text(if (uploading) "Subiendo…" else "Imagen") }
                    if (imageUrl != null) GhostButton(onClick = { imageUrl = null }) { Text("Quitar", color = Palette.Ash) }
                }
                GothicField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Nombre") }, singleLine = true)
                ChipRow("Categoría", ItemCategory.entries, category, { it.label }) { category = it }
                GothicField(description, { description = it }, Modifier.fillMaxWidth().height(96.dp), label = { Text("Descripción") })

                when (category) {
                    ItemCategory.WEAPON -> {
                        ChipRow("Tipo", WeaponKind.entries, weapon.kind, { it.label }) { weapon = weapon.copy(kind = it) }
                        Stepper(if (weapon.addsStrength) "Daño: Fuerza +" else "Dados de daño", weapon.damage, 0..15) { weapon = weapon.copy(damage = it) }
                        ChipRow("Tipo de daño", DamageType.entries, weapon.damageType, { "${it.symbol} ${it.label}" }) { weapon = weapon.copy(damageType = it) }
                        Stepper("Dificultad", weapon.difficulty, 2..10) { weapon = weapon.copy(difficulty = it) }
                        if (weapon.isRanged) {
                            GothicField(
                                rangeText, { rangeText = it; it.replace(',', '.').toDoubleOrNull()?.let { m -> weapon = weapon.copy(rangeMeters = m) } },
                                Modifier.fillMaxWidth(), label = { Text("Alcance efectivo (metros)") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                supportingText = { Text("Hasta el doble con +2 de dificultad") },
                            )
                        }
                        if (weapon.kind == WeaponKind.FIREARM) {
                            Stepper("Cadencia", weapon.rate, 1..10) { weapon = weapon.copy(rate = it) }
                            Stepper("Cargador", weapon.clip, 0..100) { weapon = weapon.copy(clip = it) }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Fuego automático / ráfagas", Modifier.weight(1f))
                                Switch(weapon.canAutofire, { weapon = weapon.copy(canAutofire = it) })
                            }
                        }
                    }
                    ItemCategory.ARMOR -> {
                        Stepper("Absorción extra", armor.rating, 1..5) { armor = armor.copy(rating = it) }
                        Stepper("Penalización a Destreza", armor.penalty, 0..4) { armor = armor.copy(penalty = it) }
                    }
                    else -> Text("Se apila en el inventario (cantidad).", style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GhostButton(onClick = onDismiss) { Text("Cancelar") }
                    GothicButton(enabled = name.isNotBlank() && !uploading, onClick = {
                        onSave(
                            Item(
                                id = initial?.id?.takeUnless { it.startsWith("arsenal-") } ?: UUID.randomUUID().toString(),
                                name = name.trim(), category = category, description = description.trim(), imageUrl = imageUrl,
                                weapon = weapon.takeIf { category == ItemCategory.WEAPON },
                                armor = armor.takeIf { category == ItemCategory.ARMOR },
                            ),
                        )
                    }) { Text("Guardar") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(label: String, options: List<T>, selected: T, text: (T) -> String, onPick: (T) -> Unit) {
    Column {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Palette.Ash)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o -> FilterChip(o == selected, { onPick(o) }, label = { Text(text(o)) }) }
        }
    }
}

@Composable
fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        GhostButton(onClick = { onChange((value - 1).coerceIn(range)) }) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text("$value", style = MaterialTheme.typography.titleMedium)
        GhostButton(onClick = { onChange((value + 1).coerceIn(range)) }) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}
