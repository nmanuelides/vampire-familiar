package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.data.Arsenal
import com.vampirefamiliar.core.data.Lore
import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.AbilityGroup
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Background
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.CharacterKind
import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.model.CreationInfo
import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.Item
import com.vampirefamiliar.core.model.ItemCategory
import com.vampirefamiliar.core.model.TraitGroup
import com.vampirefamiliar.core.model.Virtue
import kotlin.random.Random

/** Qué tan peligroso es: define generación, puntos, disciplinas y equipo. */
enum class EnemyPower(val label: String, val generation: Int, val attrPools: List<Int>, val abilPools: List<Int>, val abilCap: Int, val disciplineDots: Int, val extraVirtues: Int) {
    WEAK("Débil", 13, listOf(5, 3, 2), listOf(9, 5, 3), 3, 2, 4),
    NEONATE("Neonato", 12, listOf(7, 5, 3), listOf(13, 9, 5), 3, 3, 5),
    DANGEROUS("Peligroso", 10, listOf(9, 6, 4), listOf(17, 11, 7), 4, 6, 6),
    FEARSOME("Temible", 9, listOf(11, 7, 5), listOf(21, 14, 9), 5, 9, 7),
    ELDER("Antiguo", 8, listOf(13, 9, 6), listOf(25, 17, 11), 5, 13, 7),
}

/** Forma de pelear o de amenazar: decide en qué se reparten los puntos y con qué se arma. */
enum class EnemyRole(val label: String, val blurb: String, val primary: TraitGroup, val abilityPrimary: AbilityGroup) {
    BRUISER("Matón", "Cuerpo a cuerpo, aguanta castigo.", TraitGroup.PHYSICAL, AbilityGroup.TALENTS),
    SHOOTER("Tirador", "Armas de fuego y cobertura.", TraitGroup.PHYSICAL, AbilityGroup.SKILLS),
    STALKER("Acechador", "Sigilo, emboscadas y cuchillo.", TraitGroup.PHYSICAL, AbilityGroup.SKILLS),
    SCHEMER("Manipulador", "Domina, seduce y manda a otros.", TraitGroup.SOCIAL, AbilityGroup.TALENTS),
    OCCULTIST("Ocultista", "Poderes de sangre y saber prohibido.", TraitGroup.MENTAL, AbilityGroup.KNOWLEDGES),
}

enum class Sex(val label: String) { ANY("Al azar"), MALE("Hombre"), FEMALE("Mujer") }

data class EnemySpec(
    val clan: Clan? = null,
    val power: EnemyPower = EnemyPower.NEONATE,
    val role: EnemyRole? = null,
    val sex: Sex = Sex.ANY,
    val concept: String? = null,
)

/**
 * Genera vampiros enemigos con fichas coherentes con su clan: el clan fija qué grupo de atributos
 * va primero (o segundo si el rol elegido manda otro), qué roles le son naturales y qué disciplinas
 * de clan desarrolla según el rol. Los puntos salen de la misma escala que la creación (7/5/3,
 * 13/9/5…) agrandada con el poder, y nunca superan el máximo de la generación.
 */
object EnemyGenerator {

    private class ClanProfile(val groups: List<TraitGroup>, val roles: List<EnemyRole>, val favoredAttrs: List<Attribute>)

    private val profiles: Map<Clan, ClanProfile> = mapOf(
        Clan.BRUJAH to ClanProfile(listOf(TraitGroup.PHYSICAL, TraitGroup.SOCIAL, TraitGroup.MENTAL), listOf(EnemyRole.BRUISER, EnemyRole.BRUISER, EnemyRole.SHOOTER), listOf(Attribute.STRENGTH, Attribute.DEXTERITY)),
        Clan.GANGREL to ClanProfile(listOf(TraitGroup.PHYSICAL, TraitGroup.MENTAL, TraitGroup.SOCIAL), listOf(EnemyRole.BRUISER, EnemyRole.BRUISER, EnemyRole.STALKER), listOf(Attribute.STAMINA, Attribute.PERCEPTION)),
        Clan.ASSAMITE to ClanProfile(listOf(TraitGroup.PHYSICAL, TraitGroup.MENTAL, TraitGroup.SOCIAL), listOf(EnemyRole.STALKER, EnemyRole.STALKER, EnemyRole.SHOOTER), listOf(Attribute.DEXTERITY, Attribute.WITS)),
        Clan.NOSFERATU to ClanProfile(listOf(TraitGroup.PHYSICAL, TraitGroup.MENTAL, TraitGroup.SOCIAL), listOf(EnemyRole.STALKER, EnemyRole.BRUISER), listOf(Attribute.STRENGTH, Attribute.PERCEPTION)),
        Clan.TZIMISCE to ClanProfile(listOf(TraitGroup.MENTAL, TraitGroup.PHYSICAL, TraitGroup.SOCIAL), listOf(EnemyRole.BRUISER, EnemyRole.OCCULTIST), listOf(Attribute.INTELLIGENCE, Attribute.STAMINA)),
        Clan.VENTRUE to ClanProfile(listOf(TraitGroup.SOCIAL, TraitGroup.MENTAL, TraitGroup.PHYSICAL), listOf(EnemyRole.SCHEMER, EnemyRole.SCHEMER, EnemyRole.SHOOTER), listOf(Attribute.CHARISMA, Attribute.MANIPULATION)),
        Clan.TOREADOR to ClanProfile(listOf(TraitGroup.SOCIAL, TraitGroup.PHYSICAL, TraitGroup.MENTAL), listOf(EnemyRole.SCHEMER, EnemyRole.SHOOTER), listOf(Attribute.APPEARANCE, Attribute.DEXTERITY)),
        Clan.TREMERE to ClanProfile(listOf(TraitGroup.MENTAL, TraitGroup.SOCIAL, TraitGroup.PHYSICAL), listOf(EnemyRole.OCCULTIST, EnemyRole.OCCULTIST, EnemyRole.SCHEMER), listOf(Attribute.INTELLIGENCE, Attribute.WITS)),
        Clan.MALKAVIAN to ClanProfile(listOf(TraitGroup.MENTAL, TraitGroup.SOCIAL, TraitGroup.PHYSICAL), listOf(EnemyRole.SCHEMER, EnemyRole.STALKER, EnemyRole.OCCULTIST), listOf(Attribute.PERCEPTION, Attribute.WITS)),
        Clan.LASOMBRA to ClanProfile(listOf(TraitGroup.SOCIAL, TraitGroup.PHYSICAL, TraitGroup.MENTAL), listOf(EnemyRole.SCHEMER, EnemyRole.BRUISER, EnemyRole.OCCULTIST), listOf(Attribute.MANIPULATION, Attribute.STRENGTH)),
        Clan.GIOVANNI to ClanProfile(listOf(TraitGroup.MENTAL, TraitGroup.SOCIAL, TraitGroup.PHYSICAL), listOf(EnemyRole.OCCULTIST, EnemyRole.SHOOTER, EnemyRole.SCHEMER), listOf(Attribute.INTELLIGENCE, Attribute.MANIPULATION)),
        Clan.FOLLOWERS_OF_SET to ClanProfile(listOf(TraitGroup.SOCIAL, TraitGroup.MENTAL, TraitGroup.PHYSICAL), listOf(EnemyRole.SCHEMER, EnemyRole.STALKER), listOf(Attribute.MANIPULATION, Attribute.APPEARANCE)),
        Clan.RAVNOS to ClanProfile(listOf(TraitGroup.SOCIAL, TraitGroup.MENTAL, TraitGroup.PHYSICAL), listOf(EnemyRole.STALKER, EnemyRole.SCHEMER), listOf(Attribute.MANIPULATION, Attribute.WITS)),
        Clan.CAITIFF to ClanProfile(listOf(TraitGroup.PHYSICAL, TraitGroup.SOCIAL, TraitGroup.MENTAL), listOf(EnemyRole.BRUISER, EnemyRole.SHOOTER, EnemyRole.STALKER), listOf(Attribute.DEXTERITY, Attribute.WITS)),
    )

    /** Peso de cada atributo dentro de su grupo según el rol. */
    private val attrWeights: Map<EnemyRole, Map<Attribute, Int>> = mapOf(
        EnemyRole.BRUISER to mapOf(Attribute.STRENGTH to 5, Attribute.DEXTERITY to 3, Attribute.STAMINA to 4, Attribute.WITS to 3, Attribute.PERCEPTION to 2, Attribute.MANIPULATION to 1, Attribute.CHARISMA to 2),
        EnemyRole.SHOOTER to mapOf(Attribute.DEXTERITY to 5, Attribute.STAMINA to 3, Attribute.STRENGTH to 2, Attribute.PERCEPTION to 4, Attribute.WITS to 4),
        EnemyRole.STALKER to mapOf(Attribute.DEXTERITY to 5, Attribute.STAMINA to 2, Attribute.STRENGTH to 3, Attribute.PERCEPTION to 4, Attribute.WITS to 4, Attribute.MANIPULATION to 2),
        EnemyRole.SCHEMER to mapOf(Attribute.CHARISMA to 4, Attribute.MANIPULATION to 5, Attribute.APPEARANCE to 3, Attribute.WITS to 4, Attribute.INTELLIGENCE to 3, Attribute.DEXTERITY to 3),
        EnemyRole.OCCULTIST to mapOf(Attribute.INTELLIGENCE to 5, Attribute.WITS to 4, Attribute.PERCEPTION to 4, Attribute.MANIPULATION to 3, Attribute.STAMINA to 3),
    )

    private val abilWeights: Map<EnemyRole, Map<Ability, Int>> = mapOf(
        EnemyRole.BRUISER to mapOf(Ability.BRAWL to 8, Ability.MELEE to 6, Ability.ATHLETICS to 5, Ability.DODGE to 5, Ability.INTIMIDATION to 6, Ability.ALERTNESS to 4, Ability.STREETWISE to 3, Ability.DRIVE to 2, Ability.SURVIVAL to 2),
        EnemyRole.SHOOTER to mapOf(Ability.FIREARMS to 9, Ability.DODGE to 5, Ability.ALERTNESS to 6, Ability.DRIVE to 4, Ability.STEALTH to 3, Ability.STREETWISE to 3, Ability.BRAWL to 3, Ability.ATHLETICS to 3, Ability.SECURITY to 2),
        EnemyRole.STALKER to mapOf(Ability.STEALTH to 9, Ability.MELEE to 6, Ability.DODGE to 5, Ability.ALERTNESS to 6, Ability.ATHLETICS to 4, Ability.SECURITY to 4, Ability.SUBTERFUGE to 3, Ability.FIREARMS to 3, Ability.STREETWISE to 3, Ability.INVESTIGATION to 2),
        EnemyRole.SCHEMER to mapOf(Ability.SUBTERFUGE to 8, Ability.LEADERSHIP to 6, Ability.ETIQUETTE to 6, Ability.INTIMIDATION to 4, Ability.EMPATHY to 4, Ability.EXPRESSION to 3, Ability.POLITICS to 6, Ability.FINANCE to 3, Ability.LAW to 3, Ability.FIREARMS to 3, Ability.DODGE to 3, Ability.ALERTNESS to 3),
        EnemyRole.OCCULTIST to mapOf(Ability.OCCULT to 9, Ability.ACADEMICS to 6, Ability.INVESTIGATION to 5, Ability.LINGUISTICS to 4, Ability.ALERTNESS to 4, Ability.SCIENCE to 3, Ability.MEDICINE to 3, Ability.SUBTERFUGE to 3, Ability.DODGE to 3, Ability.MELEE to 2),
    )

    private val discWeights: Map<EnemyRole, Map<Discipline, Int>> = mapOf(
        EnemyRole.BRUISER to mapOf(Discipline.POTENCE to 6, Discipline.CELERITY to 5, Discipline.FORTITUDE to 6, Discipline.PROTEAN to 6, Discipline.VICISSITUDE to 5, Discipline.ANIMALISM to 2, Discipline.OBTENEBRATION to 3),
        EnemyRole.SHOOTER to mapOf(Discipline.CELERITY to 7, Discipline.AUSPEX to 5, Discipline.FORTITUDE to 5, Discipline.POTENCE to 2),
        EnemyRole.STALKER to mapOf(Discipline.OBFUSCATE to 8, Discipline.CELERITY to 6, Discipline.QUIETUS to 6, Discipline.OBTENEBRATION to 4, Discipline.CHIMERSTRY to 4, Discipline.PROTEAN to 3, Discipline.POTENCE to 3),
        EnemyRole.SCHEMER to mapOf(Discipline.DOMINATE to 8, Discipline.PRESENCE to 8, Discipline.DEMENTATION to 6, Discipline.CHIMERSTRY to 5, Discipline.SERPENTIS to 4, Discipline.OBTENEBRATION to 4, Discipline.AUSPEX to 3),
        EnemyRole.OCCULTIST to mapOf(Discipline.THAUMATURGY to 9, Discipline.NECROMANCY to 9, Discipline.AUSPEX to 5, Discipline.OBTENEBRATION to 5, Discipline.DEMENTATION to 4, Discipline.VICISSITUDE to 4, Discipline.DOMINATE to 3),
    )

    /** Los Caitiff no tienen disciplinas de clan: aprenden las más comunes. */
    private val caitiffPool = listOf(Discipline.CELERITY, Discipline.POTENCE, Discipline.FORTITUDE, Discipline.OBFUSCATE, Discipline.PRESENCE, Discipline.AUSPEX)

    private val maleNames = listOf("Adrián", "Bastian", "Cassius", "Dante", "Elías", "Fabrizio", "Gideon", "Héctor", "Iván", "Joaquín", "Klaus", "Lucien", "Marcus", "Nikolai", "Octavio", "Pietro", "Rafael", "Silas", "Tobías", "Valentín", "Viktor", "Xavier", "Zacarías", "Ezequiel", "Damián", "Lorenzo", "Matías", "Sebastián")
    private val femaleNames = listOf("Alma", "Beatriz", "Camila", "Dahlia", "Elena", "Fiorella", "Greta", "Helena", "Irina", "Julieta", "Katarina", "Lilith", "Magdalena", "Nadia", "Ofelia", "Petra", "Renata", "Selene", "Tatiana", "Valeria", "Ximena", "Yara", "Zoe", "Morgana", "Ludmila", "Antonia", "Bianca", "Carmilla")
    private val surnames = listOf("Vargas", "Moreau", "Albescu", "Del Valle", "Kovač", "Montalbán", "Sforza", "Weiss", "Navarro", "Duarte", "Belmonte", "Lazar", "Ferreyra", "Orsini", "Castell", "Ravel", "Soler", "Varga", "Kessler", "Aranda", "Cruz", "Blackwood", "Marchetti", "Ibarra")
    /** Apodos (masculino, femenino). */
    private val epithets: Map<EnemyRole, List<Pair<String, String>>> = mapOf(
        EnemyRole.BRUISER to listOf("el Carnicero" to "la Carnicera", "la Bestia" to "la Bestia", "Puño de Hierro" to "Puño de Hierro", "Rompehuesos" to "Rompehuesos"),
        EnemyRole.SHOOTER to listOf("el Tirador" to "la Tiradora", "Ojo de Halcón" to "Ojo de Halcón", "Gatillo" to "Gatillo"),
        EnemyRole.STALKER to listOf("la Sombra" to "la Sombra", "el Silencioso" to "la Silenciosa", "Medianoche" to "Medianoche"),
        EnemyRole.SCHEMER to listOf("el Embajador" to "la Embajadora", "Lengua de Plata" to "Lengua de Plata", "el Rey" to "la Reina"),
        EnemyRole.OCCULTIST to listOf("el Hechicero" to "la Bruja", "el Sabio" to "la Sabia", "Ceniza" to "Ceniza"),
    )

    fun profileRoles(clan: Clan): List<EnemyRole> = profiles.getValue(clan).roles.distinct()

    fun generate(spec: EnemySpec, random: Random = Random.Default): Character {
        val clan = spec.clan ?: Clan.entries.filter { it != Clan.CAITIFF }.random(random)
        val profile = profiles.getValue(clan)
        val role = spec.role ?: profile.roles.random(random)
        val power = spec.power
        val gen = Generation.of(power.generation)
        val cap = minOf(5, gen.maxTrait)
        val female = when (spec.sex) {
            Sex.MALE -> false
            Sex.FEMALE -> true
            Sex.ANY -> random.nextBoolean()
        }

        // Atributos: el rol elige el grupo principal, pero el preferido del clan nunca queda último.
        val order = groupOrder(profile.groups, role.primary)
        val attributes = Attribute.entries.associateWith { 1 }.toMutableMap()
        order.forEachIndexed { i, group ->
            val pool = power.attrPools[i]
            val members = Attribute.entries.filter { it.group == group && !(clan == Clan.NOSFERATU && it == Attribute.APPEARANCE) }
            spend(pool, members, attributes, cap, random) { a ->
                (attrWeights.getValue(role)[a] ?: 1) + if (a in profile.favoredAttrs) 3 else 0
            }
        }
        if (clan == Clan.NOSFERATU) attributes[Attribute.APPEARANCE] = 0

        // Habilidades: núcleo del rol con mucho peso; algo de Alerta/Esquivar para todos.
        val abilityOrder = abilityGroupOrder(role.abilityPrimary)
        val abilities = mutableMapOf<Ability, Int>()
        abilityOrder.forEachIndexed { i, group ->
            spend(power.abilPools[i], Ability.entries.filter { it.group == group }, abilities, power.abilCap, random) { a ->
                abilWeights.getValue(role)[a] ?: 1
            }
        }

        // Disciplinas de clan según el rol; los más poderosos suman físicas fuera de clan.
        val inClan = if (clan == Clan.CAITIFF) caitiffPool.shuffled(random).take(3) else clan.disciplines
        val disciplines = mutableMapOf<Discipline, Int>()
        val outOfClan = when (power) {
            EnemyPower.FEARSOME -> 1
            EnemyPower.ELDER -> 3
            else -> 0
        }
        spend(power.disciplineDots - outOfClan, inClan, disciplines, cap, random) { d ->
            (discWeights.getValue(role)[d] ?: 1) + 1
        }
        if (outOfClan > 0) {
            val physical = listOf(Discipline.CELERITY, Discipline.FORTITUDE, Discipline.POTENCE).filter { it !in inClan }
            if (physical.isNotEmpty()) spend(outOfClan, physical, disciplines, cap, random) { d -> discWeights.getValue(role)[d] ?: 1 }
        }

        // Virtudes: los enemigos tienden a poca Conciencia; el rol inclina Coraje o Autocontrol.
        val virtues = Virtue.entries.associateWith { 1 }.toMutableMap()
        spend(power.extraVirtues, Virtue.entries, virtues, 5, random) { v ->
            when (v) {
                Virtue.CONSCIENCE -> 1
                Virtue.COURAGE -> if (role == EnemyRole.BRUISER || role == EnemyRole.SHOOTER) 5 else 3
                Virtue.SELF_CONTROL -> if (role == EnemyRole.SCHEMER || role == EnemyRole.OCCULTIST) 5 else 3
            }
        }
        val humanity = (virtues.getValue(Virtue.CONSCIENCE) + virtues.getValue(Virtue.SELF_CONTROL) - power.ordinal).coerceIn(2, 7)
        val willpower = (virtues.getValue(Virtue.COURAGE) + power.ordinal).coerceIn(2, 10)

        val backgrounds = buildMap {
            put(Background.GENERATION, 13 - power.generation)
            if (role == EnemyRole.SCHEMER) put(Background.INFLUENCE, (1 + power.ordinal).coerceAtMost(5))
            if (power.ordinal >= 2) put(Background.RETAINERS, power.ordinal - 1)
            put(Background.RESOURCES, (1 + power.ordinal / 2).coerceAtMost(5))
        }.filterValues { it > 0 }

        val name = buildString {
            append((if (female) femaleNames else maleNames).random(random))
            append(' ')
            if (random.nextInt(3) == 0) append(epithets.getValue(role).random(random).let { if (female) it.second else it.first })
            else append(surnames.random(random))
        }

        var c = Character(
            name = name,
            concept = spec.concept ?: "${role.label} ${clan.label}",
            nature = Lore.archetypes.random(random),
            demeanor = Lore.archetypes.random(random),
            clan = clan,
            kind = CharacterKind.ENEMY,
            attributes = attributes,
            abilities = abilities.filterValues { it > 0 },
            disciplines = disciplines.filterValues { it > 0 },
            backgrounds = backgrounds,
            virtues = virtues,
            humanity = humanity,
            willpowerMax = willpower,
            willpowerCurrent = willpower,
            bloodCurrent = gen.bloodPool,
            creation = CreationInfo(finalized = true),
            notes = "Generado: ${power.label}, ${role.label.lowercase()}. ${role.blurb}",
        )
        equipment(role, power, c, random).forEach { item -> c = InventoryRules.add(c, item) }
        // Equipa el arma principal, la secundaria y la armadura.
        c.inventory.indices.filter { c.inventory[it].item.category == ItemCategory.WEAPON }.take(2).forEach { c = InventoryRules.toggleEquip(c, it).first }
        c.inventory.indices.firstOrNull { c.inventory[it].item.armor != null }?.let { c = InventoryRules.toggleEquip(c, it).first }
        return c
    }

    /** Garras de Protean 2: Fuerza +1, agravado. */
    val FERAL_CLAWS = Item(
        "feral-claws", "Garras salvajes", ItemCategory.WEAPON,
        "Protean 2: las uñas se vuelven garras. Daño agravado.",
        weapon = Weapon("feral-claws", "Garras salvajes", WeaponKind.BRAWL, 1, DamageType.AGGRAVATED),
    )

    private fun equipment(role: EnemyRole, power: EnemyPower, c: Character, random: Random): List<Item> {
        fun item(id: String) = Arsenal.items.first { it.id == "arsenal-$id" }
        val p = power.ordinal
        val list = mutableListOf<Item>()
        if (c.disc(Discipline.PROTEAN) >= 2) list += FERAL_CLAWS
        when (role) {
            EnemyRole.BRUISER -> {
                if (FERAL_CLAWS !in list) list += item(listOf("club", "knife", "axe", "sword", "axe")[p])
                if (p >= 2 && random.nextBoolean()) list += item("shotgun")
            }
            EnemyRole.SHOOTER -> {
                list += item(listOf("pistol-light", "pistol-heavy", "smg-large", "assault-rifle", "assault-rifle")[p])
                if (p >= 1) list += item(listOf("revolver-light", "knife", "pistol-heavy", "shotgun-semi", "shotgun-semi")[p])
            }
            EnemyRole.STALKER -> {
                list += item(if (p >= 3) "sword" else "knife")
                if (p >= 1) list += item(if (p >= 3) "crossbow" else "pistol-light")
            }
            EnemyRole.SCHEMER -> if (p >= 1) list += item(if (p >= 3) "pistol-heavy" else "pistol-light")
            EnemyRole.OCCULTIST -> list += item(if (p >= 2) "sword" else "knife")
        }
        val armor = when (role) {
            EnemyRole.BRUISER, EnemyRole.SHOOTER -> listOf(0, 1, 2, 3, 3)[p]
            EnemyRole.STALKER -> listOf(0, 1, 1, 2, 2)[p]
            else -> if (p >= 2) 1 else 0
        }
        if (armor > 0) list += item("armor-$armor")
        return list
    }

    /** Orden de grupos: el del rol primero; el preferido del clan, a lo sumo segundo. */
    private fun groupOrder(clanOrder: List<TraitGroup>, rolePrimary: TraitGroup): List<TraitGroup> {
        val clanTop = clanOrder.first()
        return if (rolePrimary == clanTop) clanOrder
        else listOf(rolePrimary, clanTop) + clanOrder.filter { it != rolePrimary && it != clanTop }
    }

    private fun abilityGroupOrder(primary: AbilityGroup): List<AbilityGroup> = when (primary) {
        AbilityGroup.TALENTS -> listOf(AbilityGroup.TALENTS, AbilityGroup.SKILLS, AbilityGroup.KNOWLEDGES)
        AbilityGroup.SKILLS -> listOf(AbilityGroup.SKILLS, AbilityGroup.TALENTS, AbilityGroup.KNOWLEDGES)
        AbilityGroup.KNOWLEDGES -> listOf(AbilityGroup.KNOWLEDGES, AbilityGroup.TALENTS, AbilityGroup.SKILLS)
    }

    /** Reparte [points] de a uno entre [options], al azar con [weight], sin pasar de [cap]. */
    private fun <T> spend(points: Int, options: List<T>, into: MutableMap<T, Int>, cap: Int, random: Random, weight: (T) -> Int) {
        repeat(points) {
            val open = options.filter { (into[it] ?: 0) < cap }
            if (open.isEmpty()) return
            // Rendimientos decrecientes: cada punto ya puesto baja un poco el peso, así no se concentra todo en uno.
            val weights = open.map { o -> (weight(o) * 4 - (into[o] ?: 0)).coerceAtLeast(1) }
            var roll = random.nextInt(weights.sum())
            val pick = open[weights.indexOfFirst { w -> roll -= w; roll < 0 }]
            into[pick] = (into[pick] ?: 0) + 1
        }
    }
}
