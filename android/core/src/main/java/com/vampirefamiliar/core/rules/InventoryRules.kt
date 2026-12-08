package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.InventoryEntry
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory

object InventoryRules {
    const val MAX_EQUIPPED_WEAPONS = 2

    fun add(c: Character, item: Item, quantity: Int = 1): Character {
        val idx = c.inventory.indexOfFirst { it.item.id == item.id }
        if (item.stackable && idx >= 0) {
            val e = c.inventory[idx]
            return c.copy(inventory = c.inventory.toMutableList().also { it[idx] = e.copy(quantity = e.quantity + quantity, item = item) })
        }
        val ammo = item.weapon?.takeIf { it.clip > 0 }?.clip
        val entries = if (item.stackable) listOf(InventoryEntry(item, quantity)) else List(quantity) { InventoryEntry(item, 1, ammo = ammo) }
        return c.copy(inventory = c.inventory + entries)
    }

    fun remove(c: Character, index: Int, quantity: Int = Int.MAX_VALUE): Character {
        val e = c.inventory.getOrNull(index) ?: return c
        val list = c.inventory.toMutableList()
        if (e.quantity > quantity) list[index] = e.copy(quantity = e.quantity - quantity) else list.removeAt(index)
        return c.copy(inventory = list)
    }

    /**
     * Toggles equipped. Up to 2 weapons in hand; only one armor (equipping another swaps it).
     * Gear/consumables cannot be equipped.
     */
    fun toggleEquip(c: Character, index: Int): Pair<Character, String?> {
        val e = c.inventory.getOrNull(index) ?: return c to null
        val list = c.inventory.toMutableList()
        if (e.equipped) {
            list[index] = e.copy(equipped = false)
            return c.copy(inventory = list) to null
        }
        when (e.item.category) {
            ItemCategory.WEAPON -> {
                if (list.count { it.equipped && it.item.weapon != null } >= MAX_EQUIPPED_WEAPONS)
                    return c to "Solo podés tener $MAX_EQUIPPED_WEAPONS armas en mano"
            }
            ItemCategory.ARMOR -> list.indices.filter { list[it].equipped && list[it].item.armor != null }
                .forEach { list[it] = list[it].copy(equipped = false) }
            else -> return c to "Este ítem no se equipa"
        }
        list[index] = e.copy(equipped = true)
        return c.copy(inventory = list) to null
    }

    fun shoot(c: Character, index: Int, rounds: Int = 1): Character {
        val e = c.inventory.getOrNull(index) ?: return c
        val ammo = e.ammo ?: return c
        return c.copy(inventory = c.inventory.toMutableList().also { it[index] = e.copy(ammo = (ammo - rounds).coerceAtLeast(0)) })
    }

    fun reload(c: Character, index: Int): Character {
        val e = c.inventory.getOrNull(index) ?: return c
        val clip = e.item.weapon?.clip?.takeIf { it > 0 } ?: return c
        return c.copy(inventory = c.inventory.toMutableList().also { it[index] = e.copy(ammo = clip) })
    }

    /** Re-syncs sheet copies after the master edits an item in the catalog. */
    fun refreshItem(c: Character, item: Item): Character =
        c.copy(inventory = c.inventory.map { if (it.item.id == item.id) it.copy(item = item) else it })
}
