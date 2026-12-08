package com.vampirefamiliar.core.model

import kotlinx.serialization.Serializable

enum class TraitGroup(val label: String) { PHYSICAL("Físicos"), SOCIAL("Sociales"), MENTAL("Mentales") }

enum class AbilityGroup(val label: String) { TALENTS("Talentos"), SKILLS("Técnicas"), KNOWLEDGES("Conocimientos") }

@Serializable
enum class Attribute(val label: String, val group: TraitGroup) {
    STRENGTH("Fuerza", TraitGroup.PHYSICAL),
    DEXTERITY("Destreza", TraitGroup.PHYSICAL),
    STAMINA("Resistencia", TraitGroup.PHYSICAL),
    CHARISMA("Carisma", TraitGroup.SOCIAL),
    MANIPULATION("Manipulación", TraitGroup.SOCIAL),
    APPEARANCE("Apariencia", TraitGroup.SOCIAL),
    PERCEPTION("Percepción", TraitGroup.MENTAL),
    INTELLIGENCE("Inteligencia", TraitGroup.MENTAL),
    WITS("Astucia", TraitGroup.MENTAL);

    val isPhysical get() = group == TraitGroup.PHYSICAL
}

@Serializable
enum class Ability(val label: String, val group: AbilityGroup) {
    ALERTNESS("Alerta", AbilityGroup.TALENTS),
    ATHLETICS("Atletismo", AbilityGroup.TALENTS),
    BRAWL("Pelea", AbilityGroup.TALENTS),
    DODGE("Esquivar", AbilityGroup.TALENTS),
    EMPATHY("Empatía", AbilityGroup.TALENTS),
    EXPRESSION("Expresión", AbilityGroup.TALENTS),
    INTIMIDATION("Intimidación", AbilityGroup.TALENTS),
    LEADERSHIP("Liderazgo", AbilityGroup.TALENTS),
    STREETWISE("Callejeo", AbilityGroup.TALENTS),
    SUBTERFUGE("Subterfugio", AbilityGroup.TALENTS),
    ANIMAL_KEN("Trato con Animales", AbilityGroup.SKILLS),
    CRAFTS("Pericias", AbilityGroup.SKILLS),
    DRIVE("Conducir", AbilityGroup.SKILLS),
    ETIQUETTE("Etiqueta", AbilityGroup.SKILLS),
    FIREARMS("Armas de Fuego", AbilityGroup.SKILLS),
    MELEE("Armas C.C.", AbilityGroup.SKILLS),
    PERFORMANCE("Interpretación", AbilityGroup.SKILLS),
    SECURITY("Seguridad", AbilityGroup.SKILLS),
    STEALTH("Sigilo", AbilityGroup.SKILLS),
    SURVIVAL("Supervivencia", AbilityGroup.SKILLS),
    ACADEMICS("Academicismo", AbilityGroup.KNOWLEDGES),
    COMPUTER("Informática", AbilityGroup.KNOWLEDGES),
    FINANCE("Finanzas", AbilityGroup.KNOWLEDGES),
    INVESTIGATION("Investigación", AbilityGroup.KNOWLEDGES),
    LAW("Leyes", AbilityGroup.KNOWLEDGES),
    LINGUISTICS("Lingüística", AbilityGroup.KNOWLEDGES),
    MEDICINE("Medicina", AbilityGroup.KNOWLEDGES),
    OCCULT("Ocultismo", AbilityGroup.KNOWLEDGES),
    POLITICS("Política", AbilityGroup.KNOWLEDGES),
    SCIENCE("Ciencias", AbilityGroup.KNOWLEDGES),
}

@Serializable
enum class Discipline(val label: String, val hasLevelPowers: Boolean) {
    ANIMALISM("Animalismo", true),
    AUSPEX("Auspex", true),
    CELERITY("Celeridad", false),
    CHIMERSTRY("Quimerismo", true),
    DEMENTATION("Dementación", true),
    DOMINATE("Dominación", true),
    FORTITUDE("Fortaleza", false),
    NECROMANCY("Nigromancia", true),
    OBFUSCATE("Ofuscación", true),
    OBTENEBRATION("Obtenebración", true),
    POTENCE("Potencia", false),
    PRESENCE("Presencia", true),
    PROTEAN("Protean", true),
    QUIETUS("Quietus", true),
    SERPENTIS("Serpentis", true),
    THAUMATURGY("Taumaturgia", true),
    VICISSITUDE("Vicisitud", true),
}

@Serializable
enum class Background(val label: String) {
    ALLIES("Aliados"), CONTACTS("Contactos"), FAME("Fama"), GENERATION("Generación"),
    HERD("Rebaño"), INFLUENCE("Influencia"), MENTOR("Mentor"), RESOURCES("Recursos"),
    RETAINERS("Criados"), STATUS("Estatus"),
}

@Serializable
enum class Virtue(val label: String) { CONSCIENCE("Conciencia"), SELF_CONTROL("Autocontrol"), COURAGE("Coraje") }

@Serializable
enum class Clan(val label: String, val disciplines: List<Discipline>) {
    ASSAMITE("Assamita", listOf(Discipline.CELERITY, Discipline.OBFUSCATE, Discipline.QUIETUS)),
    BRUJAH("Brujah", listOf(Discipline.CELERITY, Discipline.POTENCE, Discipline.PRESENCE)),
    FOLLOWERS_OF_SET("Seguidores de Set", listOf(Discipline.OBFUSCATE, Discipline.PRESENCE, Discipline.SERPENTIS)),
    GANGREL("Gangrel", listOf(Discipline.ANIMALISM, Discipline.FORTITUDE, Discipline.PROTEAN)),
    GIOVANNI("Giovanni", listOf(Discipline.DOMINATE, Discipline.NECROMANCY, Discipline.POTENCE)),
    LASOMBRA("Lasombra", listOf(Discipline.DOMINATE, Discipline.OBTENEBRATION, Discipline.POTENCE)),
    MALKAVIAN("Malkavian", listOf(Discipline.AUSPEX, Discipline.DEMENTATION, Discipline.OBFUSCATE)),
    NOSFERATU("Nosferatu", listOf(Discipline.ANIMALISM, Discipline.OBFUSCATE, Discipline.POTENCE)),
    RAVNOS("Ravnos", listOf(Discipline.ANIMALISM, Discipline.CHIMERSTRY, Discipline.FORTITUDE)),
    TOREADOR("Toreador", listOf(Discipline.AUSPEX, Discipline.CELERITY, Discipline.PRESENCE)),
    TREMERE("Tremere", listOf(Discipline.AUSPEX, Discipline.DOMINATE, Discipline.THAUMATURGY)),
    TZIMISCE("Tzimisce", listOf(Discipline.ANIMALISM, Discipline.AUSPEX, Discipline.VICISSITUDE)),
    VENTRUE("Ventrue", listOf(Discipline.DOMINATE, Discipline.FORTITUDE, Discipline.PRESENCE)),
    CAITIFF("Caitiff", emptyList());

    fun isClanDiscipline(d: Discipline) = this == CAITIFF || d in disciplines
}

@Serializable
enum class DamageType(val symbol: String, val label: String, val severity: Int) {
    BASHING("/", "Contundente", 1), LETHAL("X", "Letal", 2), AGGRAVATED("✱", "Agravado", 3)
}

enum class HealthLevel(val label: String, val penalty: Int) {
    BRUISED("Magullado", 0), HURT("Lastimado", -1), INJURED("Lesionado", -1), WOUNDED("Herido", -2),
    MAULED("Malherido", -2), CRIPPLED("Tullido", -5), INCAPACITATED("Incapacitado", 0),
}
