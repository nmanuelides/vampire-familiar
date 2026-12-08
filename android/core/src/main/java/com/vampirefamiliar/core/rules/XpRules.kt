package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Clan

/** Experience costs (Revised) for raising a finalized character by one dot. */
object XpRules {
    /** Null = cannot be bought with XP (only the master can change it). */
    fun cost(c: Character, t: Trait): Int? {
        val cur = CreationRules.value(c, t)
        return when (t) {
            is Trait.Attr -> cur * 4
            is Trait.Abil -> if (cur == 0) 3 else cur * 2
            is Trait.Disc -> when {
                cur == 0 -> 10
                c.clan == Clan.CAITIFF -> cur * 6
                c.clan.isClanDiscipline(t.d) -> cur * 5
                else -> cur * 7
            }
            is Trait.Virt -> cur * 2
            Trait.Humanity -> cur * 2
            Trait.Willpower -> cur
            is Trait.Bg -> null
        }
    }

    val available: (Character) -> Int = { it.experienceTotal - it.experienceSpent }

    fun canBuy(c: Character, t: Trait): Change {
        if (t is Trait.Attr && CreationRules.isLocked(c, t.a)) return Change.Blocked("Los Nosferatu tienen Apariencia 0")
        val cost = cost(c, t) ?: return Change.Blocked("Los Trasfondos los sube el Narrador")
        val max = when (t) {
            is Trait.Virt -> 5
            Trait.Humanity, Trait.Willpower -> 10
            else -> Generation.of(c.generation).maxTrait
        }
        if (CreationRules.value(c, t) >= max) return Change.Blocked("Máximo $max")
        if (cost > available(c)) return Change.Blocked("Cuesta $cost PX y tenés ${available(c)}")
        return Change.Ok
    }

    fun buy(c: Character, t: Trait): Character {
        if (canBuy(c, t) != Change.Ok) return c
        val cost = cost(c, t)!!
        val raised = CreationRules.set(c, t, CreationRules.value(c, t) + 1)
        return raised.copy(experienceSpent = c.experienceSpent + cost)
    }
}
