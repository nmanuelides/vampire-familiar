package com.vampirefamiliar.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CharacterKind { PLAYER, NPC, ENEMY }

@Serializable
enum class Priority { PRIMARY, SECONDARY, TERTIARY }

@Serializable
data class MeritFlaw(val name: String, val points: Int, val isFlaw: Boolean, val note: String = "")

/** Temporary +N to a Physical Attribute from blood (lasts the scene). */
@Serializable
data class BloodBoost(val attribute: Attribute, val amount: Int)

@Serializable
data class CreationInfo(
    val attributePriority: Map<TraitGroup, Priority> = mapOf(
        TraitGroup.PHYSICAL to Priority.PRIMARY,
        TraitGroup.SOCIAL to Priority.SECONDARY,
        TraitGroup.MENTAL to Priority.TERTIARY,
    ),
    val abilityPriority: Map<AbilityGroup, Priority> = mapOf(
        AbilityGroup.TALENTS to Priority.PRIMARY,
        AbilityGroup.SKILLS to Priority.SECONDARY,
        AbilityGroup.KNOWLEDGES to Priority.TERTIARY,
    ),
    /** Freebies the master grants on top of the standard 15. */
    val bonusFreebies: Int = 0,
    val finalized: Boolean = false,
)

/** Per-turn combat flags; reset by the turn tracker, the master can override. */
@Serializable
data class TurnState(
    val actionsLocked: Boolean = false,
    val lockReason: String = "",
    val bloodSpentThisTurn: Int = 0,
    val willpowerSpentThisTurn: Boolean = false,
    val healedThisTurn: Boolean = false,
    val movedMeters: Double = 0.0,
    /** Extra actions this turn (Celerity). */
    val extraActions: Int = 0,
)

@Serializable
data class Character(
    val schemaVersion: Int = 1,
    val name: String = "",
    val player: String = "",
    val concept: String = "",
    val nature: String = "",
    val demeanor: String = "",
    val sire: String = "",
    val clan: Clan = Clan.BRUJAH,
    val kind: CharacterKind = CharacterKind.PLAYER,
    val avatarUrl: String? = null,
    val attributes: Map<Attribute, Int> = Attribute.entries.associateWith { 1 },
    val abilities: Map<Ability, Int> = emptyMap(),
    val specialties: Map<String, String> = emptyMap(),
    val disciplines: Map<Discipline, Int> = emptyMap(),
    val backgrounds: Map<Background, Int> = emptyMap(),
    val virtues: Map<Virtue, Int> = Virtue.entries.associateWith { 1 },
    val meritsFlaws: List<MeritFlaw> = emptyList(),
    /** Null = derived (Conscience + Self-Control) until finalized. */
    val humanity: Int? = null,
    /** Null = derived (Courage) until finalized. */
    val willpowerMax: Int? = null,
    val willpowerCurrent: Int? = null,
    val bloodCurrent: Int = 10,
    /** Ordered most to least severe; size ≤ 7. */
    val damage: List<DamageType> = emptyList(),
    val boosts: List<BloodBoost> = emptyList(),
    val experienceTotal: Int = 0,
    val experienceSpent: Int = 0,
    val inventory: List<InventoryEntry> = emptyList(),
    val creation: CreationInfo = CreationInfo(),
    val turn: TurnState = TurnState(),
    val notes: String = "",
) {
    fun attr(a: Attribute) = attributes[a] ?: 1
    fun abil(a: Ability) = abilities[a] ?: 0
    fun disc(d: Discipline) = disciplines[d] ?: 0
    fun bg(b: Background) = backgrounds[b] ?: 0
    fun virtue(v: Virtue) = virtues[v] ?: 1

    val generation: Int get() = (13 - bg(Background.GENERATION)).coerceIn(4, 15)
    val effectiveHumanity: Int get() = humanity ?: (virtue(Virtue.CONSCIENCE) + virtue(Virtue.SELF_CONTROL))
    val effectiveWillpowerMax: Int get() = willpowerMax ?: virtue(Virtue.COURAGE)
    val effectiveWillpower: Int get() = (willpowerCurrent ?: effectiveWillpowerMax).coerceIn(0, effectiveWillpowerMax)

    /** Attribute including temporary blood boosts. */
    fun attrEffective(a: Attribute) = attr(a) + boosts.filter { it.attribute == a }.sumOf { it.amount }
    fun abilEffective(a: Ability) = abil(a)

    /** Weapons the character can attack with: carried weapons plus fists and bite. */
    val weapons: List<com.vampirefamiliar.core.rules.Weapon>
        get() = inventory.mapNotNull { it.item.asWeapon() } + listOf(
            com.vampirefamiliar.core.rules.Weapon.FISTS, com.vampirefamiliar.core.rules.Weapon.BITE,
        )

    val equippedWeapon: InventoryEntry? get() = inventory.firstOrNull { it.equipped && it.item.weapon != null }
    val equippedArmor: Armor? get() = inventory.firstOrNull { it.equipped && it.item.armor != null }?.item?.armor
}
