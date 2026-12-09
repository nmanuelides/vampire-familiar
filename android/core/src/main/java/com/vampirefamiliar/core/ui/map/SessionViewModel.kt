package com.vampirefamiliar.core.ui.map

import com.vampirefamiliar.core.data.friendly
import android.graphics.BitmapFactory
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.vampirefamiliar.core.data.tilePath
import com.vampirefamiliar.core.data.MapTile
import android.util.Log
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vampirefamiliar.core.data.AuthRepository
import com.vampirefamiliar.core.data.CharacterRepository
import com.vampirefamiliar.core.data.CharacterRow
import com.vampirefamiliar.core.data.CombatInfo
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.TurnState
import com.vampirefamiliar.core.rules.BloodResult
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.data.MapRepository
import com.vampirefamiliar.core.data.MapRow
import com.vampirefamiliar.core.data.SessionRepository
import com.vampirefamiliar.core.data.SessionRow
import com.vampirefamiliar.core.data.TokenRow
import com.vampirefamiliar.core.model.MapLocation
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.model.TokenSide
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BoardToken(val token: TokenRow, val row: CharacterRow) {
    val id get() = token.id!!
}

data class SessionState(
    val session: SessionRow? = null,
    val map: MapRow? = null,
    val image: ImageBitmap? = null,
    val tokens: List<BoardToken> = emptyList(),
    val maps: List<MapRow> = emptyList(),
    val selectedId: String? = null,
    val loading: Boolean = true,
    val message: String? = null,
) {
    val selected get() = tokens.firstOrNull { it.id == selectedId }
    val inCombat get() = session?.combat?.active == true
    val mapVisible get() = map != null && image != null
}

@OptIn(FlowPreview::class)
class SessionViewModel(
    private val sessionId: String,
    val isMaster: Boolean,
    private val sessions: SessionRepository = SessionRepository(),
    private val maps: MapRepository = MapRepository(),
    private val characters: CharacterRepository = CharacterRepository(),
) : ViewModel() {
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state
    val myUserId: String? = AuthRepository().currentUserId

    init {
        reload()
        sessions.changes(sessionId).debounce(250).onEach { reload() }.launchIn(viewModelScope)
    }

    fun reload() = viewModelScope.launch {
        runCatching {
            val session = sessions.get(sessionId) ?: error("La sesión ya no existe")
            val tokens = sessions.tokens(sessionId)
            val rows = sessions.charactersFor(tokens.map { it.characterId }).associateBy { it.id }
            val board = tokens.mapNotNull { t -> rows[t.characterId]?.let { BoardToken(t, it) } }
            val showMap = session.mapId != null && (isMaster || session.mapPublished)
            val map = if (showMap) maps.get(session.mapId!!) else null
            val current = _state.value
            val image = when {
                map == null -> null
                current.map?.imagePath == map.imagePath && current.image != null -> current.image
                else -> maps.image(map.imagePath).let { BitmapFactory.decodeByteArray(it, 0, it.size).asImageBitmap() }
            }
            val mapList = if (isMaster) maps.list(session.chronicleId) else emptyList()
            SessionState(session, map, image, board, mapList, current.selectedId, loading = false, message = current.message)
        }.onSuccess { s -> _state.value = s }
            .onFailure { e -> _state.update { it.copy(loading = false, message = e.friendly()) } }
    }

    /** Recorte de detalle del mapa, en RGB_565 para que pese la mitad (no hay transparencia). */
    suspend fun tile(map: MapRow, t: MapTile): ImageBitmap? = runCatching {
        val bytes = maps.image(map.tilePath(t))
        withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 })
                ?.asImageBitmap()
        }
    }.onFailure { Log.w("VF", "tile $t", it) }.getOrNull()

    fun select(id: String?) = _state.update { it.copy(selectedId = id) }
    fun consumeMessage() = _state.update { it.copy(message = null) }
    fun say(msg: String) = _state.update { it.copy(message = msg) }

    fun canDrag(t: BoardToken) = isMaster || t.row.ownerId == myUserId

    fun move(tokenId: String, xM: Double, yM: Double) {
        _state.update { s -> s.copy(tokens = s.tokens.map { if (it.id == tokenId) it.copy(token = it.token.copy(xM = xM, yM = yM)) else it }) }
        viewModelScope.launch { runCatching { sessions.moveToken(tokenId, xM, yM) }.onFailure { say("No se pudo mover: ${it.friendly()}"); reload() } }
    }

    /** Who may open the radial menu (use powers, spend blood) for this token. */
    fun canControl(t: BoardToken) = isMaster || t.row.ownerId == myUserId

    fun token(id: String) = _state.value.tokens.firstOrNull { it.id == id }

    /** Writes a new sheet for a token's character (optimistic, then Supabase). */
    fun updateSheet(tokenId: String, sheet: Character) {
        val t = token(tokenId) ?: return
        val row = t.row.copy(sheet = sheet)
        _state.update { s -> s.copy(tokens = s.tokens.map { if (it.id == tokenId) it.copy(row = row) else it }) }
        viewModelScope.launch { runCatching { characters.save(row) }.onFailure { say("No se pudo guardar: ${it.friendly()}"); reload() } }
    }

    /** Runs a rules operation; returns the message to show (success or reason it was denied). */
    fun apply(tokenId: String, op: (Character) -> BloodResult): String {
        val t = token(tokenId) ?: return "Ficha no encontrada"
        return when (val r = op(t.row.sheet)) {
            is BloodResult.Ok -> { updateSheet(tokenId, r.character); r.message }
            is BloodResult.Denied -> r.reason
        }
    }

    fun edit(tokenId: String, op: (Character) -> Character) {
        val t = token(tokenId) ?: return
        updateSheet(tokenId, op(t.row.sheet))
    }

    // Master ---------------------------------------------------------------
    fun unlock(tokenId: String) { if (isMaster) edit(tokenId) { it.copy(turn = it.turn.copy(actionsLocked = false, lockReason = "")) } }

    fun startCombat() = master { sessions.setCombat(sessionId, CombatInfo(active = true, round = 1)); resetTurns() }
    fun endCombat() = master { sessions.setCombat(sessionId, CombatInfo(active = false, round = 0)); resetTurns() }
    fun nextTurn() = master {
        val c = _state.value.session?.combat ?: CombatInfo()
        sessions.setCombat(sessionId, c.copy(round = c.round + 1))
        resetTurns()
    }

    /** End of scene: blood boosts wear off. */
    fun endScene() = master {
        _state.value.tokens.filter { it.row.sheet.boosts.isNotEmpty() }.forEach { t ->
            characters.save(t.row.copy(sheet = BloodRules.endScene(t.row.sheet)))
        }
    }

    private suspend fun resetTurns() {
        _state.value.tokens.filter { it.row.sheet.turn != TurnState() }.forEach { t ->
            characters.save(t.row.copy(sheet = t.row.sheet.copy(turn = TurnState())))
        }
    }
    fun useMap(mapId: String?) = master {
        sessions.setMap(sessionId, mapId, published = false)
        val live = _state.value.session ?: return@master
        if (mapId != null && !sessions.isPrep(live)) {
            val n = sessions.importPrep(mapId, live)
            if (n > 0) say(if (n == 1) "Se agregó 1 ficha preparada" else "Se agregaron $n fichas preparadas")
        }
    }
    fun publish(published: Boolean) = master { sessions.setMap(sessionId, _state.value.session?.mapId, published) }

    private var viewCenter: Pair<Double, Double>? = null
    fun setViewCenter(xM: Double, yM: Double) { viewCenter = xM to yM }

    fun addTokens(rows: List<CharacterRow>, side: TokenSide) = master {
        val s = _state.value
        val map = s.map
        // En el centro de lo que se está viendo (o del mapa), en una fila de a 3 m.
        val (cx, cy) = viewCenter ?: ((map?.widthM ?: 0.0) / 2 to (map?.heightM ?: 0.0) / 2)
        rows.forEachIndexed { i, r ->
            val x = (cx + (i - (rows.size - 1) / 2.0) * 3.0).coerceIn(0.0, map?.widthM ?: 0.0)
            val y = cy
            // Los enemigos generados siempre entran del lado enemigo.
            sessions.addToken(s.session!!, r, if (r.sheet.kind == CharacterKind.ENEMY) TokenSide.ENEMY else side, x, y)
        }
    }

    fun removeToken(id: String) = master { sessions.removeToken(id); select(null) }
    fun setHidden(id: String, hidden: Boolean) = master { sessions.setHidden(id, hidden) }

    fun saveLocation(loc: MapLocation) = master {
        val map = _state.value.map ?: return@master
        maps.saveLocations(map.id!!, map.locations.filterNot { it.id == loc.id } + loc)
    }

    fun deleteLocation(loc: MapLocation) = master {
        val map = _state.value.map ?: return@master
        maps.saveLocations(map.id!!, map.locations.filterNot { it.id == loc.id })
    }

    suspend fun allCharacters(): List<CharacterRow> = characters.list()

    private fun master(block: suspend () -> Unit) {
        if (!isMaster) return
        viewModelScope.launch {
            runCatching { block() }.onFailure { say(it.friendly()) }
            reload()
        }
    }
}
