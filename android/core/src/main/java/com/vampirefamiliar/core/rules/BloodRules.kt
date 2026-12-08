package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.BloodBoost
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.DamageType

data class HouseRules(
    val halveBashingForVampires: Boolean = true,
)

sealed interface BloodResult {
    data class Ok(val character: Character, val message: String) : BloodResult
    data class Denied(val reason: String) : BloodResult
}

object BloodRules {
    const val AGGRAVATED_HEAL_BLOOD = 5

    fun maxPool(c: Character) = Generation.of(c.generation).bloodPool
    fun perTurn(c: Character) = Generation.of(c.generation).bloodPerTurn

    /** Blood still spendable this turn (outside combat the limit still applies per turn). */
    fun availableThisTurn(c: Character) =
        minOf(c.bloodCurrent, perTurn(c) - c.turn.bloodSpentThisTurn).coerceAtLeast(0)

    private fun spend(c: Character, amount: Int): Character =
        c.copy(bloodCurrent = c.bloodCurrent - amount, turn = c.turn.copy(bloodSpentThisTurn = c.turn.bloodSpentThisTurn + amount))

    /** Generic spend (disciplines, Blush of Life, waking). */
    fun spendBlood(c: Character, amount: Int, reason: String): BloodResult {
        if (amount > c.bloodCurrent) return BloodResult.Denied("No tenés suficiente sangre")
        if (amount > availableThisTurn(c)) return BloodResult.Denied("Tu generación permite gastar ${perTurn(c)} por turno")
        return BloodResult.Ok(spend(c, amount), "Gastaste $amount de sangre: $reason")
    }

    /**
     * Heal bashing/lethal: 1 blood per level. In combat only 1 level per turn and it uses the
     * whole turn (other actions locked until the next turn).
     */
    fun heal(c: Character, levels: Int, inCombat: Boolean): BloodResult {
        val healable = c.damage.count { it != DamageType.AGGRAVATED }
        if (healable == 0) return BloodResult.Denied("No hay daño contundente o letal para curar")
        if (inCombat && c.turn.healedThisTurn) return BloodResult.Denied("Ya te curaste este turno")
        val wanted = if (inCombat) 1 else levels.coerceAtMost(healable)
        val n = minOf(wanted, availableThisTurn(c))
        if (n <= 0) return BloodResult.Denied("No te queda sangre disponible este turno")
        var dmg = c.damage
        repeat(n) { Health.nextHealable(dmg)?.let { dmg = Health.heal(dmg, it, 1) } }
        var next = spend(c, n).copy(damage = dmg)
        if (inCombat) next = next.copy(
            turn = next.turn.copy(healedThisTurn = true, actionsLocked = true, lockReason = "Curándose"),
        )
        return BloodResult.Ok(next, "Curaste $n nivel(es) de salud")
    }

    /** Aggravated: 5 blood + 1 Willpower per level; master enables it during rest. */
    fun healAggravated(c: Character): BloodResult {
        if (DamageType.AGGRAVATED !in c.damage) return BloodResult.Denied("No hay daño agravado")
        if (c.bloodCurrent < AGGRAVATED_HEAL_BLOOD) return BloodResult.Denied("Necesitás 5 de sangre")
        if (c.effectiveWillpower < 1) return BloodResult.Denied("Necesitás 1 de Fuerza de Voluntad")
        val next = c.copy(
            bloodCurrent = c.bloodCurrent - AGGRAVATED_HEAL_BLOOD,
            willpowerCurrent = c.effectiveWillpower - 1,
            damage = Health.heal(c.damage, DamageType.AGGRAVATED, 1),
        )
        return BloodResult.Ok(next, "Curaste 1 nivel agravado")
    }

    /** +1 to a Physical Attribute per blood point for the scene, capped at the generational maximum. */
    fun boost(c: Character, attribute: Attribute, amount: Int): BloodResult {
        if (!attribute.isPhysical) return BloodResult.Denied("Solo se pueden aumentar Atributos Físicos")
        val cap = Generation.of(c.generation).maxTrait
        val room = cap - c.attrEffective(attribute)
        if (room <= 0) return BloodResult.Denied("Ya está en el máximo de tu generación ($cap)")
        val n = minOf(amount, room, availableThisTurn(c))
        if (n <= 0) return BloodResult.Denied("No te queda sangre disponible este turno")
        val next = spend(c, n).copy(boosts = c.boosts + BloodBoost(attribute, n))
        return BloodResult.Ok(next, "+$n hasta el final de la escena")
    }

    fun endScene(c: Character) = c.copy(boosts = emptyList())
}

object WillpowerRules {
    enum class Use(val label: String, val description: String) {
        AUTO_SUCCESS("Éxito automático", "Suma 1 éxito automático a una tirada de este turno."),
        RESIST_FRENZY("Resistir frenesí", "Evita caer en frenesí o Rötschreck durante este turno."),
        IGNORE_WOUNDS("Ignorar heridas", "Ignora las penalizaciones por heridas durante este turno."),
        RESIST_MIND("Resistir dominio", "Resiste un poder mental cuando la disciplina lo permite."),
    }

    fun spend(c: Character, use: Use): BloodResult {
        if (c.effectiveWillpower < 1) return BloodResult.Denied("No te queda Fuerza de Voluntad")
        if (c.turn.willpowerSpentThisTurn) return BloodResult.Denied("Solo 1 punto por turno")
        val next = c.copy(
            willpowerCurrent = c.effectiveWillpower - 1,
            turn = c.turn.copy(willpowerSpentThisTurn = true),
        )
        return BloodResult.Ok(next, use.description)
    }

    fun regain(c: Character, amount: Int = 1) =
        c.copy(willpowerCurrent = (c.effectiveWillpower + amount).coerceAtMost(c.effectiveWillpowerMax))
}
