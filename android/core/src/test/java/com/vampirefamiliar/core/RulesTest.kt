package com.vampirefamiliar.core

import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.AbilityGroup
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Background
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.Priority
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.model.Virtue
import com.vampirefamiliar.core.rules.BloodResult
import com.vampirefamiliar.core.rules.BloodRules
import com.vampirefamiliar.core.rules.Change
import com.vampirefamiliar.core.rules.CombatRules
import com.vampirefamiliar.core.rules.CreationRules
import com.vampirefamiliar.core.rules.Dice
import com.vampirefamiliar.core.rules.Health
import com.vampirefamiliar.core.rules.HouseRules
import com.vampirefamiliar.core.rules.Movement
import com.vampirefamiliar.core.rules.Trait
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreationRulesTest {
    private fun raise(c: Character, t: Trait, times: Int) = (1..times).fold(c) { acc, _ -> CreationRules.change(acc, t, 1) }

    @Test fun priorityPointsAreFreeThenFreebiesKickIn() {
        var c = Character(clan = Clan.BRUJAH)
        c = raise(c, Trait.Attr(Attribute.STRENGTH), 4) // 4 of 7 physical
        c = raise(c, Trait.Attr(Attribute.DEXTERITY), 3) // 7 of 7
        assertEquals(15, CreationRules.summarize(c).freebiesRemaining)
        c = raise(c, Trait.Attr(Attribute.STAMINA), 1) // overflow → 5 freebies
        assertEquals(10, CreationRules.summarize(c).freebiesRemaining)
    }

    @Test fun swappingPrioritiesNeverLeaksPoints() {
        var c = Character()
        c = raise(c, Trait.Attr(Attribute.STRENGTH), 4)
        c = raise(c, Trait.Attr(Attribute.DEXTERITY), 3)
        c = CreationRules.setAttributePriority(c, TraitGroup.PHYSICAL, Priority.TERTIARY) // budget 3, spent 7
        val s = CreationRules.summarize(c)
        assertEquals(4, s.attributes.getValue(TraitGroup.PHYSICAL).overflow)
        assertEquals(15 - 20, s.freebiesRemaining)
        c = CreationRules.setAttributePriority(c, TraitGroup.PHYSICAL, Priority.PRIMARY)
        assertEquals(15, CreationRules.summarize(c).freebiesRemaining)
        assertEquals(Priority.TERTIARY, c.creation.attributePriority[TraitGroup.MENTAL])
    }

    @Test fun cannotSpendMoreFreebiesThanAvailable() {
        var c = Character()
        c = raise(c, Trait.Attr(Attribute.STRENGTH), 4)
        c = raise(c, Trait.Attr(Attribute.DEXTERITY), 3)
        c = raise(c, Trait.Attr(Attribute.STAMINA), 3) // 3 overflow = 15 freebies
        assertEquals(0, CreationRules.summarize(c).freebiesRemaining)
        assertTrue(CreationRules.canChange(c, Trait.Attr(Attribute.CHARISMA), 1) is Change.Ok) // social has budget
        assertTrue(CreationRules.canChange(c, Trait.Bg(Background.ALLIES), 1) is Change.Ok)
        c = raise(c, Trait.Abil(Ability.BRAWL), 3)
        assertTrue(CreationRules.canChange(c, Trait.Abil(Ability.BRAWL), 1) is Change.Blocked) // 4th dot needs freebies
    }

    @Test fun lowerThenRaiseInAnyOrderIsConsistent() {
        var c = Character()
        c = raise(c, Trait.Abil(Ability.BRAWL), 3)
        c = raise(c, Trait.Abil(Ability.DODGE), 3)
        c = CreationRules.change(c, Trait.Abil(Ability.BRAWL), -1)
        c = CreationRules.change(c, Trait.Abil(Ability.BRAWL), -1)
        c = raise(c, Trait.Abil(Ability.BRAWL), 2)
        assertEquals(6, CreationRules.summarize(c).abilities.getValue(AbilityGroup.TALENTS).spent)
        assertEquals(15, CreationRules.summarize(c).freebiesRemaining)
    }

    @Test fun outOfClanDisciplinesCostFreebies() {
        var c = Character(clan = Clan.BRUJAH)
        c = CreationRules.change(c, Trait.Disc(Discipline.AUSPEX), 1)
        assertEquals(8, CreationRules.summarize(c).freebiesRemaining)
        c = c.copy(clan = Clan.TOREADOR) // now in-clan
        assertEquals(15, CreationRules.summarize(c).freebiesRemaining)
    }

    @Test fun virtuesDriveHumanityAndWillpowerWithoutLeaks() {
        var c = Character()
        c = raise(c, Trait.Virt(Virtue.CONSCIENCE), 2)
        c = raise(c, Trait.Virt(Virtue.COURAGE), 3)
        assertEquals(4, c.effectiveHumanity)
        assertEquals(4, c.effectiveWillpowerMax)
        c = CreationRules.change(c, Trait.Humanity, 1)
        assertEquals(14, CreationRules.summarize(c).freebiesRemaining)
        c = raise(c, Trait.Virt(Virtue.SELF_CONTROL), 2)
        assertEquals(7, c.effectiveHumanity) // base 6 + 1 bought
        assertEquals(14, CreationRules.summarize(c).freebiesRemaining)
    }

    @Test fun generationBackgroundSetsGeneration() {
        val c = Character(backgrounds = mapOf(Background.GENERATION to 3))
        assertEquals(10, c.generation)
        assertEquals(13, BloodRules.maxPool(c))
    }

    @Test fun flawsGiveAtMostSevenFreebies() {
        val c = Character(meritsFlaws = listOf(
            com.vampirefamiliar.core.model.MeritFlaw("A", 5, true),
            com.vampirefamiliar.core.model.MeritFlaw("B", 5, true),
        ))
        assertEquals(22, CreationRules.summarize(c).freebiesTotal)
    }
}

class NosferatuAndXpTest {
    @Test fun nosferatuAppearanceIsZeroAndFree() {
        var c = CreationRules.withClan(Character(), Clan.NOSFERATU)
        assertEquals(0, c.attr(Attribute.APPEARANCE))
        assertEquals(0, CreationRules.summarize(c).attributes.getValue(TraitGroup.SOCIAL).spent)
        assertTrue(CreationRules.canChange(c, Trait.Attr(Attribute.APPEARANCE), 1) is Change.Blocked)
        c = CreationRules.withClan(c, Clan.BRUJAH)
        assertEquals(1, c.attr(Attribute.APPEARANCE))
    }

    @Test fun xpCostsFollowRevised() {
        val c = Character(clan = Clan.BRUJAH, experienceTotal = 20, abilities = mapOf(Ability.BRAWL to 2), disciplines = mapOf(Discipline.POTENCE to 1))
        assertEquals(4, com.vampirefamiliar.core.rules.XpRules.cost(c, Trait.Attr(Attribute.STRENGTH)))
        assertEquals(3, com.vampirefamiliar.core.rules.XpRules.cost(c, Trait.Abil(Ability.DODGE)))
        assertEquals(4, com.vampirefamiliar.core.rules.XpRules.cost(c, Trait.Abil(Ability.BRAWL)))
        assertEquals(5, com.vampirefamiliar.core.rules.XpRules.cost(c, Trait.Disc(Discipline.POTENCE)))
        assertEquals(10, com.vampirefamiliar.core.rules.XpRules.cost(c, Trait.Disc(Discipline.AUSPEX)))
        val bought = com.vampirefamiliar.core.rules.XpRules.buy(c, Trait.Abil(Ability.BRAWL))
        assertEquals(3, bought.abil(Ability.BRAWL))
        assertEquals(4, bought.experienceSpent)
    }
}

class HealthAndBloodTest {
    @Test fun damageSortsAndUpgradesWhenFull() {
        var d = Health.applyDamage(emptyList(), DamageType.BASHING, 2)
        d = Health.applyDamage(d, DamageType.LETHAL, 1)
        assertEquals(listOf(DamageType.LETHAL, DamageType.BASHING, DamageType.BASHING), d)
        d = Health.applyDamage(d, DamageType.BASHING, 5) // 8 total → one upgrade
        assertEquals(7, d.size)
        assertEquals(2, d.count { it == DamageType.LETHAL })
    }

    @Test fun combatHealingIsOneLevelAndLocksActions() {
        val c = Character(bloodCurrent = 10, damage = listOf(DamageType.LETHAL, DamageType.BASHING, DamageType.BASHING))
        val r = BloodRules.heal(c, 3, inCombat = true) as BloodResult.Ok
        assertEquals(2, r.character.damage.size)
        assertEquals(9, r.character.bloodCurrent)
        assertTrue(r.character.turn.actionsLocked)
        assertTrue(BloodRules.heal(r.character, 1, inCombat = true) is BloodResult.Denied)
    }

    @Test fun bloodPerTurnLimitedByGeneration() {
        val c = Character(bloodCurrent = 10, damage = List(3) { DamageType.LETHAL }) // 13th gen: 1/turn
        val r = BloodRules.heal(c, 3, inCombat = false) as BloodResult.Ok
        assertEquals(2, r.character.damage.size)
    }

    @Test fun boostCappedAtGenerationMax() {
        val c = Character(attributes = Attribute.entries.associateWith { 1 } + (Attribute.STRENGTH to 5))
        assertTrue(BloodRules.boost(c, Attribute.STRENGTH, 1) is BloodResult.Denied)
        assertFalse(BloodRules.boost(c, Attribute.CHARISMA, 1) is BloodResult.Ok)
        val r = BloodRules.boost(c, Attribute.DEXTERITY, 1) as BloodResult.Ok
        assertEquals(2, r.character.attrEffective(Attribute.DEXTERITY))
    }
}

class DiceAndCombatTest {
    @Test fun onesCancelAndBotch() {
        assertEquals(1, Dice.evaluate(listOf(7, 8, 1, 3), 6).successes)
        assertTrue(Dice.evaluate(listOf(1, 3, 4), 6).botch)
        assertEquals(3, Dice.evaluate(listOf(10, 7), 6, specialty = true).successes)
    }

    @Test fun movementUsesDexterity() {
        val c = Character(attributes = Attribute.entries.associateWith { 1 } + (Attribute.DEXTERITY to 3))
        val r = Movement.ranges(c)
        assertEquals(7.0, r.walk, 0.0)
        assertEquals(15.0, r.jog, 0.0)
        assertEquals(29.0, r.run, 0.0)
    }

    @Test fun vampiresHalveBashing() {
        val o = CombatRules.resolveDamage(5, 0, DamageType.BASHING, isVampire = true, rules = HouseRules())
        assertEquals(2, o.applied)
    }
}

class InventoryTest {
    private val pistol = com.vampirefamiliar.core.data.Arsenal.items.first { it.id == "arsenal-pistol-light" }
    private val sword = com.vampirefamiliar.core.data.Arsenal.items.first { it.id == "arsenal-sword" }
    private val axe = com.vampirefamiliar.core.data.Arsenal.items.first { it.id == "arsenal-axe" }
    private val vest = com.vampirefamiliar.core.data.Arsenal.items.first { it.id == "arsenal-armor-3" }
    private val riot = com.vampirefamiliar.core.data.Arsenal.items.first { it.id == "arsenal-armor-5" }

    @Test fun weaponsGetLoadedAndMaxTwoInHand() {
        var c = com.vampirefamiliar.core.rules.InventoryRules.add(Character(), pistol)
        c = com.vampirefamiliar.core.rules.InventoryRules.add(c, sword)
        c = com.vampirefamiliar.core.rules.InventoryRules.add(c, axe)
        assertEquals(17, c.inventory[0].ammo)
        c = com.vampirefamiliar.core.rules.InventoryRules.toggleEquip(c, 0).first
        c = com.vampirefamiliar.core.rules.InventoryRules.toggleEquip(c, 1).first
        val (same, error) = com.vampirefamiliar.core.rules.InventoryRules.toggleEquip(c, 2)
        assertTrue(error != null)
        assertEquals(c, same)
        c = com.vampirefamiliar.core.rules.InventoryRules.shoot(c, 0, 3)
        assertEquals(14, c.inventory[0].ammo)
        assertEquals(17, com.vampirefamiliar.core.rules.InventoryRules.reload(c, 0).inventory[0].ammo)
    }

    @Test fun oneArmorAtATimeAndItSoaksAndPenalizes() {
        var c = Character(attributes = Attribute.entries.associateWith { 2 })
        c = com.vampirefamiliar.core.rules.InventoryRules.add(c, vest)
        c = com.vampirefamiliar.core.rules.InventoryRules.add(c, riot)
        c = com.vampirefamiliar.core.rules.InventoryRules.toggleEquip(c, 0).first
        c = com.vampirefamiliar.core.rules.InventoryRules.toggleEquip(c, 1).first
        assertEquals(1, c.inventory.count { it.equipped })
        assertEquals(2 + 5, CombatRules.soakPool(c, DamageType.LETHAL))
        assertEquals(0, CombatRules.soakPool(c, DamageType.AGGRAVATED))
        assertEquals(0, CombatRules.dodgePool(c)) // Dex 2 + Dodge 0 - 3
    }

    @Test fun gearStacks() {
        val rope = com.vampirefamiliar.core.model.Item("rope", "Soga", com.vampirefamiliar.core.model.ItemCategory.GEAR)
        var c = com.vampirefamiliar.core.rules.InventoryRules.add(Character(), rope, 2)
        c = com.vampirefamiliar.core.rules.InventoryRules.add(c, rope, 3)
        assertEquals(1, c.inventory.size)
        assertEquals(5, c.inventory[0].quantity)
        assertEquals(4, com.vampirefamiliar.core.rules.InventoryRules.remove(c, 0, 1).inventory[0].quantity)
    }
}

class DisciplineTest {
    private val catalog = com.vampirefamiliar.core.data.DisciplineCatalog

    @Test fun powersUpToLevelAndScalingDisciplines() {
        assertEquals(3, catalog.powersFor(Discipline.CHIMERSTRY, 3).size)
        assertEquals(1, catalog.powersFor(Discipline.CELERITY, 3).size)
        assertTrue(catalog.powers.groupBy { it.discipline }.values.all { it.size == 5 })
    }

    @Test fun usingPowerPaysBloodWithinTurnLimitAndCelerityGrantsActions() {
        val c = Character(bloodCurrent = 5, disciplines = mapOf(Discipline.CELERITY to 2))
        val cel = catalog.scaling(Discipline.CELERITY, 2)!!
        val r = com.vampirefamiliar.core.rules.DisciplineRules.use(c, cel) as BloodResult.Ok
        assertEquals(4, r.character.bloodCurrent)
        assertEquals(2, r.character.turn.extraActions)
        // 13th gen: second blood this turn is refused
        assertTrue(com.vampirefamiliar.core.rules.DisciplineRules.use(r.character, cel) is BloodResult.Denied)
    }

    @Test fun lockedCharacterCannotUsePowers() {
        val c = Character(turn = com.vampirefamiliar.core.model.TurnState(actionsLocked = true, lockReason = "Curándose"))
        val p = catalog.powersFor(Discipline.DOMINATE, 1).first()
        assertTrue(com.vampirefamiliar.core.rules.DisciplineRules.use(c, p) is BloodResult.Denied)
    }

    @Test fun rollPoolUsesSheetAndWounds() {
        val c = Character(
            attributes = Attribute.entries.associateWith { 3 },
            abilities = mapOf(Ability.INTIMIDATION to 2),
            damage = List(4) { DamageType.LETHAL }, // Herido: -2
        )
        val mandato = catalog.powersFor(Discipline.DOMINATE, 1).first()
        assertEquals(3, mandato.roll!!.dice(c))
    }
}
