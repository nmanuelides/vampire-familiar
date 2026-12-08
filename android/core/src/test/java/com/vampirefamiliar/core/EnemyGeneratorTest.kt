package com.vampirefamiliar.core

import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.rules.EnemyGenerator
import com.vampirefamiliar.core.rules.EnemyPower
import com.vampirefamiliar.core.rules.EnemyRole
import com.vampirefamiliar.core.rules.EnemySpec
import com.vampirefamiliar.core.rules.Generation
import com.vampirefamiliar.core.model.Character
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EnemyGeneratorTest {
    private fun Character.group(g: TraitGroup) = Attribute.entries.filter { it.group == g }.sumOf { attr(it) }

    private fun many(spec: EnemySpec, n: Int = 200) = (0 until n).map { EnemyGenerator.generate(spec, Random(it)) }

    @Test
    fun brujahAreNeverMentallyFocusedWithWeakPhysicals() {
        EnemyPower.entries.forEach { power ->
            many(EnemySpec(clan = Clan.BRUJAH, power = power)).forEach { c ->
                assertTrue("${c.name}: ${c.attributes}", c.group(TraitGroup.PHYSICAL) > c.group(TraitGroup.MENTAL))
            }
        }
    }

    @Test
    fun clanFavoredGroupIsAtLeastSecondEvenWithAnOddRole() {
        // Brujah ocultista: mentales primero, pero físicos por encima de sociales.
        many(EnemySpec(clan = Clan.BRUJAH, role = EnemyRole.OCCULTIST, power = EnemyPower.DANGEROUS)).forEach { c ->
            assertTrue(c.group(TraitGroup.MENTAL) >= c.group(TraitGroup.PHYSICAL))
            assertTrue(c.group(TraitGroup.PHYSICAL) > c.group(TraitGroup.SOCIAL))
        }
        // Ventrue: aun como guardaespaldas tirador, lo social nunca queda último.
        many(EnemySpec(clan = Clan.VENTRUE, power = EnemyPower.NEONATE)).forEach { c ->
            assertTrue(c.group(TraitGroup.SOCIAL) > c.group(TraitGroup.MENTAL))
        }
        many(EnemySpec(clan = Clan.VENTRUE, role = EnemyRole.SCHEMER, power = EnemyPower.NEONATE)).forEach { c ->
            assertTrue(c.group(TraitGroup.SOCIAL) > c.group(TraitGroup.PHYSICAL))
        }
    }

    @Test
    fun traitsRespectGenerationAndPowerCaps() {
        Clan.entries.forEach { clan ->
            EnemyPower.entries.forEach { power ->
                many(EnemySpec(clan = clan, power = power), 40).forEach { c ->
                    val max = minOf(5, Generation.of(power.generation).maxTrait)
                    assertEquals(power.generation, c.generation)
                    assertTrue(c.attributes.values.all { it <= max })
                    assertTrue(c.abilities.values.all { it <= power.abilCap })
                    assertTrue(c.disciplines.values.all { it in 1..max })
                    assertEquals(Generation.of(c.generation).bloodPool, c.bloodCurrent)
                    assertEquals(CharacterKind.ENEMY, c.kind)
                    assertTrue(c.creation.finalized)
                }
            }
        }
    }

    @Test
    fun youngEnemiesOnlyUseClanDisciplines() {
        Clan.entries.filter { it != Clan.CAITIFF }.forEach { clan ->
            many(EnemySpec(clan = clan, power = EnemyPower.DANGEROUS), 40).forEach { c ->
                assertTrue("$clan ${c.disciplines}", c.disciplines.keys.all { it in clan.disciplines })
                assertEquals(EnemyPower.DANGEROUS.disciplineDots, c.disciplines.values.sum())
            }
        }
    }

    @Test
    fun attributePointsMatchThePowerPools() {
        many(EnemySpec(clan = Clan.TOREADOR, power = EnemyPower.NEONATE)).forEach { c ->
            assertEquals(9 + 15, c.attributes.values.sum())
        }
    }

    @Test
    fun nosferatuHaveNoAppearanceAndProteanGrantsClaws() {
        many(EnemySpec(clan = Clan.NOSFERATU)).forEach { assertEquals(0, it.attr(Attribute.APPEARANCE)) }
        many(EnemySpec(clan = Clan.GANGREL, role = EnemyRole.BRUISER, power = EnemyPower.FEARSOME)).forEach { c ->
            if (c.disc(Discipline.PROTEAN) >= 2) assertTrue(c.inventory.any { it.item.id == "feral-claws" })
        }
    }

    @Test
    fun shootersCarryAndEquipAGun() {
        many(EnemySpec(clan = Clan.VENTRUE, role = EnemyRole.SHOOTER, power = EnemyPower.DANGEROUS)).forEach { c ->
            assertTrue(c.equippedWeapon?.item?.weapon?.kind == com.vampirefamiliar.core.rules.WeaponKind.FIREARM)
            assertTrue(c.equippedArmor != null)
        }
    }
}
