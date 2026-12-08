package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.AbilityGroup
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Background
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.Priority
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.model.Virtue

/** A trait that can be raised/lowered on the sheet. */
sealed interface Trait {
    data class Attr(val a: Attribute) : Trait
    data class Abil(val a: Ability) : Trait
    data class Disc(val d: Discipline) : Trait
    data class Bg(val b: Background) : Trait
    data class Virt(val v: Virtue) : Trait
    data object Humanity : Trait
    data object Willpower : Trait
}

data class Pool(val budget: Int, val spent: Int) {
    val remaining get() = budget - spent
    val overflow get() = (spent - budget).coerceAtLeast(0)
}

/** Everything derived from the sheet; nothing here is stored, so it can never drift. */
data class CreationSummary(
    val attributes: Map<TraitGroup, Pool>,
    val abilities: Map<AbilityGroup, Pool>,
    /** Ability dots above 3 (always paid with freebies). */
    val abilityDotsAboveCap: Int,
    val disciplines: Pool,
    /** Out-of-clan discipline dots (always paid with freebies). */
    val outOfClanDisciplineDots: Int,
    val backgrounds: Pool,
    val virtues: Pool,
    val extraHumanity: Int,
    val extraWillpower: Int,
    val freebiesTotal: Int,
    val freebiesSpent: Int,
) {
    val freebiesRemaining get() = freebiesTotal - freebiesSpent

    /** Problems that block finalizing the character. */
    val blockers: List<String>
        get() = buildList {
            if (freebiesRemaining < 0) add("Gastaste ${-freebiesRemaining} gratuitos de más")
            attributes.forEach { (g, p) -> if (p.remaining > 0) add("Faltan ${p.remaining} puntos en Atributos ${g.label}") }
            abilities.forEach { (g, p) -> if (p.remaining > 0) add("Faltan ${p.remaining} puntos en ${g.label}") }
            if (disciplines.remaining > 0) add("Faltan ${disciplines.remaining} puntos de Disciplinas")
            if (backgrounds.remaining > 0) add("Faltan ${backgrounds.remaining} puntos de Trasfondos")
            if (virtues.remaining > 0) add("Faltan ${virtues.remaining} puntos de Virtudes")
        }

    /** Not blocking: leftover freebies are allowed but worth a warning. */
    val warnings: List<String>
        get() = if (freebiesRemaining > 0) listOf("Te quedan $freebiesRemaining gratuitos sin gastar") else emptyList()
}

sealed interface Change {
    data object Ok : Change
    data class Blocked(val reason: String) : Change
}

object CreationRules {
    const val BASE_FREEBIES = 15
    const val MAX_FLAW_FREEBIES = 7
    const val ABILITY_CAP_WITHOUT_FREEBIES = 3

    val attributeBudget = mapOf(Priority.PRIMARY to 7, Priority.SECONDARY to 5, Priority.TERTIARY to 3)
    val abilityBudget = mapOf(Priority.PRIMARY to 13, Priority.SECONDARY to 9, Priority.TERTIARY to 5)
    const val DISCIPLINE_BUDGET = 3
    const val BACKGROUND_BUDGET = 5
    const val VIRTUE_BUDGET = 7

    object FreebieCost {
        const val ATTRIBUTE = 5
        const val ABILITY = 2
        const val DISCIPLINE = 7
        const val BACKGROUND = 1
        const val VIRTUE = 2
        const val HUMANITY = 1
        const val WILLPOWER = 1
    }

    fun summarize(c: Character): CreationSummary {
        val attrs = TraitGroup.entries.associateWith { g ->
            val spent = Attribute.entries.filter { it.group == g && !isLocked(c, it) }.sumOf { c.attr(it) - 1 }
            Pool(attributeBudget.getValue(c.creation.attributePriority.getValue(g)), spent)
        }
        val abils = AbilityGroup.entries.associateWith { g ->
            val spent = Ability.entries.filter { it.group == g }.sumOf { minOf(c.abil(it), ABILITY_CAP_WITHOUT_FREEBIES) }
            Pool(abilityBudget.getValue(c.creation.abilityPriority.getValue(g)), spent)
        }
        val aboveCap = Ability.entries.sumOf { (c.abil(it) - ABILITY_CAP_WITHOUT_FREEBIES).coerceAtLeast(0) }
        val inClan = c.disciplines.filterKeys { c.clan.isClanDiscipline(it) }.values.sum()
        val outClan = c.disciplines.filterKeys { !c.clan.isClanDiscipline(it) }.values.sum()
        val disc = Pool(DISCIPLINE_BUDGET, inClan)
        val bgs = Pool(BACKGROUND_BUDGET, c.backgrounds.values.sum())
        val virt = Pool(VIRTUE_BUDGET, Virtue.entries.sumOf { c.virtue(it) - 1 })
        val baseHumanity = c.virtue(Virtue.CONSCIENCE) + c.virtue(Virtue.SELF_CONTROL)
        val extraHumanity = ((c.humanity ?: baseHumanity) - baseHumanity).coerceAtLeast(0)
        val extraWill = ((c.willpowerMax ?: c.virtue(Virtue.COURAGE)) - c.virtue(Virtue.COURAGE)).coerceAtLeast(0)

        val flawPoints = c.meritsFlaws.filter { it.isFlaw }.sumOf { it.points }.coerceAtMost(MAX_FLAW_FREEBIES)
        val meritPoints = c.meritsFlaws.filter { !it.isFlaw }.sumOf { it.points }
        val total = BASE_FREEBIES + c.creation.bonusFreebies + flawPoints

        val spent = attrs.values.sumOf { it.overflow } * FreebieCost.ATTRIBUTE +
            (abils.values.sumOf { it.overflow } + aboveCap) * FreebieCost.ABILITY +
            (disc.overflow + outClan) * FreebieCost.DISCIPLINE +
            bgs.overflow * FreebieCost.BACKGROUND +
            virt.overflow * FreebieCost.VIRTUE +
            extraHumanity * FreebieCost.HUMANITY +
            extraWill * FreebieCost.WILLPOWER +
            meritPoints

        return CreationSummary(attrs, abils, aboveCap, disc, outClan, bgs, virt, extraHumanity, extraWill, total, spent)
    }

    fun value(c: Character, t: Trait): Int = when (t) {
        is Trait.Attr -> c.attr(t.a)
        is Trait.Abil -> c.abil(t.a)
        is Trait.Disc -> c.disc(t.d)
        is Trait.Bg -> c.bg(t.b)
        is Trait.Virt -> c.virtue(t.v)
        Trait.Humanity -> c.effectiveHumanity
        Trait.Willpower -> c.effectiveWillpowerMax
    }

    /** Nosferatu have Appearance 0 and can never raise it. */
    fun isLocked(c: Character, a: Attribute) = c.clan == Clan.NOSFERATU && a == Attribute.APPEARANCE

    /** Applies clan side effects (Nosferatu Appearance) after a clan change. */
    fun withClan(c: Character, clan: Clan): Character {
        val next = c.copy(clan = clan)
        return when {
            clan == Clan.NOSFERATU -> next.copy(attributes = next.attributes + (Attribute.APPEARANCE to 0))
            c.clan == Clan.NOSFERATU -> next.copy(attributes = next.attributes + (Attribute.APPEARANCE to 1))
            else -> next
        }
    }

    private fun minimum(t: Trait): Int = when (t) {
        is Trait.Attr, is Trait.Virt -> 1
        else -> 0
    }

    private fun maximum(c: Character, t: Trait): Int = when (t) {
        is Trait.Bg, is Trait.Virt -> 5
        Trait.Humanity, Trait.Willpower -> 10
        else -> Generation.of(c.generation).maxTrait.coerceAtMost(5)
    }

    /** Returns the sheet with [t] set to [newValue], keeping derived values consistent. */
    fun set(c: Character, t: Trait, newValue: Int): Character = when (t) {
        is Trait.Attr -> c.copy(attributes = c.attributes + (t.a to newValue))
        is Trait.Abil -> c.copy(abilities = (c.abilities + (t.a to newValue)).filterValues { it > 0 })
        is Trait.Disc -> c.copy(disciplines = (c.disciplines + (t.d to newValue)).filterValues { it > 0 })
        is Trait.Bg -> c.copy(backgrounds = (c.backgrounds + (t.b to newValue)).filterValues { it > 0 })
        is Trait.Virt -> {
            // Humanity/Willpower keep their *extra* dots when virtues move, so freebies never leak.
            val s = summarize(c)
            val next = c.copy(virtues = c.virtues + (t.v to newValue))
            val base = next.virtue(Virtue.CONSCIENCE) + next.virtue(Virtue.SELF_CONTROL)
            next.copy(
                humanity = if (c.humanity == null) null else base + s.extraHumanity,
                willpowerMax = if (c.willpowerMax == null) null else next.virtue(Virtue.COURAGE) + s.extraWillpower,
            )
        }
        Trait.Humanity -> c.copy(humanity = newValue)
        Trait.Willpower -> c.copy(willpowerMax = newValue)
    }

    /** Checks a +1/-1 during creation. The whole sheet is re-derived, so any order of edits is safe. */
    fun canChange(c: Character, t: Trait, delta: Int): Change {
        if (c.creation.finalized) return Change.Blocked("La ficha está finalizada: usá experiencia")
        if (t is Trait.Attr && isLocked(c, t.a)) return Change.Blocked("Los Nosferatu tienen Apariencia 0")
        val current = value(c, t)
        val target = current + delta
        if (target < minimum(t)) return Change.Blocked("No puede bajar de ${minimum(t)}")
        if (t == Trait.Humanity && target < c.virtue(Virtue.CONSCIENCE) + c.virtue(Virtue.SELF_CONTROL))
            return Change.Blocked("La Humanidad no puede ser menor que Conciencia + Autocontrol")
        if (t == Trait.Willpower && target < c.virtue(Virtue.COURAGE))
            return Change.Blocked("La Fuerza de Voluntad no puede ser menor que Coraje")
        if (target > maximum(c, t)) return Change.Blocked("Máximo ${maximum(c, t)}")
        if (delta < 0) return Change.Ok
        val after = summarize(set(c, t, target))
        if (after.freebiesRemaining < 0) return Change.Blocked("No te alcanzan los gratuitos")
        return Change.Ok
    }

    fun change(c: Character, t: Trait, delta: Int): Character =
        if (canChange(c, t, delta) == Change.Ok) set(c, t, value(c, t) + delta) else c

    /** Swapping priorities just swaps budgets; dots stay where they are. */
    fun setAttributePriority(c: Character, group: TraitGroup, p: Priority): Character {
        val old = c.creation.attributePriority.getValue(group)
        val other = c.creation.attributePriority.entries.first { it.value == p }.key
        val map = c.creation.attributePriority + (group to p) + (other to old)
        return c.copy(creation = c.creation.copy(attributePriority = map))
    }

    fun setAbilityPriority(c: Character, group: AbilityGroup, p: Priority): Character {
        val old = c.creation.abilityPriority.getValue(group)
        val other = c.creation.abilityPriority.entries.first { it.value == p }.key
        val map = c.creation.abilityPriority + (group to p) + (other to old)
        return c.copy(creation = c.creation.copy(abilityPriority = map))
    }

    /** Freezes derived values and fills the blood pool. */
    fun finalize(c: Character): Character {
        val s = summarize(c)
        require(s.blockers.isEmpty()) { s.blockers.joinToString() }
        val wp = c.effectiveWillpowerMax
        return c.copy(
            humanity = c.effectiveHumanity,
            willpowerMax = wp,
            willpowerCurrent = wp,
            bloodCurrent = Generation.of(c.generation).bloodPool,
            creation = c.creation.copy(finalized = true),
        )
    }

    /** Wipes all dots but keeps identity (name, clan, concept, avatar). */
    fun reset(c: Character): Character = withClan(
        Character(
            name = c.name, player = c.player, concept = c.concept, nature = c.nature, demeanor = c.demeanor,
            sire = c.sire, kind = c.kind, avatarUrl = c.avatarUrl, clan = Clan.BRUJAH,
        ),
        c.clan,
    )
}
