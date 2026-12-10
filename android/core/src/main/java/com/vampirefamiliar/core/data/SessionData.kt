package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.MapLocation
import com.vampirefamiliar.core.model.TokenSide
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChronicleRow(
    val id: String? = null,
    @SerialName("master_id") val masterId: String? = null,
    val name: String,
)

@Serializable
data class MapRow(
    val id: String? = null,
    @SerialName("chronicle_id") val chronicleId: String,
    val name: String,
    @SerialName("image_path") val imagePath: String,
    val north: Double, val south: Double, val east: Double, val west: Double,
    @SerialName("width_m") val widthM: Double,
    @SerialName("height_m") val heightM: Double,
    val locations: List<MapLocation> = emptyList(),
)

@Serializable
data class SessionRow(
    val id: String? = null,
    @SerialName("chronicle_id") val chronicleId: String,
    val code: String,
    @SerialName("map_id") val mapId: String? = null,
    @SerialName("map_published") val mapPublished: Boolean = false,
    val combat: CombatInfo = CombatInfo(),
)

/** Una ficha en el orden de iniciativa. */
@Serializable
data class InitiativeEntry(val tokenId: String, val value: Int)

/**
 * Estado del combate (jsonb de vf_sessions): ronda, orden de iniciativa de mayor a menor y a quién
 * le toca ([current] indexa [order]).
 */
@Serializable
data class CombatInfo(
    val active: Boolean = false,
    val round: Int = 0,
    val order: List<InitiativeEntry> = emptyList(),
    val current: Int = 0,
) {
    val currentTokenId: String? get() = if (active) order.getOrNull(current)?.tokenId else null
}

/**
 * Lo que queda en el registro de la sesión. Un ataque de un jugador viaja así hasta la tablet:
 * los jugadores no pueden escribir la ficha de un enemigo, así que el Narrador aplica el daño
 * ([applied] = false) cuando le llega.
 */
@Serializable
data class CombatEvent(
    val text: String,
    @SerialName("target_character_id") val targetCharacterId: String? = null,
    @SerialName("damage_type") val damageType: DamageType? = null,
    val amount: Int = 0,
    val applied: Boolean = true,
)

@Serializable
data class EventRow(
    val id: Long? = null,
    @SerialName("session_id") val sessionId: String,
    @SerialName("author_id") val authorId: String? = null,
    val kind: String,
    val payload: CombatEvent,
)

@Serializable
data class TokenRow(
    val id: String? = null,
    @SerialName("session_id") val sessionId: String,
    @SerialName("character_id") val characterId: String,
    @SerialName("x_m") val xM: Double = 0.0,
    @SerialName("y_m") val yM: Double = 0.0,
    val side: TokenSide = TokenSide.ALLY,
    val hidden: Boolean = false,
)

private val uid get() = Backend.client.auth.currentUserOrNull()?.id

class ChronicleRepository {
    private val table get() = Backend.client.from("vf_chronicles")

    /** The master's chronicle; created on first use. */
    suspend fun ensureMine(): ChronicleRow {
        val me = uid ?: error("Sin sesión")
        table.select { filter { eq("master_id", me) }; order("created_at", Order.ASCENDING) }
            .decodeList<ChronicleRow>().firstOrNull()?.let { return it }
        return table.insert(ChronicleRow(masterId = me, name = "Crónica")) { select() }.decodeSingle()
    }
}

/** Recorte de detalle: nivel 1 = grilla 2×2, nivel 2 = 4×4 (ver captureWithDetail). */
data class MapTile(val level: Int, val x: Int, val y: Int)

/** Niveles de detalle de un mapa: van en el nombre del archivo ("<id>@2.jpg"), así no hace falta otra columna. */
val MapRow.detailLevels: Int get() = Regex("""@(\d)\.jpg$""").find(imagePath)?.groupValues?.get(1)?.toInt() ?: 0

fun MapRow.tilePath(t: MapTile) = imagePath.removeSuffix(".jpg") + "/${t.level}-${t.x}-${t.y}.jpg"

class MapRepository {
    private val table get() = Backend.client.from("vf_maps")
    private val bucket get() = Backend.client.storage.from("maps")
    private val imageCache = mutableMapOf<String, ByteArray>()

    suspend fun list(chronicleId: String): List<MapRow> =
        table.select { filter { eq("chronicle_id", chronicleId) }; order("created_at", Order.DESCENDING) }.decodeList()

    suspend fun get(id: String): MapRow? = table.select { filter { eq("id", id) } }.decodeSingleOrNull()

    suspend fun create(row: MapRow, jpeg: ByteArray, levels: Int = 0, tiles: Map<MapTile, ByteArray> = emptyMap()): MapRow {
        val path = "${row.chronicleId}/${UUID.randomUUID()}" + (if (levels > 0) "@$levels" else "") + ".jpg"
        val saved = row.copy(imagePath = path)
        bucket.upload(path, jpeg) { upsert = true }
        imageCache[path] = jpeg
        coroutineScope {
            tiles.entries.chunked(4).forEach { chunk ->
                chunk.map { (t, bytes) -> async { bucket.upload(saved.tilePath(t), bytes) { upsert = true } } }.awaitAll()
            }
        }
        return table.insert(saved) { select() }.decodeSingle()
    }

    suspend fun image(path: String): ByteArray = imageCache[path] ?: bucket.downloadAuthenticated(path).also { imageCache[path] = it }

    suspend fun saveLocations(mapId: String, locations: List<MapLocation>) {
        table.update({ set("locations", locations) }) { filter { eq("id", mapId) } }
    }

    suspend fun rename(mapId: String, name: String) {
        table.update({ set("name", name) }) { filter { eq("id", mapId) } }
    }

    suspend fun delete(map: MapRow) {
        table.delete { filter { eq("id", map.id!!) } }
        val tiles = (1..map.detailLevels).flatMap { l ->
            val n = 1 shl l
            (0 until n).flatMap { y -> (0 until n).map { x -> map.tilePath(MapTile(l, x, y)) } }
        }
        runCatching { bucket.delete(listOf(map.imagePath) + tiles) }
    }
}

class SessionRepository(private val characters: CharacterRepository = CharacterRepository()) {
    private val sessions get() = Backend.client.from("vf_sessions")
    private val tokens get() = Backend.client.from("vf_tokens")
    private val members get() = Backend.client.from("vf_chronicle_members")

    suspend fun create(chronicleId: String): SessionRow {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        val code = (1..6).map { alphabet.random() }.joinToString("")
        return sessions.insert(SessionRow(chronicleId = chronicleId, code = code)) { select() }.decodeSingle()
    }

    suspend fun get(id: String): SessionRow? = sessions.select { filter { eq("id", id) } }.decodeSingleOrNull()

    /** La última sesión de juego (las de preparación de mapas no cuentan). */
    suspend fun latestFor(chronicleId: String): SessionRow? =
        sessions.select { filter { eq("chronicle_id", chronicleId) }; order("created_at", Order.DESCENDING); limit(30) }
            .decodeList<SessionRow>().firstOrNull { !isPrep(it) }

    /**
     * Cada mapa tiene una sesión oculta para prepararlo fuera del juego (fichas, enemigos, marcadores).
     * Su código va en minúsculas, así que nadie puede unirse escribiéndolo.
     */
    suspend fun prepFor(map: MapRow): SessionRow {
        val code = prepCode(map.id!!)
        sessions.select { filter { eq("code", code) } }.decodeSingleOrNull<SessionRow>()?.let { return it }
        return sessions.insert(SessionRow(chronicleId = map.chronicleId, code = code, mapId = map.id)) { select() }.decodeSingle()
    }

    /** Copia a [live] lo preparado para el mapa; devuelve cuántas fichas trajo. */
    suspend fun importPrep(mapId: String, live: SessionRow): Int {
        val prep = sessions.select { filter { eq("code", prepCode(mapId)) } }.decodeSingleOrNull<SessionRow>() ?: return 0
        val prepared = tokens(prep.id!!)
        if (prepared.isEmpty()) return 0
        tokens.upsert(prepared.map { it.copy(id = null, sessionId = live.id!!) }) { onConflict = "session_id,character_id" }
        return prepared.size
    }

    suspend fun deletePrep(mapId: String) {
        sessions.delete { filter { eq("code", prepCode(mapId)) } }
    }

    private fun prepCode(mapId: String) = "prep-$mapId"
    fun isPrep(s: SessionRow) = s.code.startsWith("prep-")

    suspend fun setCombat(sessionId: String, combat: CombatInfo) {
        sessions.update({ set("combat", combat) }) { filter { eq("id", sessionId) } }
    }

    suspend fun setMap(sessionId: String, mapId: String?, published: Boolean) {
        sessions.update({ set("map_id", mapId); set("map_published", published) }) { filter { eq("id", sessionId) } }
    }

    /** Player joins with a code: becomes a chronicle member, links the vampire and drops its token. */
    suspend fun join(code: String, character: CharacterRow): SessionRow {
        val session = sessions.select { filter { eq("code", code.trim().uppercase()) } }.decodeSingleOrNull<SessionRow>()
            ?: error("No existe una sesión con el código $code")
        val me = uid ?: error("Sin sesión")
        members.upsert(mapOf("chronicle_id" to session.chronicleId, "user_id" to me)) { ignoreDuplicates = true }
        characters.save(character.copy(chronicleId = session.chronicleId))
        tokens.upsert(TokenRow(sessionId = session.id!!, characterId = character.id!!)) {
            onConflict = "session_id,character_id"; ignoreDuplicates = true
        }
        return session
    }

    suspend fun tokens(sessionId: String): List<TokenRow> = tokens.select { filter { eq("session_id", sessionId) } }.decodeList()

    suspend fun addToken(session: SessionRow, character: CharacterRow, side: TokenSide, xM: Double, yM: Double) {
        if (character.chronicleId != session.chronicleId) characters.save(character.copy(chronicleId = session.chronicleId))
        tokens.upsert(TokenRow(sessionId = session.id!!, characterId = character.id!!, xM = xM, yM = yM, side = side)) {
            onConflict = "session_id,character_id"
        }
    }

    suspend fun moveToken(tokenId: String, xM: Double, yM: Double) {
        tokens.update({ set("x_m", xM); set("y_m", yM) }) { filter { eq("id", tokenId) } }
    }

    suspend fun setHidden(tokenId: String, hidden: Boolean) {
        tokens.update({ set("hidden", hidden) }) { filter { eq("id", tokenId) } }
    }

    suspend fun removeToken(tokenId: String) {
        tokens.delete { filter { eq("id", tokenId) } }
    }

    suspend fun charactersFor(ids: List<String>): List<CharacterRow> =
        if (ids.isEmpty()) emptyList()
        else Backend.client.from("vf_characters").select { filter { isIn("id", ids) } }.decodeList()

    // Registro de combate ---------------------------------------------------------
    private val events get() = Backend.client.from("vf_events")

    suspend fun postEvent(sessionId: String, kind: String, payload: CombatEvent) {
        events.insert(EventRow(sessionId = sessionId, kind = kind, payload = payload))
    }

    /** Eventos de la sesión posteriores a [afterId] (los últimos [limit] si es null), del más viejo al más nuevo. */
    suspend fun eventsAfter(sessionId: String, afterId: Long?, limit: Long = 30): List<EventRow> =
        events.select {
            filter { eq("session_id", sessionId); if (afterId != null) gt("id", afterId) }
            order("id", Order.DESCENDING); limit(limit)
        }.decodeList<EventRow>().reversed()

    /** Avisa cada vez que se agrega algo al registro de la sesión. */
    fun eventInserts(sessionId: String): Flow<Unit> = callbackFlow {
        val channel = Backend.client.channel("vf-events-$sessionId")
        channel.postgresChangeFlow<PostgresAction.Insert>("public") { table = "vf_events"; filter("session_id", FilterOperator.EQ, sessionId) }
            .onEach { trySend(Unit) }.launchIn(this)
        launch { channel.subscribe() }
        awaitClose { CoroutineScope(Dispatchers.IO).launch { Backend.client.realtime.removeChannel(channel) } }
    }

    /**
     * Emits whenever anything that the board shows changes (tokens, sheets, session, maps).
     * Consumers simply re-fetch: tables are tiny and it keeps every device consistent.
     */
    fun changes(sessionId: String): Flow<Unit> = callbackFlow {
        val channel = Backend.client.channel("vf-session-$sessionId")
        val flows = listOf(
            channel.postgresChangeFlow<PostgresAction>("public") { table = "vf_tokens"; filter("session_id", FilterOperator.EQ, sessionId) },
            channel.postgresChangeFlow<PostgresAction>("public") { table = "vf_sessions"; filter("id", FilterOperator.EQ, sessionId) },
            channel.postgresChangeFlow<PostgresAction>("public") { table = "vf_characters" },
            channel.postgresChangeFlow<PostgresAction>("public") { table = "vf_maps" },
        )
        merge(*flows.toTypedArray()).onEach { trySend(Unit) }.launchIn(this)
        launch { channel.subscribe() }
        awaitClose { CoroutineScope(Dispatchers.IO).launch { Backend.client.realtime.removeChannel(channel) } }
    }
}
