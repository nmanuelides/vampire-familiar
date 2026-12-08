package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.Ability
import com.vampirefamiliar.core.model.Attribute
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Discipline
import com.vampirefamiliar.core.model.Virtue
import com.vampirefamiliar.core.rules.Health

/** One component of a dice pool. */
sealed interface PoolPart {
    val label: String
    fun dice(c: Character): Int

    data class Attr(val a: Attribute) : PoolPart {
        override val label get() = a.label
        override fun dice(c: Character) = c.attrEffective(a)
    }
    data class Abil(val a: Ability) : PoolPart {
        override val label get() = a.label
        override fun dice(c: Character) = c.abilEffective(a)
    }
    data class Virt(val v: Virtue) : PoolPart {
        override val label get() = v.label
        override fun dice(c: Character) = c.virtue(v)
    }
    data object Willpower : PoolPart {
        override val label get() = "Fuerza de Voluntad"
        override fun dice(c: Character) = c.effectiveWillpowerMax
    }
}

/** A roll as the books state it: pool + difficulty (fixed or described, e.g. "FV del objetivo"). */
data class RollSpec(val parts: List<PoolPart>, val difficulty: Int?, val difficultyNote: String? = null) {
    val label get() = parts.joinToString(" + ") { it.label }

    /** Pool with wound penalty applied (Willpower/virtue rolls ignore wounds). */
    fun dice(c: Character): Int {
        val raw = parts.sumOf { it.dice(c) }
        val wounds = if (parts.any { it is PoolPart.Willpower || it is PoolPart.Virt }) 0 else Health.dicePenalty(c.damage)
        return (raw + wounds).coerceAtLeast(0)
    }

    val difficultyText get() = difficulty?.toString() ?: difficultyNote ?: "6"
}

data class DisciplinePower(
    val discipline: Discipline,
    val level: Int,
    val name: String,
    val description: String,
    val roll: RollSpec? = null,
    val blood: Int = 0,
    val willpower: Int = 0,
    /** Shown in the radial as "Usar" even without cost (e.g. toggles). */
    val activatable: Boolean = blood > 0 || willpower > 0,
)

private fun r(vararg parts: PoolPart, dif: Int? = null, note: String? = null) = RollSpec(parts.toList(), dif, note)
private fun a(x: Attribute) = PoolPart.Attr(x)
private fun s(x: Ability) = PoolPart.Abil(x)
private fun v(x: Virtue) = PoolPart.Virt(x)
private val WP = PoolPart.Willpower

/** Revised powers, summarized in our own words. */
object DisciplineCatalog {
    private fun p(d: Discipline, l: Int, n: String, desc: String, roll: RollSpec? = null, blood: Int = 0, wp: Int = 0) =
        DisciplinePower(d, l, n, desc, roll, blood, wp)

    /** Passive / scaling disciplines: one entry describing what N dots do. */
    fun scaling(d: Discipline, dots: Int): DisciplinePower? = when (d) {
        Discipline.CELERITY -> DisciplinePower(
            d, dots, "Celeridad $dots",
            "Velocidad sobrenatural. Gastando 1 de sangre, este turno ganás $dots acción(es) extra completas " +
                "(moverse, atacar, etc.), sin penalización por acciones múltiples.",
            blood = 1,
        )
        Discipline.FORTITUDE -> DisciplinePower(
            d, dots, "Fortaleza $dots",
            "Resistencia antinatural. Suma $dots dado(s) a toda tirada de absorción y permite absorber daño agravado " +
                "(fuego, sol, garras) solo con estos dados. Siempre activa.",
        )
        Discipline.POTENCE -> DisciplinePower(
            d, dots, "Potencia $dots",
            "Fuerza imposible. Suma $dots éxito(s) automático(s) a toda tirada de Fuerza, incluido el daño cuerpo a cuerpo " +
                "y los saltos o levantamientos. Siempre activa.",
        )
        else -> null
    }

    val powers: List<DisciplinePower> = listOf(
        // Animalism
        p(Discipline.ANIMALISM, 1, "Susurros Bestiales", "Hablar con un animal mirándolo a los ojos y darle órdenes simples.",
            r(a(Attribute.MANIPULATION), s(Ability.ANIMAL_KEN), dif = 6)),
        p(Discipline.ANIMALISM, 2, "La Llamada", "Un aullido o grito que convoca a los animales de un tipo que estén cerca.",
            r(a(Attribute.CHARISMA), s(Ability.SURVIVAL), dif = 6)),
        p(Discipline.ANIMALISM, 3, "Apaciguar a la Bestia", "Calma (o aterra) la Bestia interior de un mortal o vástago, apagando su voluntad o su frenesí.",
            r(a(Attribute.MANIPULATION), s(Ability.INTIMIDATION), dif = 7)),
        p(Discipline.ANIMALISM, 4, "Comunión de Espíritus", "Proyectar la mente dentro de un animal y controlar su cuerpo.",
            r(a(Attribute.CHARISMA), s(Ability.ANIMAL_KEN), dif = 8)),
        p(Discipline.ANIMALISM, 5, "Liberar a la Bestia", "Pasa tu frenesí a otra criatura cercana, librándote de él.",
            r(a(Attribute.MANIPULATION), v(Virtue.SELF_CONTROL), dif = 6), wp = 1),
        // Auspex
        p(Discipline.AUSPEX, 1, "Sentidos Agudizados", "Todos los sentidos se agudizan muy por encima de lo humano. Las luces o ruidos fuertes pueden aturdir.",
            null),
        p(Discipline.AUSPEX, 2, "Percepción del Aura", "Ver el aura del objetivo: emociones, si es vástago, diablerista o ghoul.",
            r(a(Attribute.PERCEPTION), s(Ability.EMPATHY), dif = 8)),
        p(Discipline.AUSPEX, 3, "El Toque del Espíritu", "Tocar un objeto para leer impresiones de quien lo usó y qué pasó con él.",
            r(a(Attribute.PERCEPTION), s(Ability.EMPATHY), note = "según antigüedad")),
        p(Discipline.AUSPEX, 4, "Telepatía", "Leer pensamientos superficiales o enviar los tuyos. Contra vástagos cuesta 1 FV.",
            r(a(Attribute.INTELLIGENCE), s(Ability.SUBTERFUGE), note = "FV del objetivo")),
        p(Discipline.AUSPEX, 5, "Proyección Psíquica", "El espíritu abandona el cuerpo y viaja por el plano astral.",
            r(a(Attribute.PERCEPTION), s(Ability.OCCULT), note = "según distancia"), wp = 1),
        // Chimerstry
        p(Discipline.CHIMERSTRY, 1, "Ignis Fatuus", "Una ilusión estática de un solo sentido (una imagen, un sonido, un olor).", wp = 1),
        p(Discipline.CHIMERSTRY, 2, "Fata Morgana", "Ilusión estática que engaña a todos los sentidos.", wp = 1),
        p(Discipline.CHIMERSTRY, 3, "Aparición", "Da movimiento a una ilusión ya creada.", blood = 1),
        p(Discipline.CHIMERSTRY, 4, "Permanencia", "La ilusión persiste aunque el vampiro no la vea.", blood = 1),
        p(Discipline.CHIMERSTRY, 5, "Realidad Horrible", "Una ilusión que la víctima cree real: puede herirla e incluso matarla.",
            r(a(Attribute.MANIPULATION), s(Ability.SUBTERFUGE), note = "Percepción + Autocontrol del objetivo"), wp = 2),
        // Dementation
        p(Discipline.DEMENTATION, 1, "Pasión", "Exalta o apaga las emociones del objetivo hasta el extremo.",
            r(a(Attribute.CHARISMA), s(Ability.EMPATHY), note = "Humanidad del objetivo")),
        p(Discipline.DEMENTATION, 2, "El Acecho de lo Fantasmal", "La víctima percibe sonidos y visiones inquietantes que nadie más nota.",
            r(a(Attribute.MANIPULATION), s(Ability.SUBTERFUGE), note = "Percepción + Autocontrol del objetivo"), blood = 1),
        p(Discipline.DEMENTATION, 3, "Ojos del Caos", "Descifrar los patrones ocultos en la mente de alguien o en el azar.",
            r(a(Attribute.PERCEPTION), s(Ability.OCCULT), note = "según complejidad")),
        p(Discipline.DEMENTATION, 4, "Voz de la Locura", "Tu voz desata el frenesí o el terror en quienes la oyen.",
            r(a(Attribute.MANIPULATION), s(Ability.EMPATHY), dif = 7), blood = 1),
        p(Discipline.DEMENTATION, 5, "Demencia Total", "Hunde al objetivo en una locura total durante noches.",
            r(a(Attribute.MANIPULATION), s(Ability.INTIMIDATION), note = "FV del objetivo"), blood = 1),
        // Dominate
        p(Discipline.DOMINATE, 1, "Mandato", "Una orden de una palabra que el objetivo obedece de inmediato. Requiere contacto visual.",
            r(a(Attribute.MANIPULATION), s(Ability.INTIMIDATION), note = "FV del objetivo")),
        p(Discipline.DOMINATE, 2, "Mesmerismo", "Implantar una orden compleja o una sugestión que se cumple más tarde.",
            r(a(Attribute.MANIPULATION), s(Ability.LEADERSHIP), note = "FV del objetivo")),
        p(Discipline.DOMINATE, 3, "La Mente Olvidadiza", "Borrar o reescribir recuerdos del objetivo.",
            r(a(Attribute.WITS), s(Ability.SUBTERFUGE), note = "FV del objetivo")),
        p(Discipline.DOMINATE, 4, "Condicionamiento", "Volver a alguien un sirviente sumiso durante meses de sesiones.",
            r(a(Attribute.CHARISMA), s(Ability.LEADERSHIP), note = "FV del objetivo")),
        p(Discipline.DOMINATE, 5, "Posesión", "Tomar el cuerpo de un mortal; tu cuerpo queda en letargo.",
            r(a(Attribute.CHARISMA), s(Ability.INTIMIDATION), dif = 7)),
        // Necromancy (Sepulchre Path)
        p(Discipline.NECROMANCY, 1, "Penetrar el Velo", "Ver y oír a los fantasmas cercanos.",
            r(a(Attribute.PERCEPTION), s(Ability.ALERTNESS), dif = 7)),
        p(Discipline.NECROMANCY, 2, "Invocar al Alma", "Llamar a un fantasma concreto a tu presencia.",
            r(a(Attribute.PERCEPTION), s(Ability.OCCULT), dif = 7), blood = 1),
        p(Discipline.NECROMANCY, 3, "Compeler al Alma", "Obligar a un fantasma a obedecer, responder o irse.",
            r(a(Attribute.MANIPULATION), s(Ability.OCCULT), note = "FV del fantasma")),
        p(Discipline.NECROMANCY, 4, "Morada de los Muertos", "Encerrar un alma en un objeto o en un cuerpo.",
            r(a(Attribute.WITS), s(Ability.OCCULT), note = "FV del fantasma"), wp = 1),
        p(Discipline.NECROMANCY, 5, "Tormento", "Herir directamente a un fantasma desde el mundo físico.",
            r(a(Attribute.STAMINA), s(Ability.EMPATHY), note = "FV del fantasma")),
        // Obfuscate
        p(Discipline.OBFUSCATE, 1, "Capa de las Sombras", "Desaparecer de la vista mientras estés quieto y en penumbra.", null),
        p(Discipline.OBFUSCATE, 2, "Presencia Invisible", "Seguir oculto incluso moviéndote; nadie repara en vos.", null),
        p(Discipline.OBFUSCATE, 3, "Máscara de las Mil Caras", "Que los demás te vean como otra persona.",
            r(a(Attribute.MANIPULATION), s(Ability.PERFORMANCE), dif = 7)),
        p(Discipline.OBFUSCATE, 4, "Desvanecerse", "Esfumarte a la vista de todos, incluso en plena conversación.",
            r(a(Attribute.CHARISMA), s(Ability.STEALTH), note = "10 − Astucia del observador")),
        p(Discipline.OBFUSCATE, 5, "Ocultar a la Multitud", "Extender Ofuscación a acompañantes (uno por punto de Sigilo).", null),
        // Obtenebration
        p(Discipline.OBTENEBRATION, 1, "Juego de Sombras", "Manipular sombras: oscurecer, alargar, asfixiar con ellas.",
            r(a(Attribute.WITS), s(Ability.OCCULT), dif = 7), blood = 1),
        p(Discipline.OBTENEBRATION, 2, "Manto de la Noche", "Una nube de oscuridad sobrenatural que ciega y silencia.",
            r(a(Attribute.MANIPULATION), s(Ability.OCCULT), dif = 7)),
        p(Discipline.OBTENEBRATION, 3, "Brazos del Abismo", "Tentáculos de sombra que atrapan y aplastan. 1 sangre por brazo extra.",
            r(a(Attribute.MANIPULATION), s(Ability.OCCULT), dif = 7), blood = 1),
        p(Discipline.OBTENEBRATION, 4, "Metamorfosis Negra", "Te cubrís de sombra con tentáculos propios; aterrás y atacás mejor.",
            r(a(Attribute.MANIPULATION), v(Virtue.COURAGE), dif = 7), blood = 2),
        p(Discipline.OBTENEBRATION, 5, "Forma Tenebrosa", "Convertirte en sombra pura: inmune a lo físico, atravesás rendijas.", blood = 3),
        // Presence
        p(Discipline.PRESENCE, 1, "Fascinación", "Todos los presentes se sienten atraídos y favorables hacia vos.",
            r(a(Attribute.CHARISMA), s(Ability.PERFORMANCE), dif = 7)),
        p(Discipline.PRESENCE, 2, "Mirada Aterradora", "Revelar tu Bestia: el objetivo huye o se paraliza de terror.",
            r(a(Attribute.CHARISMA), s(Ability.INTIMIDATION), note = "Astucia + Coraje del objetivo")),
        p(Discipline.PRESENCE, 3, "Encantamiento", "El objetivo se vuelve devoto de vos durante un tiempo.",
            r(a(Attribute.APPEARANCE), s(Ability.EMPATHY), dif = 7), blood = 1),
        p(Discipline.PRESENCE, 4, "Convocatoria", "Llamar a alguien que conocés: vendrá hacia vos.",
            r(a(Attribute.CHARISMA), s(Ability.SUBTERFUGE), note = "5 o más"), blood = 1),
        p(Discipline.PRESENCE, 5, "Majestad", "Nadie se atreve a atacarte ni contradecirte sin superar una tirada de Coraje.", wp = 1),
        // Protean
        p(Discipline.PROTEAN, 1, "Ojos de la Bestia", "Ves perfectamente en la oscuridad total; tus ojos brillan rojos.", null),
        p(Discipline.PROTEAN, 2, "Garras de la Bestia", "Garras que causan Fuerza + 1 de daño agravado.", blood = 1),
        p(Discipline.PROTEAN, 3, "Fusión con la Tierra", "Hundirte en la tierra para descansar a salvo del sol.", blood = 1),
        p(Discipline.PROTEAN, 4, "Forma de la Bestia", "Transformarte en lobo o en murciélago.", blood = 1),
        p(Discipline.PROTEAN, 5, "Forma de Niebla", "Convertirte en niebla: inmune a lo físico, flotás y atravesás rendijas.", blood = 1),
        // Quietus
        p(Discipline.QUIETUS, 1, "Silencio de la Muerte", "Un área de silencio total a tu alrededor durante una hora.", blood = 1),
        p(Discipline.QUIETUS, 2, "Debilitar", "Con un toque, restás Resistencia al objetivo hasta la noche siguiente.",
            r(WP, dif = 7), blood = 1),
        p(Discipline.QUIETUS, 3, "Perturbar la Sangre", "Tocando al objetivo, su sangre hierve: pierde sangre o salud.",
            r(a(Attribute.STAMINA), s(Ability.MEDICINE), dif = 6), blood = 1),
        p(Discipline.QUIETUS, 4, "Toque de Baal", "Tu sangre en un arma la vuelve venenosa: el daño pasa a agravado.", blood = 1),
        p(Discipline.QUIETUS, 5, "Sabor de la Muerte", "Escupís sangre ácida: 2 dados de daño agravado por punto gastado.",
            r(a(Attribute.STAMINA), s(Ability.ATHLETICS), dif = 6), blood = 1),
        // Serpentis
        p(Discipline.SERPENTIS, 1, "Los Ojos de la Serpiente", "Tu mirada paraliza a los mortales que te miran a los ojos.", null),
        p(Discipline.SERPENTIS, 2, "La Lengua del Áspid", "Lengua bífida de casi un metro que causa daño agravado.", null),
        p(Discipline.SERPENTIS, 3, "La Piel de la Víbora", "Piel escamosa: absorbés agravado y te escurrís por cualquier hueco.", blood = 1, wp = 1),
        p(Discipline.SERPENTIS, 4, "La Forma de la Cobra", "Transformarte en una cobra negra gigante.", blood = 1),
        p(Discipline.SERPENTIS, 5, "El Corazón de las Tinieblas", "Arrancarte el corazón y esconderlo: nadie puede estacarte.", null),
        // Thaumaturgy (Path of Blood)
        p(Discipline.THAUMATURGY, 1, "Gusto por la Sangre", "Con probar sangre sabés generación, sangre restante y si es diablerista.",
            r(WP, dif = 4), blood = 1),
        p(Discipline.THAUMATURGY, 2, "Furia Sanguínea", "Obligar a otro vampiro a gastar sangre (o potenciarlo).",
            r(WP, dif = 6), blood = 1),
        p(Discipline.THAUMATURGY, 3, "Potencia de la Sangre", "Tu sangre se espesa: bajás temporalmente tu generación.",
            r(WP, dif = 8), blood = 1),
        p(Discipline.THAUMATURGY, 4, "Robo de Vitae", "La sangre del objetivo vuela por el aire hasta tu boca.",
            r(WP, dif = 7), blood = 1),
        p(Discipline.THAUMATURGY, 5, "Caldero de Sangre", "Hacés hervir la sangre del objetivo: daño agravado por éxito.",
            r(WP, note = "Resistencia + 3 del objetivo"), blood = 1),
        // Vicissitude
        p(Discipline.VICISSITUDE, 1, "Rostro Maleable", "Cambiar tu propio rostro y cuerpo (altura, voz, rasgos).",
            r(a(Attribute.INTELLIGENCE), s(Ability.MEDICINE), dif = 6), blood = 1),
        p(Discipline.VICISSITUDE, 2, "Moldear la Carne", "Esculpir la carne de otros: embellecer o deformar.",
            r(a(Attribute.DEXTERITY), s(Ability.MEDICINE), note = "según trabajo")),
        p(Discipline.VICISSITUDE, 3, "Moldear el Hueso", "Esculpir huesos: armas de hueso o heridas letales.",
            r(a(Attribute.STRENGTH), s(Ability.MEDICINE), dif = 7)),
        p(Discipline.VICISSITUDE, 4, "Forma Horrida", "Te transformás en un monstruo de casi tres metros (+3 Físicos).", blood = 2),
        p(Discipline.VICISSITUDE, 5, "Forma de Sangre", "Convertir parte o todo tu cuerpo en sangre.", null),
    )

    fun powersFor(d: Discipline, dots: Int): List<DisciplinePower> =
        if (d.hasLevelPowers) powers.filter { it.discipline == d && it.level <= dots }.sortedBy { it.level }
        else listOfNotNull(scaling(d, dots))

    init {
        // Keep the catalog honest: every level-power discipline has 5 powers.
        check(Discipline.entries.filter { it.hasLevelPowers }.all { d -> powers.count { it.discipline == d } == 5 })
    }
}
