package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.Armor
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.rules.Weapon
import com.vampirefamiliar.core.rules.WeaponKind

/** Standard Revised weapons and armor, ranges converted from yards to meters. */
object Arsenal {
    private fun yd(y: Int) = Math.round(y * 0.9144 * 10) / 10.0

    private fun gun(id: String, name: String, dmg: Int, rangeYd: Int, rate: Int, clip: Int, auto: Boolean = false, desc: String) =
        Item(
            "arsenal-$id", name, ItemCategory.WEAPON, desc,
            weapon = Weapon(id, name, WeaponKind.FIREARM, dmg, DamageType.LETHAL, 6, yd(rangeYd), rate, clip, auto),
        )

    private fun melee(id: String, name: String, bonus: Int, type: DamageType, diff: Int, desc: String) =
        Item("arsenal-$id", name, ItemCategory.WEAPON, desc, weapon = Weapon(id, name, WeaponKind.MELEE, bonus, type, diff))

    private fun armor(id: String, name: String, rating: Int, penalty: Int, desc: String) =
        Item("arsenal-$id", name, ItemCategory.ARMOR, desc, armor = Armor(rating, penalty))

    val items: List<Item> = listOf(
        gun("revolver-light", "Revólver ligero (.38)", 4, 12, 3, 6, desc = "Fácil de ocultar, poco alcance."),
        gun("revolver-heavy", "Revólver pesado (.44)", 6, 35, 2, 6, desc = "Potente y ruidoso."),
        gun("pistol-light", "Pistola ligera (9 mm)", 4, 20, 4, 17, desc = "Cargador grande, cadencia alta."),
        gun("pistol-heavy", "Pistola pesada (.45)", 5, 30, 3, 7, desc = "Equilibrio entre daño y control."),
        gun("rifle", "Rifle de caza", 8, 200, 1, 5, desc = "Largo alcance; ideal con mira."),
        gun("smg-small", "Subfusil compacto", 4, 25, 3, 30, auto = true, desc = "Permite ráfagas y fuego automático."),
        gun("smg-large", "Subfusil", 4, 50, 3, 32, auto = true, desc = "Permite ráfagas y fuego automático."),
        gun("assault-rifle", "Rifle de asalto", 7, 150, 3, 30, auto = true, desc = "Permite ráfagas y fuego automático."),
        gun("shotgun", "Escopeta", 8, 20, 1, 5, desc = "Devastadora a corta distancia."),
        gun("shotgun-semi", "Escopeta semiautomática", 8, 20, 3, 8, desc = "Como la escopeta, con más cadencia."),
        gun("crossbow", "Ballesta", 5, 20, 1, 1, desc = "Silenciosa. Un virote de madera puede estacar."),
        melee("sap", "Cachiporra", 1, DamageType.BASHING, 4, "Discreta; ideal para dejar inconsciente."),
        melee("club", "Garrote", 2, DamageType.BASHING, 4, "Bate, palo o tubo."),
        melee("knife", "Cuchillo", 1, DamageType.LETHAL, 4, "Fácil de ocultar."),
        melee("sword", "Espada", 2, DamageType.LETHAL, 6, "Puede decapitar con un golpe apuntado."),
        melee("axe", "Hacha", 3, DamageType.LETHAL, 7, "Pesada y brutal."),
        melee("stake", "Estaca", 1, DamageType.LETHAL, 6, "Al corazón (dif. +3, 3 éxitos de daño) deja en letargo."),
        armor("armor-1", "Ropa reforzada (clase 1)", 1, 0, "Cuero grueso o ropa con refuerzos."),
        armor("armor-2", "Chaqueta blindada (clase 2)", 2, 1, "Se puede llevar a diario."),
        armor("armor-3", "Chaleco de Kevlar (clase 3)", 3, 1, "Protección policial estándar."),
        armor("armor-4", "Chaleco antibalas (clase 4)", 4, 2, "Pesado; se nota a simple vista."),
        armor("armor-5", "Equipo antidisturbios (clase 5)", 5, 3, "Protección total, muy aparatosa."),
    )
}
