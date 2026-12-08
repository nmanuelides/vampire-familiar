package com.vampirefamiliar.core.model

import com.vampirefamiliar.core.rules.Weapon
import kotlinx.serialization.Serializable

@Serializable
enum class ItemCategory(val label: String) {
    WEAPON("Arma"), ARMOR("Armadura"), GEAR("Equipo"), CONSUMABLE("Consumible")
}

/** Revised armor: adds to soak vs bashing/lethal, subtracts dice from Dexterity rolls. */
@Serializable
data class Armor(val rating: Int, val penalty: Int)

@Serializable
data class Item(
    val id: String,
    val name: String,
    val category: ItemCategory,
    val description: String = "",
    val imageUrl: String? = null,
    val weapon: Weapon? = null,
    val armor: Armor? = null,
    /** Stackable items (gear/consumables) merge in the inventory. */
    val stackable: Boolean = category == ItemCategory.GEAR || category == ItemCategory.CONSUMABLE,
) {
    /** Weapon stats carrying this item's identity. */
    fun asWeapon(): Weapon? = weapon?.copy(id = id, name = name, imageUrl = imageUrl, description = description)
}

/** A copy of the item lives in the sheet, so players never depend on the master's catalog. */
@Serializable
data class InventoryEntry(
    val item: Item,
    val quantity: Int = 1,
    val equipped: Boolean = false,
    /** Rounds loaded (firearms only). */
    val ammo: Int? = null,
)
