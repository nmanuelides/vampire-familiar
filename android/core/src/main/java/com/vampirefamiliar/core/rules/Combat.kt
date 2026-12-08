package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.HealthLevel
import kotlinx.serialization.Serializable

@Serializable
enum class WeaponKind(val label: String) { BRAWL("Pelea"), MELEE("Cuerpo a cuerpo"), FIREARM("Arma de fuego"), THROWN("Arrojadiza") }

@Serializable
data class Weapon(
    val id: String,
    val name: String,
    val kind: WeaponKind,
    /** Flat dice for firearms; bonus over Strength for brawl/melee/thrown. */
    val damage: Int,
    val damageType: DamageType,
    val difficulty: Int = 6,
    /** Effective range in meters (0 = melee, touching). */
    val rangeMeters: Double = 0.0,
    val rate: Int = 1,
    val clip: Int = 0,
    val canAutofire: Boolean = false,
    val imageUrl: String? = null,
    val description: String = "",
) {
    val addsStrength get() = kind != WeaponKind.FIREARM
    val isRanged get() = kind == WeaponKind.FIREARM || kind == WeaponKind.THROWN
    /** Long range: up to twice the listed range at +2 difficulty. */
    val maxRangeMeters get() = if (isRanged) rangeMeters * 2 else MELEE_REACH_METERS

    companion object {
        const val MELEE_REACH_METERS = 1.5
        const val POINT_BLANK_METERS = 2.0

        val FISTS = Weapon("fists", "Puños", WeaponKind.BRAWL, 0, DamageType.BASHING)
        val BITE = Weapon("bite", "Mordisco", WeaponKind.BRAWL, 1, DamageType.AGGRAVATED, description = "Requiere tener al objetivo en presa.")
    }
}

data class MoveRanges(val walk: Double, val jog: Double, val run: Double) {
    /** Hard limit imposed by wounds (meters) — the drag handle cannot go past this. */
    fun limit(level: HealthLevel?): Double = when (level) {
        null, HealthLevel.BRUISED, HealthLevel.HURT -> run
        HealthLevel.INJURED, HealthLevel.WOUNDED -> jog
        HealthLevel.MAULED -> 3.0
        HealthLevel.CRIPPLED -> 1.0
        HealthLevel.INCAPACITATED -> 0.0
    }
}

object Movement {
    fun ranges(c: Character): MoveRanges {
        val dex = c.attrEffective(Attribute.DEXTERITY)
        return MoveRanges(walk = 7.0, jog = 12.0 + dex, run = 20.0 + 3.0 * dex)
    }

    fun limit(c: Character) = ranges(c).limit(Health.level(c.damage))
}

data class AttackPlan(
    val pool: Int,
    val difficulty: Int,
    val label: String,
    val notes: List<String>,
)

data class DamageOutcome(val applied: Int, val type: DamageType, val note: String)

object CombatRules {
    fun attackPool(attacker: Character, weapon: Weapon, distanceMeters: Double, coverDiff: Int = 0, aimDice: Int = 0): AttackPlan {
        val notes = mutableListOf<String>()
        val dex = attacker.attrEffective(Attribute.DEXTERITY)
        val (ability, abilityLabel) = when (weapon.kind) {
            WeaponKind.BRAWL -> Ability.BRAWL to "Pelea"
            WeaponKind.MELEE -> Ability.MELEE to "Armas C.C."
            WeaponKind.FIREARM -> Ability.FIREARMS to "Armas de Fuego"
            WeaponKind.THROWN -> Ability.ATHLETICS to "Atletismo"
        }
        var diff = weapon.difficulty + coverDiff
        if (coverDiff > 0) notes += "Cobertura +$coverDiff dif."
        if (weapon.isRanged) {
            when {
                distanceMeters <= Weapon.POINT_BLANK_METERS -> { diff -= 2; notes += "Quemarropa −2 dif." }
                distanceMeters > weapon.rangeMeters -> { diff += 2; notes += "Largo alcance +2 dif." }
            }
        }
        val aim = aimDice.coerceAtMost(attacker.attrEffective(Attribute.PERCEPTION))
        if (aim > 0) notes += "Apuntar +$aim dados"
        val penalty = Health.dicePenalty(attacker.damage)
        if (penalty < 0) notes += "Heridas $penalty dados"
        val armorPenalty = attacker.equippedArmor?.penalty ?: 0
        if (armorPenalty > 0) notes += "Armadura −$armorPenalty dados"
        val pool = (dex + attacker.abilEffective(ability) + aim + penalty - armorPenalty).coerceAtLeast(0)
        return AttackPlan(pool, diff.coerceIn(2, 10), "Destreza + $abilityLabel", notes)
    }

    fun dodgePool(defender: Character): Int =
        (defender.attrEffective(Attribute.DEXTERITY) + defender.abilEffective(Ability.DODGE) +
            Health.dicePenalty(defender.damage) - (defender.equippedArmor?.penalty ?: 0)).coerceAtLeast(0)

    /** Damage dice: weapon (+Strength, +Potence auto-successes elsewhere) + 1 per net success beyond the first. */
    fun damagePool(attacker: Character, weapon: Weapon, netSuccesses: Int): Int {
        val base = weapon.damage + if (weapon.addsStrength) attacker.attrEffective(Attribute.STRENGTH) else 0
        return base + (netSuccesses - 1).coerceAtLeast(0)
    }

    /** Potence adds automatic successes to Strength-based damage. */
    fun damageAutoSuccesses(attacker: Character, weapon: Weapon): Int =
        if (weapon.addsStrength) attacker.disc(Discipline.POTENCE) else 0

    /**
     * Soak dice. Vampires: Stamina + Fortitude vs bashing/lethal, only Fortitude vs aggravated.
     * Mortals cannot soak lethal with Stamina. Armor adds to bashing/lethal soak for everyone.
     */
    fun soakPool(defender: Character, type: DamageType, isVampire: Boolean = true): Int {
        val fort = if (isVampire) defender.disc(Discipline.FORTITUDE) else 0
        val stamina = defender.attrEffective(Attribute.STAMINA)
        val armor = defender.equippedArmor?.rating ?: 0
        return when {
            type == DamageType.AGGRAVATED -> fort
            !isVampire && type == DamageType.LETHAL -> armor
            else -> stamina + fort + armor
        }
    }

    fun resolveDamage(damageSuccesses: Int, soakSuccesses: Int, type: DamageType, isVampire: Boolean, rules: HouseRules): DamageOutcome {
        var dmg = (damageSuccesses - soakSuccesses).coerceAtLeast(0)
        var note = "Daño $damageSuccesses − absorción $soakSuccesses"
        if (isVampire && type == DamageType.BASHING && rules.halveBashingForVampires) {
            dmg /= 2
            note += " (contundente a la mitad)"
        }
        return DamageOutcome(dmg, type, note)
    }

    fun applyDamage(target: Character, outcome: DamageOutcome): Character =
        target.copy(damage = Health.applyDamage(target.damage, outcome.type, outcome.applied))
}
