package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Background
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.CreationInfo
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.InventoryEntry
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.model.MeritFlaw
import com.vampirefamiliar.core.model.Virtue
import com.vampirefamiliar.core.rules.InventoryRules
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.rules.WeaponKind
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Trae los vampiros y los ítems de la app web anterior (tablas `characters` e `items`) a las
 * tablas nuevas. Lo corre el Narrador, que puede leer todos los viejos: cada vampiro entra en su
 * crónica con el mismo id (así no se duplica) y después se le devuelve el dueño original, para
 * que cada jugador lo siga editando desde su celular.
 */
object LegacyImport {

    /** Devuelve cuántos vampiros se importaron. */
    suspend fun run(): Int {
        val client = Backend.client
        val me = client.auth.currentUserOrNull()?.id ?: return 0
        val old = client.from("characters").select().decodeList<JsonObject>()
        if (old.isEmpty()) return 0
        val chronicle = ChronicleRepository().ensureMine()
        val characters = client.from("vf_characters")
        val present = characters.select { filter { isIn("id", old.mapNotNull { it.str("id") }) } }
            .decodeList<JsonObject>().mapNotNull { it.str("id") }.toSet()

        // Ítems viejos: pasan al catálogo de la crónica y a los inventarios.
        val items = runCatching { client.from("items").select().decodeList<JsonObject>() }.getOrDefault(emptyList())
            .mapNotNull { o -> o.str("id")?.let { it to item(o) } }.toMap()
        if (items.isNotEmpty()) runCatching {
            client.from("vf_items").upsert(items.values.map { ItemRow(id = it.id, chronicleId = chronicle.id, data = it) }) {
                ignoreDuplicates = true
            }
        }

        var imported = 0
        old.filter { it.str("id") !in present }.forEach { o ->
            val id = o.str("id") ?: return@forEach
            val owner = o.str("user_id")
            val sheet = sheet(o, items)
            characters.insert(
                CharacterRow(id = id, chronicleId = chronicle.id, name = sheet.name, clan = sheet.clan.name, kind = sheet.kind.name, sheet = sheet),
            )
            // Se crea a nombre del Narrador (es lo que permite la base) y se le devuelve al jugador.
            if (owner != null && owner != me) runCatching {
                characters.update({ set("owner_id", owner) }) { filter { eq("id", id) } }
            }
            imported++
        }
        return imported
    }

    private fun sheet(o: JsonObject, items: Map<String, Item>): Character {
        val attrs = o.obj("attributes")
        val abil = o.obj("abilities")
        val adv = o.obj("advantages")
        val generationCol = o.int("generation") ?: 13
        val bgs = adv?.obj("backgrounds")
        val extras = mutableListOf<String>()

        val backgrounds = buildMap {
            bgs?.forEach { (k, v) ->
                val dots = v.intValue() ?: 0
                if (dots <= 0) return@forEach
                val bg = enumOrNull<Background>(snake(k))
                if (bg != null) put(bg, dots) else extras += "$k: $dots"
            }
            // La generación vieja venía en su propia columna.
            val fromColumn = (13 - generationCol).coerceAtLeast(0)
            val gen = maxOf(get(Background.GENERATION) ?: 0, fromColumn)
            if (gen > 0) put(Background.GENERATION, gen) else remove(Background.GENERATION)
        }
        val health = o.obj("health")
        val damage = listOf("bruised", "hurt", "injured", "wounded", "mauled", "crippled", "incapacitated")
            .count { health?.get(it)?.jsonPrimitive?.booleanOrNull == true }
        val locked = o["is_locked"]?.jsonPrimitive?.booleanOrNull == true
        val notes = buildList {
            o.str("chronicle")?.takeIf { it.isNotBlank() }?.let { add("Crónica: $it") }
            if (extras.isNotEmpty()) add("Trasfondos: ${extras.joinToString()}")
            add("Importado de la versión web.")
        }.joinToString("\n")

        return Character(
            name = o.str("name").orEmpty(),
            player = o.str("player").orEmpty(),
            concept = o.str("concept").orEmpty(),
            nature = o.str("nature").orEmpty(),
            demeanor = o.str("demeanor").orEmpty(),
            sire = o.str("sire").orEmpty(),
            clan = enumOrNull<Clan>(snake(o.str("clan").orEmpty())) ?: Clan.CAITIFF,
            kind = CharacterKind.PLAYER,
            attributes = Attribute.entries.associateWith { a ->
                (attrs?.values?.firstNotNullOfOrNull { g -> g.jsonObject[camel(a.name)]?.intValue() } ?: 1).coerceAtLeast(1)
            },
            abilities = Ability.entries.mapNotNull { a ->
                abil?.values?.firstNotNullOfOrNull { g -> g.jsonObject[camel(a.name)]?.intValue() }?.takeIf { it > 0 }?.let { a to it }
            }.toMap(),
            disciplines = buildMap {
                adv?.obj("disciplines")?.forEach { (k, v) ->
                    val d = enumOrNull<Discipline>(snake(k)) ?: return@forEach
                    val dots = v.intValue() ?: 0
                    if (dots > 0) put(d, dots)
                }
            },
            backgrounds = backgrounds,
            virtues = Virtue.entries.associateWith { v -> (adv?.obj("virtues")?.get(camel(v.name))?.intValue() ?: 1).coerceAtLeast(1) },
            meritsFlaws = (o["merits_and_flaws"] as? JsonArray).orEmpty().mapNotNull { m ->
                (m as? JsonObject)?.str("name")?.takeIf { it.isNotBlank() }?.let { MeritFlaw(it, 0, isFlaw = false) }
            },
            humanity = o.int("humanity"),
            willpowerMax = o.int("willpower"),
            willpowerCurrent = o.int("willpower_current"),
            bloodCurrent = o.int("blood_pool_current") ?: o.int("blood_pool") ?: 10,
            damage = List(damage) { DamageType.BASHING },
            experienceTotal = o.int("experience") ?: 0,
            inventory = readyWeapons((o["inventory_ids"] as? JsonArray).orEmpty().mapNotNull { e ->
                (e as? JsonPrimitive)?.content?.let(items::get)?.let { InventoryEntry(it) }
            }),
            creation = CreationInfo(bonusFreebies = o.int("extra_freebies") ?: 0, finalized = locked),
            notes = notes,
        )
    }

    /**
     * La web no sabía de armas en mano ni de balas: se equipan hasta 2 armas (primero las de fuego)
     * y las de fuego quedan con el cargador lleno.
     */
    fun readyWeapons(inventory: List<InventoryEntry>): List<InventoryEntry> {
        val hands = inventory.withIndex().filter { it.value.item.weapon != null }
            .sortedByDescending { it.value.item.weapon?.kind == WeaponKind.FIREARM }.take(InventoryRules.MAX_EQUIPPED_WEAPONS).map { it.index }
        val alreadyEquipped = inventory.any { it.equipped && it.item.weapon != null }
        return inventory.mapIndexed { i, e ->
            val clip = e.item.weapon?.clip?.takeIf { it > 0 }
            e.copy(
                equipped = e.equipped || (!alreadyEquipped && i in hands),
                ammo = e.ammo ?: clip,
            )
        }
    }

    /** Arreglo de una vez para los vampiros ya traídos: arma en mano y balas. Devuelve cuántos cambió. */
    suspend fun fixImportedWeapons(): Int {
        val repo = CharacterRepository()
        var fixed = 0
        repo.list().filter { it.sheet.notes.contains("Importado de la versión web.") }.forEach { row ->
            val ready = readyWeapons(row.sheet.inventory)
            if (ready != row.sheet.inventory) {
                repo.save(row.copy(sheet = row.sheet.copy(inventory = ready)))
                fixed++
            }
        }
        return fixed
    }

    /** "+5 Letales", "+1 (Letal)", "+6/7 Letales": arma de fuego si tira 3 dados o más, si no cuerpo a cuerpo. */
    private fun item(o: JsonObject): Item {
        val id = o.str("id").orEmpty()   // vf_items.id es uuid: se conserva el del ítem viejo
        val name = o.str("name").orEmpty()
        val text = o.str("damage").orEmpty()
        val description = o.str("description").orEmpty()
        val dice = Regex("""\d+""").find(text)?.value?.toInt()
        val type = when {
            text.contains("agrav", ignoreCase = true) -> DamageType.AGGRAVATED
            text.contains("contund", ignoreCase = true) -> DamageType.BASHING
            else -> DamageType.LETHAL
        }
        val weapon = dice?.let { n ->
            if (n >= 3) {
                val clip = Regex("""(\d+)\s*bala""", RegexOption.IGNORE_CASE).find(description)?.groupValues?.get(1)?.toInt() ?: 8
                Weapon(id, name, WeaponKind.FIREARM, n, type, 6, rangeMeters = if (n >= 7) 90.0 else 25.0, rate = 3, clip = clip)
            } else Weapon(id, name, WeaponKind.MELEE, n, type, 4)
        }
        return Item(
            id, name, if (weapon != null) ItemCategory.WEAPON else ItemCategory.GEAR,
            description = listOf(description, text).filter { it.isNotBlank() }.joinToString(" · "),
            imageUrl = o.str("image_url"),
            weapon = weapon,
        )
    }

    private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
    private fun JsonObject.int(k: String) = (this[k] as? JsonPrimitive)?.intOrNull
    private fun JsonObject.obj(k: String) = this[k] as? JsonObject
    private fun JsonElement.intValue() = (this as? JsonPrimitive)?.intOrNull

    /** "animalKen" / "Followers of Set" → "ANIMAL_KEN" / "FOLLOWERS_OF_SET". */
    private fun snake(s: String) = s.trim().replace(Regex("([a-z])([A-Z])"), "$1_$2").replace(' ', '_').uppercase()

    /** "ANIMAL_KEN" → "animalKen". */
    private fun camel(s: String) = s.lowercase().split('_').mapIndexed { i, p -> if (i == 0) p else p.replaceFirstChar { it.uppercase() } }.joinToString("")

    private inline fun <reified E : Enum<E>> enumOrNull(name: String) = enumValues<E>().firstOrNull { it.name == name }
}
