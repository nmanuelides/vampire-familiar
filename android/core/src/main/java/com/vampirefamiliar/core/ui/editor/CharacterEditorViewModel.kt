package com.vampirefamiliar.core.ui.editor

import com.vampirefamiliar.core.data.friendly
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.StorageRepository
import com.vampirefamiliar.core.data.Arsenal
import com.vampirefamiliar.core.data.ItemRepository
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.rules.InventoryRules
import com.vampirefamiliar.core.model.AbilityGroup
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.MeritFlaw
import com.vampirefamiliar.core.model.Priority
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.rules.Change
import com.vampirefamiliar.core.rules.CreationRules
import com.vampirefamiliar.core.rules.CreationSummary
import com.vampirefamiliar.core.rules.Trait
import com.vampirefamiliar.core.rules.XpRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EditorStep(val label: String) {
    CONCEPT("Concepto"), ATTRIBUTES("Atributos"), ABILITIES("Habilidades"),
    ADVANTAGES("Ventajas"), FREEBIES("Gratuitos"), SUMMARY("Resumen"), INVENTORY("Inventario"),
}

/** How a +/- on the sheet is paid for. */
enum class EditMode { CREATION, EXPERIENCE, MASTER_FREE }

data class EditorState(
    val row: CharacterRow,
    val step: EditorStep = EditorStep.CONCEPT,
    val masterFree: Boolean = false,
    val message: String? = null,
    val saving: Boolean = false,
    val dirty: Boolean = false,
    val saved: Boolean = false,
) {
    val character: Character get() = row.sheet
    val summary: CreationSummary get() = CreationRules.summarize(character)
    val mode: EditMode
        get() = when {
            masterFree -> EditMode.MASTER_FREE
            character.creation.finalized -> EditMode.EXPERIENCE
            else -> EditMode.CREATION
        }
}

class CharacterEditorViewModel(
    initial: CharacterRow?,
    val isMaster: Boolean,
    private val repo: CharacterRepository = CharacterRepository(),
    private val storage: StorageRepository = StorageRepository(),
) : ViewModel() {

    private val _state = MutableStateFlow(
        EditorState(
            row = initial ?: CharacterRow(name = "", clan = Clan.BRUJAH.name, kind = "PLAYER", sheet = Character()),
            step = if (initial?.sheet?.creation?.finalized == true) EditorStep.SUMMARY else EditorStep.CONCEPT,
        ),
    )
    val state: StateFlow<EditorState> = _state

    private fun edit(block: (Character) -> Character) =
        _state.update { it.copy(row = it.row.copy(sheet = block(it.character)), dirty = true, message = null) }

    fun consumeMessage() = _state.update { it.copy(message = null) }
    fun goTo(step: EditorStep) = _state.update { it.copy(step = step) }
    fun setMasterFree(on: Boolean) { if (isMaster) _state.update { it.copy(masterFree = on) } }

    // Identity -------------------------------------------------------------
    fun setName(v: String) = edit { it.copy(name = v) }
    fun setPlayer(v: String) = edit { it.copy(player = v) }
    fun setConcept(v: String) = edit { it.copy(concept = v) }
    fun setNature(v: String) = edit { it.copy(nature = v) }
    fun setDemeanor(v: String) = edit { it.copy(demeanor = v) }
    fun setSire(v: String) = edit { it.copy(sire = v) }
    fun setNotes(v: String) = edit { it.copy(notes = v) }
    fun setClan(clan: Clan) = edit { CreationRules.withClan(it, clan) }

    fun uploadAvatar(bytes: ByteArray) = viewModelScope.launch {
        _state.update { it.copy(saving = true) }
        runCatching { storage.uploadAvatar(bytes) }
            .onSuccess { url -> edit { c -> c.copy(avatarUrl = url) } }
            .onFailure { e -> _state.update { it.copy(message = "No se pudo subir la imagen: ${e.friendly()}") } }
        _state.update { it.copy(saving = false) }
    }

    // Dots ---------------------------------------------------------------
    fun value(t: Trait) = CreationRules.value(state.value.character, t)

    /** Tap on a dot: walk one step at a time so every step is validated by the rules engine. */
    fun request(t: Trait, target: Int) {
        val s = state.value
        var c = s.character
        val dir = if (target > CreationRules.value(c, t)) 1 else -1
        while (CreationRules.value(c, t) != target) {
            val result = when (s.mode) {
                EditMode.MASTER_FREE -> if (target in 0..10) Change.Ok else Change.Blocked("Fuera de rango")
                EditMode.CREATION -> CreationRules.canChange(c, t, dir)
                EditMode.EXPERIENCE -> if (dir > 0) XpRules.canBuy(c, t) else Change.Blocked("Con experiencia no se pueden bajar puntos")
            }
            if (result is Change.Blocked) {
                _state.update { it.copy(message = result.reason) }
                break
            }
            c = when (s.mode) {
                EditMode.EXPERIENCE -> XpRules.buy(c, t)
                else -> CreationRules.set(c, t, CreationRules.value(c, t) + dir)
            }
        }
        if (c != s.character) edit { c }
    }

    fun xpCost(t: Trait): Int? = XpRules.cost(state.value.character, t)

    fun setAttributePriority(g: TraitGroup, p: Priority) = edit { CreationRules.setAttributePriority(it, g, p) }
    fun setAbilityPriority(g: AbilityGroup, p: Priority) = edit { CreationRules.setAbilityPriority(it, g, p) }

    fun addMeritFlaw(m: MeritFlaw) {
        val c = state.value.character
        if (!m.isFlaw && state.value.mode == EditMode.CREATION &&
            CreationRules.summarize(c.copy(meritsFlaws = c.meritsFlaws + m)).freebiesRemaining < 0
        ) {
            _state.update { it.copy(message = "No te alcanzan los gratuitos para ese Mérito") }
            return
        }
        edit { it.copy(meritsFlaws = it.meritsFlaws + m) }
    }

    fun removeMeritFlaw(m: MeritFlaw) = edit { it.copy(meritsFlaws = it.meritsFlaws - m) }

    fun setBonusFreebies(n: Int) { if (isMaster) edit { it.copy(creation = it.creation.copy(bonusFreebies = n.coerceAtLeast(0))) } }
    fun grantXp(n: Int) { if (isMaster) edit { it.copy(experienceTotal = (it.experienceTotal + n).coerceAtLeast(it.experienceSpent)) } }

    fun reset() = edit { CreationRules.reset(it) }

    // Inventory: changes on an existing sheet save right away (players won't remember to press Save).
    private fun editInventory(block: (Character) -> Character) {
        edit(block)
        if (state.value.row.id != null) save()
    }

    fun toggleEquip(index: Int) {
        val (next, error) = InventoryRules.toggleEquip(state.value.character, index)
        if (error != null) _state.update { it.copy(message = error) } else editInventory { next }
    }

    fun reload(index: Int) = editInventory { InventoryRules.reload(it, index) }
    fun dropItem(index: Int) = editInventory { InventoryRules.remove(it, index) }
    fun addItem(item: Item, quantity: Int) { if (isMaster) editInventory { InventoryRules.add(it, item, quantity) } }

    private val _catalog = MutableStateFlow<List<Item>>(emptyList())
    val catalog: StateFlow<List<Item>> = _catalog

    fun loadCatalog() = viewModelScope.launch {
        val own = runCatching { ItemRepository().list() }.getOrDefault(emptyList())
        _catalog.value = own + Arsenal.items
    }

    fun finalize() {
        val s = state.value.summary
        if (s.blockers.isNotEmpty()) {
            _state.update { it.copy(message = s.blockers.first()) }
            return
        }
        edit { CreationRules.finalize(it) }
        save()
    }

    /** Master can reopen a finalized sheet (e.g. to fix a mistake). */
    fun reopen() { if (isMaster) edit { it.copy(creation = it.creation.copy(finalized = false)) } }

    fun save() = viewModelScope.launch {
        _state.update { it.copy(saving = true) }
        runCatching { repo.save(state.value.row) }
            .onSuccess { saved -> _state.update { it.copy(row = saved, dirty = false, saved = true, message = "Guardado") } }
            .onFailure { e -> _state.update { it.copy(message = "No se pudo guardar: ${e.friendly()}") } }
        _state.update { it.copy(saving = false) }
    }
}
