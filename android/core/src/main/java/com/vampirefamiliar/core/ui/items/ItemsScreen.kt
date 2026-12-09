package com.vampirefamiliar.core.ui.items

import com.vampirefamiliar.core.ui.ClanIcon
import com.vampirefamiliar.core.data.friendly
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.vampirefamiliar.core.ui.GothicAlertDialog
import androidx.compose.material3.Checkbox
import com.vampirefamiliar.core.ui.GothicFab
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.vampirefamiliar.core.ui.GothicField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vampirefamiliar.core.data.Arsenal
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.ItemRepository
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.rules.InventoryRules
import com.vampirefamiliar.core.ui.Palette
import com.vampirefamiliar.core.ui.clanIcon
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ItemsState(
    val custom: List<Item> = emptyList(),
    val characters: List<CharacterRow> = emptyList(),
    val loading: Boolean = true,
    val message: String? = null,
)

class ItemsViewModel(
    private val items: ItemRepository = ItemRepository(),
    private val characters: CharacterRepository = CharacterRepository(),
) : ViewModel() {
    val state = MutableStateFlow(ItemsState())

    init { refresh() }

    fun refresh() = viewModelScope.launch {
        runCatching { items.list() to characters.list() }
            .onSuccess { (i, c) -> state.update { it.copy(custom = i, characters = c, loading = false) } }
            .onFailure { e -> state.update { it.copy(loading = false, message = "Error al cargar: ${e.friendly()}") } }
    }

    fun save(item: Item) = viewModelScope.launch {
        runCatching { items.save(item) }
            .onSuccess { n -> state.update { it.copy(message = if (n > 0) "Guardado y actualizado en $n ficha(s)" else "Guardado") }; refresh() }
            .onFailure { e -> state.update { it.copy(message = "No se pudo guardar: ${e.friendly()}") } }
    }

    fun delete(item: Item) = viewModelScope.launch {
        runCatching { items.delete(item.id) }.onSuccess { refresh() }
            .onFailure { e -> state.update { it.copy(message = "No se pudo borrar: ${e.friendly()}") } }
    }

    fun assign(item: Item, ids: Set<String>, quantity: Int) = viewModelScope.launch {
        val targets = state.value.characters.filter { it.id in ids }
        runCatching { targets.forEach { r -> characters.save(r.copy(sheet = InventoryRules.add(r.sheet, item, quantity))) } }
            .onSuccess { state.update { it.copy(message = "${item.name} asignado a ${targets.size} vampiro(s)") }; refresh() }
            .onFailure { e -> state.update { it.copy(message = "No se pudo asignar: ${e.friendly()}") } }
    }

    suspend fun upload(bytes: ByteArray) = items.uploadImage(bytes)
    fun consumeMessage() = state.update { it.copy(message = null) }
}

private enum class Filter(val label: String, val category: ItemCategory?) {
    ALL("Todos", null), WEAPONS("Armas", ItemCategory.WEAPON), ARMOR("Armaduras", ItemCategory.ARMOR),
    GEAR("Equipo", ItemCategory.GEAR), CONSUMABLES("Consumibles", ItemCategory.CONSUMABLE),
}

/** Master's item catalog: classic arsenal + own items; create, edit, duplicate, assign. */
@Composable
fun ItemsScreen(columns: Int) {
    val vm: ItemsViewModel = viewModel()
    val state by vm.state.collectAsState()
    var filter by remember { mutableStateOf(Filter.ALL) }
    var query by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Item?>(null) }
    var creating by remember { mutableStateOf(false) }
    var assigning by remember { mutableStateOf<Item?>(null) }
    var deleting by remember { mutableStateOf<Item?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    fun List<Item>.visible() = filter { (filter.category == null || it.category == filter.category) && it.name.contains(query, ignoreCase = true) }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            GridCells.Fixed(columns), Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 8.dp)) {
                    GothicField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("Buscar") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                        Filter.entries.forEach { f -> FilterChip(f == filter, { filter = f }, label = { Text(f.label) }) }
                    }
                }
            }
            val custom = state.custom.visible()
            item(span = { GridItemSpan(maxLineSpan) }) { Header("Tus ítems") }
            if (custom.isEmpty() && !state.loading) item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Todavía no creaste ítems. Podés duplicar uno del arsenal clásico.", color = Palette.Ash)
            }
            items(custom, key = { it.id }) { item ->
                ItemCard(item) {
                    GhostButton(onClick = { deleting = item }) { Text("Borrar", color = Palette.Ash) }
                    GhostButton(onClick = { editing = item }) { Text("Editar") }
                    GhostButton(onClick = { assigning = item }) { Text("Asignar") }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Header("Arsenal clásico") }
            items(Arsenal.items.visible(), key = { it.id }) { item ->
                ItemCard(item) {
                    GhostButton(onClick = { editing = item }) { Text("Duplicar y editar") }
                    GhostButton(onClick = { assigning = item }) { Text("Asignar") }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.size(96.dp)) }
        }
        GothicFab(
            onClick = { creating = true }, icon = { Icon(Icons.Filled.Add, null) }, text = { Text("Nuevo ítem") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp), containerColor = Palette.Crimson,
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }

    if (creating || editing != null) {
        ItemEditorDialog(editing, vm::upload, onDismiss = { creating = false; editing = null }) {
            vm.save(it); creating = false; editing = null
        }
    }
    assigning?.let { item ->
        AssignDialog(item, state.characters, onDismiss = { assigning = null }) { ids, qty ->
            vm.assign(item, ids, qty); assigning = null
        }
    }
    deleting?.let { item ->
        GothicAlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("¿Borrar ${item.name}?") },
            text = { Text("Se borra del catálogo. Las copias que ya están en fichas se conservan.") },
            confirmButton = { GhostButton(onClick = { vm.delete(item); deleting = null }) { Text("Borrar") } },
            dismissButton = { GhostButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Header(text: String) =
    Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = Palette.BloodBright, modifier = Modifier.padding(top = 12.dp))

@Composable
private fun AssignDialog(item: Item, characters: List<CharacterRow>, onDismiss: () -> Unit, onAssign: (Set<String>, Int) -> Unit) {
    var selected by remember { mutableStateOf(emptySet<String>()) }
    var quantity by remember { mutableIntStateOf(1) }
    GothicAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Asignar ${item.name}") },
        text = {
            Column {
                if (characters.isEmpty()) Text("No hay vampiros todavía.", color = Palette.Ash)
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(characters, key = { it.id ?: it.name }) { r ->
                        val id = r.id ?: return@items
                        Row(
                            Modifier.fillMaxWidth().clickable { selected = if (id in selected) selected - id else selected + id }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(id in selected, { selected = if (it) selected + id else selected - id })
                            ClanIcon(r.sheet.clan, null, Modifier.size(28.dp))
                            Text(r.sheet.name.ifBlank { "Sin nombre" }, Modifier.padding(start = 8.dp))
                        }
                    }
                }
                Stepper("Cantidad", quantity, 1..99) { quantity = it }
            }
        },
        confirmButton = { GhostButton(enabled = selected.isNotEmpty(), onClick = { onAssign(selected, quantity) }) { Text("Asignar") } },
        dismissButton = { GhostButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
