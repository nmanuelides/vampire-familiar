package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.BuildConfig
import com.vampirefamiliar.core.model.Character
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

object Backend {
    val client by lazy {
        createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY) {
            // Nulls are omitted so DB defaults (owner_id = auth.uid(), ids) apply on insert.
            defaultSerializer = KotlinXSerializer(Json { ignoreUnknownKeys = true; explicitNulls = false; encodeDefaults = true })
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime)
        }
    }
}

class AuthRepository {
    private val auth get() = Backend.client.auth

    val sessionStatus get() = auth.sessionStatus
    val currentUserId: String? get() = auth.currentUserOrNull()?.id

    suspend fun signIn(email: String, password: String) = auth.signInWith(Email) {
        this.email = email
        this.password = password
    }

    suspend fun signUp(email: String, password: String) = auth.signUpWith(Email) {
        this.email = email
        this.password = password
    }

    suspend fun signOut() = auth.signOut()
}

/** Row of `vf_characters`: the sheet lives in `sheet` (jsonb), indexed fields are duplicated for queries. */
@Serializable
data class CharacterRow(
    val id: String? = null,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("chronicle_id") val chronicleId: String? = null,
    val name: String,
    val clan: String,
    val kind: String,
    val sheet: Character,
)

class CharacterRepository {
    private val table get() = Backend.client.from("vf_characters")

    /** RLS decides visibility: players see their own, the master of a chronicle sees all of it. */
    suspend fun list(): List<CharacterRow> = table.select().decodeList()

    suspend fun save(row: CharacterRow): CharacterRow {
        val payload = row.copy(name = row.sheet.name, clan = row.sheet.clan.name, kind = row.sheet.kind.name)
        return if (row.id == null) table.insert(payload) { select() }.decodeSingle()
        else table.update(payload) { select(); filter { eq("id", row.id) } }.decodeSingle()
    }

    suspend fun delete(id: String) {
        table.delete { filter { eq("id", id) } }
    }
}

class StorageRepository {
    /** Uploads an avatar to the existing public `avatars` bucket and returns its public URL. */
    suspend fun uploadAvatar(bytes: ByteArray): String {
        val uid = Backend.client.auth.currentUserOrNull()?.id ?: "anon"
        val path = "$uid/${UUID.randomUUID()}.jpg"
        val bucket = Backend.client.storage.from("avatars")
        // Sin upsert: el bucket solo deja insertar (upsert pide además permiso de lectura y edición)
        // y la ruta es nueva cada vez, así que nunca pisa nada.
        bucket.upload(path, bytes) { upsert = false }
        return bucket.publicUrl(path)
    }
}

@Serializable
data class ItemRow(
    val id: String,
    @SerialName("owner_id") val ownerId: String? = null,
    @SerialName("chronicle_id") val chronicleId: String? = null,
    val data: com.vampirefamiliar.core.model.Item,
)

class ItemRepository(private val characters: CharacterRepository = CharacterRepository()) {
    private val table get() = Backend.client.from("vf_items")

    suspend fun list(): List<com.vampirefamiliar.core.model.Item> = table.select().decodeList<ItemRow>().map { it.data }

    /** Saves the item and refreshes the copies already sitting in character sheets. Returns sheets updated. */
    suspend fun save(item: com.vampirefamiliar.core.model.Item): Int {
        table.upsert(ItemRow(id = item.id, data = item))
        var updated = 0
        characters.list().filter { r -> r.sheet.inventory.any { it.item.id == item.id } }.forEach { r ->
            characters.save(r.copy(sheet = com.vampirefamiliar.core.rules.InventoryRules.refreshItem(r.sheet, item)))
            updated++
        }
        return updated
    }

    suspend fun delete(id: String) {
        table.delete { filter { eq("id", id) } }
    }

    suspend fun uploadImage(bytes: ByteArray): String {
        val uid = Backend.client.auth.currentUserOrNull()?.id ?: "anon"
        val path = "$uid/${UUID.randomUUID()}.jpg"
        val bucket = Backend.client.storage.from("items")
        // Sin upsert: el bucket solo deja insertar (upsert pide además permiso de lectura y edición)
        // y la ruta es nueva cada vez, así que nunca pisa nada.
        bucket.upload(path, bytes) { upsert = false }
        return bucket.publicUrl(path)
    }
}
