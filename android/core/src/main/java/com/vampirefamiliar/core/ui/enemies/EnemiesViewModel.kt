package com.vampirefamiliar.core.ui.enemies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.ChronicleRepository
import com.vampirefamiliar.core.data.EnemyTemplate
import com.vampirefamiliar.core.data.MapRepository
import com.vampirefamiliar.core.data.SessionRepository
import com.vampirefamiliar.core.data.friendly
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.model.TokenSide
import com.vampirefamiliar.core.rules.EnemyGenerator
import com.vampirefamiliar.core.rules.EnemySpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

data class EnemiesState(
    val spec: EnemySpec = EnemySpec(),
    val count: Int = 1,
    /** Generados y todavía sin guardar. */
    val drafts: List<Character> = emptyList(),
    val saved: List<CharacterRow> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
)

class EnemiesViewModel(
    private val characters: CharacterRepository = CharacterRepository(),
    private val chronicles: ChronicleRepository = ChronicleRepository(),
    private val sessions: SessionRepository = SessionRepository(),
    private val maps: MapRepository = MapRepository(),
) : ViewModel() {
    private val _state = MutableStateFlow(EnemiesState())
    val state: StateFlow<EnemiesState> = _state

    init { reload() }

    fun reload() = viewModelScope.launch {
        runCatching { characters.list().filter { it.sheet.kind == CharacterKind.ENEMY } }
            .onSuccess { list -> _state.update { it.copy(saved = list) } }
            .onFailure { e -> say(e.friendly()) }
    }

    fun setSpec(spec: EnemySpec) = _state.update { it.copy(spec = spec) }
    fun setCount(n: Int) = _state.update { it.copy(count = n.coerceIn(1, 8)) }

    fun generate() = _state.update { s -> s.copy(drafts = batch(s, s.spec) + s.drafts) }

    fun fromTemplate(t: EnemyTemplate) = _state.update { s -> s.copy(spec = t.spec, drafts = batch(s, t.spec) + s.drafts) }

    /** Nombres ya usados: los generados sin guardar y los guardados. */
    private fun usedNames(s: EnemiesState) = (s.drafts.map { it.name } + s.saved.map { it.sheet.name }).toMutableSet()

    private fun batch(s: EnemiesState, spec: EnemySpec): List<Character> {
        val used = usedNames(s)
        return List(s.count) { unique(spec, used) }
    }

    /** Genera hasta que el nombre no se repita (y lo reserva en [used]). */
    private fun unique(spec: EnemySpec, used: MutableSet<String>): Character {
        var c = EnemyGenerator.generate(spec)
        repeat(30) { if (c.name !in used) return c.also { used += it.name }; c = EnemyGenerator.generate(spec) }
        // Muy improbable: se numera para que igual se distinga.
        val base = c.name
        val name = generateSequence(2) { it + 1 }.map { "$base $it" }.first { it !in used }
        return c.copy(name = name).also { used += name }
    }

    /** Vuelve a tirar uno conservando clan, rol y poder elegidos (o los de su plantilla). */
    fun reroll(index: Int) = _state.update { s ->
        val old = s.drafts.getOrNull(index) ?: return@update s
        val spec = s.spec.copy(clan = s.spec.clan ?: old.clan, concept = old.concept)
        val used = usedNames(s).apply { remove(old.name) }
        s.copy(drafts = s.drafts.toMutableList().also { it[index] = unique(spec, used) })
    }

    fun discard(index: Int) = _state.update { s -> s.copy(drafts = s.drafts.filterIndexed { i, _ -> i != index }) }

    /** Guarda los generados en la crónica; con [toMap] los pone además en el mapa de la sesión actual. */
    fun saveDrafts(toMap: Boolean) = work {
        val chronicle = chronicles.ensureMine()
        val rows = _state.value.drafts.map { c ->
            characters.save(CharacterRow(chronicleId = chronicle.id, name = c.name, clan = c.clan.name, kind = CharacterKind.ENEMY.name, sheet = c))
        }
        _state.update { it.copy(drafts = emptyList()) }
        if (toMap) placeOnMap(chronicle.id!!, rows)
        else say(if (rows.size == 1) "Enemigo guardado" else "${rows.size} enemigos guardados")
        reload()
    }

    fun addToMap(row: CharacterRow) = work { placeOnMap(chronicles.ensureMine().id!!, listOf(row)) }

    fun delete(row: CharacterRow) = work {
        characters.delete(row.id!!)
        say("${row.sheet.name} eliminado")
        reload()
    }

    /** En semicírculo cerca del centro del mapa de la última sesión, del lado enemigo. */
    private suspend fun placeOnMap(chronicleId: String, rows: List<CharacterRow>) {
        val session = sessions.latestFor(chronicleId) ?: error("Todavía no hay sesión: abrí la sección Sesión primero")
        val map = session.mapId?.let { maps.get(it) } ?: error("La sesión no tiene mapa: elegí uno en Sesión")
        rows.forEachIndexed { i, r ->
            val angle = Math.PI * (i + 1) / (rows.size + 1)
            val x = map.widthM / 2 + cos(angle) * 6.0
            val y = map.heightM / 2 - 8.0 - sin(angle) * 4.0
            sessions.addToken(session, r, TokenSide.ENEMY, x.coerceIn(0.0, map.widthM), y.coerceIn(0.0, map.heightM))
        }
        say(if (rows.size == 1) "${rows[0].sheet.name} está en el mapa" else "${rows.size} enemigos en el mapa")
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
    private fun say(m: String) = _state.update { it.copy(message = m) }

    private fun work(block: suspend () -> Unit) = viewModelScope.launch {
        _state.update { it.copy(busy = true) }
        runCatching { block() }.onFailure { say(it.message?.takeIf { m -> m.startsWith("Todavía") || m.startsWith("La sesión") } ?: it.friendly()) }
        _state.update { it.copy(busy = false) }
    }
}
