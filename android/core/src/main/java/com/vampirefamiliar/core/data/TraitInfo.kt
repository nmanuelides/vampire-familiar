package com.vampirefamiliar.core.data

/**
 * Qué significa cada rasgo y qué representa cada nivel (traído de la versión web).
 * Las claves son los nombres de los enums (STRENGTH, ANIMAL_KEN, POTENCE, ALLIES…) más
 * HUMANITY, WILLPOWER y los niveles de salud (BRUISED…).
 */
object TraitInfo {
    data class Info(val desc: String, val levels: List<String>)

    fun of(key: String): Info? = all[key]

    /** Descripción de un arquetipo de Naturaleza o Conducta. */
    fun archetype(name: String): String? = archetypes[name]

    private val all: Map<String, Info> = mapOf(
        "STRENGTH" to Info(
            "Tu capacidad física para levantar peso, golpear y causar daño.",
            listOf("1: Malo (Padeces debilidad).", "2: Normal (Levantas unos 50 kg).", "3: Bueno (Levantas unos 125 kg).", "4: Excepcional (Levantas unos 200 kg).", "5: Sobresaliente (Levantas unos 325 kg)."),
        ),
        "DEXTERITY" to Info(
            "Agilidad, velocidad y coordinación.",
            listOf("1: Malo (Torpe).", "2: Normal (No sueles tropezar).", "3: Bueno (Buena capacidad atlética).", "4: Excepcional (Acróbata).", "5: Sobresaliente (Movimientos líquidos e impecables)."),
        ),
        "STAMINA" to Info(
            "Salud general, aguante y recuperación.",
            listOf("1: Malo (Frágil).", "2: Normal (Estás en buena forma y puedes aguantar un par de puñetazos).", "3: Bueno (En muy buena forma física).", "4: Excepcional (Puedes correr una maratón y quizas ganarla).", "5: Sobresaliente (Tu constitucion es realmente hercúlea)."),
        ),
        "CHARISMA" to Info(
            "Tu encanto, magnetismo personal e influencia.",
            listOf("1: Malo (Desagradable, deja de meterte el dedo en la nariz).", "2: Normal (Sueles caer bien y tienes algunos amigos).", "3: Bueno (La gente confía en ti).", "4: Excepcional (Atraes a las masas, posees un gran magnetismo personal).", "5: Sobresaliente (Líder nato, culturas enteras podrian seguir tu luz)."),
        ),
        "MANIPULATION" to Info(
            "Tu capacidad para convencer o engañar a los demás.",
            listOf("1: Malo (Una persona de pocas e ineficaces palabras).", "2: Normal (A veces puedes salirte con la tuya, como todo el mundo).", "3: Bueno (Siempre consigues descuentos).", "4: Excepcional (Podrías ser político o líder de un culto).", "5: Sobresaliente (Dominas a voluntad a casi cualquiera)."),
        ),
        "APPEARANCE" to Info(
            "Atractivo físico y presencia visual.",
            listOf("1: Malo (Muy feo).", "2: Normal (Común).", "3: Bueno (Llamas la atención, los extraños te pagan bebidas en los bares).", "4: Excepcional (Eres lo suficientemente atractivo para ser modelo, la gente hace todo tipo de cosas por ti).", "5: Sobresaliente (Belleza sobrehumana, la gente se detiene a mirarte por la calle)."),
        ),
        "PERCEPTION" to Info(
            "Tu capacidad de observar y notar detalles del entorno.",
            listOf("1: Malo (Ignorante del entorno, no detectas ni las cosas mas evidentes).", "2: Normal (Ves lo obvio, lo sutil se te escapa).", "3: Bueno (Percibes ambientes, texturas y cambios minúsculos en tu entorno).", "4: Excepcional (Nada escapa a tus sentidos).", "5: Sobresaliente (Observas inmediatamente cosas casi imperceptibles para los sentidos humanos)."),
        ),
        "INTELLIGENCE" to Info(
            "Capacidad de razonamiento, memoria y aprendizaje.",
            listOf("1: Malo (Lento de entendederas).", "2: Normal (Coeficiente Intelectual normal).", "3: Bueno (Inteligente y ágil mentalmente).", "4: Excepcional (Eres brillante).", "5: Sobresaliente (Genio de clase mundial)."),
        ),
        "WITS" to Info(
            "Capacidad de reaccionar rápidamente ante situaciones imprevistas.",
            listOf("1: Malo (Te quedas en blanco a menudo).", "2: Normal (Reaccionas con normalidad).", "3: Bueno (Rápido y astuto).", "4: Excepcional (Siempre tienes una respuesta o plan B).", "5: Sobresaliente (Reacción casi instintiva e impecable)."),
        ),
        "ALERTNESS" to Info(
            "Tus sentidos básicos y percepción general del entorno.",
            listOf("1: Novato.", "2: Practicante.", "3: Competente.", "4: Experto.", "5: Maestro."),
        ),
        "ATHLETICS" to Info(
            "Capacidad atlética general, correr, saltar, nadar.",
            listOf("1: Activo.", "2: Deportista.", "3: Atleta profesional.", "4: Nivel Olímpico.", "5: Récord mundial."),
        ),
        "BRAWL" to Info(
            "Pelea sin armas, forcejeos y artes marciales.",
            listOf("1: Sabes dar un golpe.", "2: Matón.", "3: Luchador experimentado.", "4: Peleador experto.", "5: Campeón mundial."),
        ),
        "DODGE" to Info(
            "Tu capacidad para esquivar ataques o peligros.",
            listOf("1: Sabes agacharte.", "2: Rápido.", "3: Ágil.", "4: Difícil de tocar.", "5: Intocable."),
        ),
        "EMPATHY" to Info(
            "Comprender y relacionarte con los sentimientos de otros.",
            listOf("1: Entiendes emociones.", "2: Hombro para llorar.", "3: Psicólogo.", "4: Empatía profunda.", "5: Lector de almas."),
        ),
        "EXPRESSION" to Info(
            "Habilidad para expresar pensamientos de forma convincente.",
            listOf("1: Locuaz.", "2: Buen orador.", "3: Escritor competente.", "4: Autor de éxito.", "5: Visionario."),
        ),
        "INTIMIDATION" to Info(
            "Infundir miedo mediante amenazas o tu mera presencia.",
            listOf("1: Amenazante.", "2: Matón.", "3: Sargento instructor.", "4: Da miedo verte.", "5: Aterrador."),
        ),
        "LEADERSHIP" to Info(
            "Capacidad para dirigir e inspirar a grupos de personas.",
            listOf("1: Capitán de equipo.", "2: Delegado.", "3: Directivo.", "4: Gobernador.", "5: Dictador/Mesías."),
        ),
        "STREETWISE" to Info(
            "Conocer los bajos fondos y cómo desenvolverse en ellos.",
            listOf("1: Sabes dónde comprar.", "2: Tienes contactos.", "3: Miembro de banda.", "4: Jefe criminal.", "5: Rey de los bajos fondos."),
        ),
        "SUBTERFUGE" to Info(
            "Ocultar tus verdaderos motivos, mentir y manipular.",
            listOf("1: Mientes sin sonrojarte.", "2: Mentiroso habitual.", "3: Seductor.", "4: Espía.", "5: Engañas a los inmortales."),
        ),
        "ANIMAL_KEN" to Info(
            "Trato y domesticación de animales.",
            listOf("1: Te gustan.", "2: Paseador.", "3: Adiestrador.", "4: Encantador de bestias.", "5: Dominas a lo salvaje."),
        ),
        "CRAFTS" to Info(
            "Habilidad param crear o reparar obras de artesanía o mecánica.",
            listOf("1: Chapuzas.", "2: Arreglas averías.", "3: Mecánico/Artista.", "4: Profesional reconocido.", "5: Maestro artesano."),
        ),
        "DRIVE" to Info(
            "Manejo de vehículos terrestres en situaciones extremas.",
            listOf("1: Sabes conducir.", "2: Conductor hábil.", "3: Taxista.", "4: Piloto de carreras.", "5: Haces trucos imposibles."),
        ),
        "ETIQUETTE" to Info(
            "Conocimiento de las normas sociales y diplomacia vampírica.",
            listOf("1: Sabes qué cubierto usar.", "2: Diplomático.", "3: Miembro de la alta sociedad.", "4: Político consumado.", "5: Árbitro de la Corte."),
        ),
        "FIREARMS" to Info(
            "Uso, mantenimiento y reparación de armas de fuego.",
            listOf("1: Has disparado.", "2: Cazador.", "3: Policía.", "4: Francotirador.", "5: Maestro asesino."),
        ),
        "MELEE" to Info(
            "Combate con armas cuerpo a cuerpo (espadas, cuchillos).",
            listOf("1: Sabes apuñalar.", "2: Pandillero.", "3: Esgrimista.", "4: Guerrero letal.", "5: Semidiós de la espada."),
        ),
        "PERFORMANCE" to Info(
            "Habilidades artísticas de actuación, música o baile.",
            listOf("1: Canto de ducha.", "2: Actor aficionado.", "3: Profesional de club.", "4: Músico famoso.", "5: Ídolo de masas."),
        ),
        "SECURITY" to Info(
            "Forzar cerraduras, desactivar alarmas y eludir seguridad.",
            listOf("1: Quitar el pestillo.", "2: Ladrón de coches.", "3: Lanza cajas fuertes.", "4: Experto en sistemas.", "5: Irrompible."),
        ),
        "STEALTH" to Info(
            "Moverse en silencio y evitar ser detectado.",
            listOf("1: Caminas en silencio.", "2: Te escondes bien.", "3: Sombra.", "4: Ninja.", "5: Invisible."),
        ),
        "SURVIVAL" to Info(
            "Sobrevivir en entornos hostiles, rastrear y cazar.",
            listOf("1: Boy Scout.", "2: Acampador.", "3: Rastreador.", "4: Superviviente nato.", "5: Rey de la selva."),
        ),
        "ACADEMICS" to Info(
            "Conocimiento general en humanidades (historia, literatura).",
            listOf("1: Bachillerato.", "2: Universitario.", "3: Licenciado.", "4: Doctorado.", "5: Eminencia mundial."),
        ),
        "COMPUTER" to Info(
            "Programación, hackeo y sistemas informáticos.",
            listOf("1: Usuario.", "2: Informático.", "3: Programador jefe.", "4: Hacker de élite.", "5: Creas IA."),
        ),
        "FINANCE" to Info(
            "Manejo de dinero, inversiones y contabilidad.",
            listOf("1: Llevas las cuentas.", "2: Inversor local.", "3: Corredor de bolsa.", "4: Magnate.", "5: Mueves economías nacionales."),
        ),
        "INVESTIGATION" to Info(
            "Búsqueda de pistas, análisis forense y resolución.",
            listOf("1: Observador.", "2: Detective aficionado.", "3: Policía forense.", "4: Agente federal.", "5: Sherlock Holmes."),
        ),
        "LAW" to Info(
            "Leyes mortales, procedimientos judiciales y burocracia.",
            listOf("1: Estudiante de leyes.", "2: Pasante.", "3: Abogado.", "4: Fiscal o Juez.", "5: Redactas la Constitución."),
        ),
        "LINGUISTICS" to Info(
            "Comprensión de múltiples idiomas y lingüística.",
            listOf("1: Un idioma extra.", "2: Dos idiomas.", "3: Cuatro idiomas.", "4: Ocho idiomas.", "5: Dieciséis idiomas u oscuros."),
        ),
        "MEDICINE" to Info(
            "Conocimientos de anatomía y primeros auxilios.",
            listOf("1: Primeros auxilios.", "2: Paramédico.", "3: Médico general.", "4: Cirujano especialista.", "5: Milagros médicos."),
        ),
        "OCCULT" to Info(
            "Conocimiento sobre rituales, ocultismo y criaturas mágicas.",
            listOf("1: Lector esotérico.", "2: Teórico.", "3: Investigador nato.", "4: Adepto del misticismo.", "5: Maestro de lo invisible."),
        ),
        "POLITICS" to Info(
            "Conocimiento del tejemaneje del poder político.",
            listOf("1: Activista.", "2: Sindicalista.", "3: Político regional.", "4: Senador.", "5: Presidente."),
        ),
        "SCIENCE" to Info(
            "Química, física, biología y matemáticas.",
            listOf("1: Sabes fórmulas.", "2: Universitario.", "3: Científico investigador.", "4: Premio destacado.", "5: Premio Nobel."),
        ),
        "CONSCIENCE" to Info(
            "Discernir lo correcto de lo incorrecto y sentir remordimiento.",
            listOf("1: Inhumano.", "2: Normal.", "3: Moral.", "4: Ético.", "5: Intachable."),
        ),
        "SELF_CONTROL" to Info(
            "Resistir la Bestia, el Frenesí y tus oscuros instintos.",
            listOf("1: Inestable.", "2: Normal.", "3: Disciplinado.", "4: Férreo.", "5: Imperturbable."),
        ),
        "COURAGE" to Info(
            "Entereza frente al miedo, fuego, luz del sol y el Rötschreck.",
            listOf("1: Cobarde.", "2: Normal.", "3: Valiente.", "4: Intrépido.", "5: Heroico."),
        ),
        "HUMANITY" to Info(
            "Tu vínculo con la moralidad mortal y distancia de la Bestia.",
            listOf("1-3: Monstruo.", "4-6: Vampiro típico.", "7: Mortal normal.", "8-9: Humano ejemplar.", "10: Mártir / Santo."),
        ),
        "WILLPOWER" to Info(
            "Tu fuerza mental para superar obstáculos y forzar éxitos.",
            listOf("1-3: Débil.", "4-5: Normal.", "6-7: Fuerte.", "8-9: Voluntad de Hierro.", "10: Inquebrantable."),
        ),
        "ALLIES" to Info(
            "Confederados humanos, normalmente familiares o amigos.",
            listOf("1: Un aliado de influencia moderada.", "2: Dos aliados moderados o uno potente.", "3: Tres aliados, uno de ellos influyente en la ciudad.", "4: Cuatro aliados, uno de ellos muy influyente.", "5: Cinco aliados, uno de ellos extremadamente poderoso (ej: jefe de policía)."),
        ),
        "CONTACTS" to Info(
            "Personas de quienes sacar información y favores.",
            listOf("1: Un contacto importante y varios menores.", "2: Dos contactos importantes.", "3: Tres contactos importantes.", "4: Cuatro contactos importantes.", "5: Cinco contactos importantes con redes extensas."),
        ),
        "FAME" to Info(
            "Lo conocido que es el personaje entre la sociedad de los mortales.",
            listOf("1: Conocido por un grupo selecto (ej: subcultura local).", "2: Reconocido por gran parte de la ciudad (ej: locutor de radio).", "3: Famoso en todo el estado (ej: gobernador).", "4: Celebridad nacional (ej: estrella de cine).", "5: Icono mundial (ej: todo el mundo conoce tu nombre)."),
        ),
        "GENERATION" to Info(
            "Lo alejado que está el personaje de Caín.",
            listOf("1: 12ª Generación (11 sangre, 1/turno).", "2: 11ª Generación (12 sangre, 1/turno).", "3: 10ª Generación (13 sangre, 1/turno).", "4: 9ª Generación (14 sangre, 2/turno).", "5: 8ª Generación (15 sangre, 3/turno)."),
        ),
        "HERD" to Info(
            "Mortales dispuestos a darte de beber de forma segura.",
            listOf("1: 3 recipientes.", "2: 7 recipientes.", "3: 15 recipientes.", "4: 30 recipientes.", "5: 60 recipientes."),
        ),
        "INFLUENCE" to Info(
            "El poder político del personaje en la sociedad mortal.",
            listOf("1: Pequeño peso en un grupo local.", "2: Bien relacionado (ej: contactos en el ayuntamiento).", "3: Poder regional (ej: influyes en el alcalde).", "4: Gran poder personal (ej: controlas al gobernador).", "5: Poder inmenso (ej: puedes movilizar a la guardia nacional)."),
        ),
        "MENTOR" to Info(
            "El patrón vampírico que aconseja y apoya al personaje.",
            listOf("1: Un ancilla con poca influencia.", "2: Respetado (ej: un antiguo de la ciudad).", "3: Muy influyente (ej: miembro de la Primogenitura).", "4: Gran poder en la ciudad (ej: el Príncipe o un Obispo).", "5: Poder extraordinario (ej: un Justicar o un Inconnu)."),
        ),
        "RESOURCES" to Info(
            "Riqueza y posesiones mensuales del personaje.",
            listOf("1: Posesiones mínimas, $500/mes.", "2: Clase media, $1,200/mes.", "3: Comodidad, $3,000/mes.", "4: Rico, $10,000/mes.", "5: Millonario, $30,000/mes."),
        ),
        "RETAINERS" to Info(
            "Seguidores, guardias y sirvientes.",
            listOf("1: Un criado.", "2: Dos criados.", "3: Tres criados.", "4: Cuatro criados.", "5: Cinco criados."),
        ),
        "STATUS" to Info(
            "La condición del personaje en la sociedad vampírica.",
            listOf("1: Respetado, un neonato reconocido.", "2: Cargo menor (ej: Guardián del Elíseo).", "3: Cargo importante (ej: Alguacil).", "4: Muy respetado, Primogénito.", "5: Líder de la ciudad, Príncipe."),
        ),
        "HAVEN" to Info(
            "Un lugar donde esconderse, con acceso franco y seguro.",
            listOf("1: Pequeño estudio o sótano.", "2: Casa unifamiliar o apartamento de 3 habitaciones.", "3: Penthouse, mansión o finca privada.", "4: Recinto fortificado o mansión extensa.", "5: Palacio, castillo o complejo subterráneo masivo."),
        ),
        "ANIMALISM" to Info(
            "Comunicación y control sobre Bestias y la Bestia interior.",
            listOf("1: Susurros Salvajes (Hablar con animales y entender sus mentes) [Carisma + Trato con Animales, Dif 6]", "2: La Llamada (Convocar a todos los animales de una especie cercana) [Carisma + Supervivencia, Dif 6]", "3: Apaciguar a la Bestia (Calmar el frenesí o emociones fuertes en otros) [Manipulación + Trato con Animales, Dif 7]", "4: Comunión de Espíritus (Poseer el cuerpo de un animal cercano) [Manipulación + Trato con Animales, Dif 8]", "5: Extraer a la Bestia (Pasar tu propio frenesí a otro sujeto) [Manipulación + Autocontrol, Dif 8]"),
        ),
        "AUSPEX" to Info(
            "Sentidos sobrenaturales, lectura de auras y telepatía.",
            listOf("1: Sentidos Aguzados (Dobla el alcance de los sentidos y permite percibir detalles mínimos) [Percepción + Alerta, Dif variable]", "2: Percepción del Aura (Ve el estado emocional, naturaleza y humanidad del sujeto) [Percepción + Empatía, Dif 8]", "3: El Toque del Espíritu (Lee ecos de eventos pasados en objetos inanimados) [Percepción + Empatía, Dif 8]", "4: Telepatía (Lee pensamientos superficiales y proyecta mensajes mentales) [Inteligencia + Subterfugio vs FV]", "5: Proyección Astral (Viaje en forma de espíritu por el mundo físico) [Percepción + Alerta, Dif 7]"),
        ),
        "CELERITY" to Info(
            "Velocidad sobrenatural y acciones adicionales por turno.",
            listOf("Otorga 1 acción adicional por punto gastando 1 Punto de Sangre."),
        ),
        "CHIMERSTRY" to Info(
            "Creación de ilusiones y engaños sensoriales casi reales.",
            listOf("1: Fuego Fatuo (Crear ilusiones estáticas de un solo sentido) [Astucia + Subterfugio, Dif 5]", "2: Fata Morgana (Crear ilusiones complejas para todos los sentidos) [Astucia + Subterfugio, Dif 6]", "3: Aparición (Añadir movimiento y realismo a la ilusión) [Astucia + Subterfugio, Dif 7]", "4: Permanencia (La ilusión persiste aunque el vampiro no esté presente) [Inteligencia + Subterfugio, Dif 6]", "5: Horrenda Realidad (La ilusión es tan real que puede herir físicamente al sujeto) [Manipulación + Subterfugio vs FV]"),
        ),
        "DEMENTATION" to Info(
            "Infundir locura y demencia en las mentes ajenas.",
            listOf("1: Íncubo de Pasión (Amplificar una emoción existente en el objetivo) [Carisma + Empatía, Dif FV]", "2: Inquietar el Alma (Provocar visiones inquietantes y alucinaciones) [Manipulación + Intimidación, Dif Percepción + Autocontrol]", "3: Ojos del Caos (Percibir patrones ocultos, verdades y debilidades) [Percepción + Ocupación, Dif variable]", "4: Voz de la Locura (Inducir frenesí o locura colectiva en un grupo) [Manipulación + Empatía, Dif FV]", "5: Demencia Total (Provocar una locura permanente o trastorno grave) [Manipulación + Intimidación, Dif FV]"),
        ),
        "DOMINATE" to Info(
            "Control mental directo, lavado de cerebro y borrar memoria.",
            listOf("1: El Comando (Una orden simple de una sola palabra) [Manipulación + Intimidación, Dif FV]", "2: Mesmerismo (Hipnosis profunda con instrucciones complejas) [Manipulación + Liderazgo, Dif FV]", "3: La Mente Olvidadiza (Reescribir o borrar recuerdos del sujeto) [Manipulación + Subterfugio, Dif FV]", "4: Condicionamiento (Facilitar el control mental a largo plazo sobre el sujeto) [Carisma + Subterfugio vs FV]", "5: Posesión (Controlar totalmente el cuerpo de un mortal) [Carisma + Intimidación vs FV]"),
        ),
        "FORTITUDE" to Info(
            "Resistencia mística al daño extremo, el fuego y el sol.",
            listOf("Añade 1 dado por punto para absorber daño (incluyendo letal y agravado).", "Cada nivel de Fortaleza otorga un éxito automático para absorber daño."),
        ),
        "NECROMANCY" to Info(
            "El dominio esotérico de los muertos y espectros.",
            listOf("1: Visión del Sepulcro (Ver fantasmas) [Percepción + Ocupación]", "2: Ojos del Muerto (Ver la muerte) [Percepción + Ocupación]", "3: El Toque de Ultratumba (Tocar fantasmas) [Manipulación + Ocupación]", "4: Llamar al Espíritu (Invocar espectro) [Manipulación + Ocupación]", "5: Tormento (Castigar al espíritu) [Manipulación + Subterfugio]"),
        ),
        "OBFUSCATE" to Info(
            "Magia mental para esconderse, ser ignorado o cambiar de aspecto.",
            listOf("1: Capa de Sombras (Invisible mientras permanezcas inmóvil y en sombras) [Sin tirada]", "2: Presencia Invisible (Invisible mientras te mueves despacio) [Astucia + Sigilo, Dif 6]", "3: Máscara de las Mil Caras (Cambiar tu apariencia física y voz) [Manipulación + Actuación, Dif 7]", "4: Desvanecimiento (Desparecer en medio de una escena abierta) [Manipulación + Sigilo vs Percepción + Alerta]", "5: Cubrir a la Multitud (Extender el efecto de invisibilidad a otros) [Manipulación + Sigilo, Dif 7]"),
        ),
        "OBTENEBRATION" to Info(
            "Manipulación de las sombras, oscuridad y el Abismo.",
            listOf("1: Juego de Sombras (Manipular luz y sombras ambientales) [Manipulación + Ocupación]", "2: Mortaja de la Noche (Crear una nube de oscuridad total e impenetrable) [Manipulación + Ocupación]", "3: Brazos del Abismo (Invocar tentáculos físicos hechos de sombra) [Manipulación + Ocupación]", "4: Metamorfosis Oscura (El vampiro se envuelve en sombras fluidas protectoras) [Gasto 1 Sangre]", "5: Forma Tenebrosa (Convertirse en una masa de sombra intangible y fluida) [Gasto 1 Sangre]"),
        ),
        "POTENCE" to Info(
            "Fuerza sobrenatural masiva para dominar físicamente.",
            listOf("Añade 1 éxito automático en todas las tiradas de Fuerza por cada nivel."),
        ),
        "PRESENCE" to Info(
            "Manipulación emocional intensa, devoción o terror reverencial.",
            listOf("1: Fascinación (Atraer la atención y el encanto de los presentes) [Carisma + Actuación, Dif FV]", "2: Mirada Aterradora (Paralizar de miedo a un rival con la mirada) [Carisma + Intimidación, Dif FV]", "3: Encantamiento (Hacer que el objetivo sea un devoto seguidor emocional) [Manipulación + Empatía, Dif FV]", "4: Convocatoria (Llamar a alguien desde cualquier distancia para que acuda) [Carisma + Subterfugio, Dif FV]", "5: Majestad (Nadie puede atacarte o desacatarte ante tu presencia) [Carisma + Intimidación, Dif FV]"),
        ),
        "PROTEAN" to Info(
            "Cambio de forma fluído, garras letales y fundirse con la tierra.",
            listOf("1: Ojos de la Bestia (Ver en oscuridad total con ojos brillantes) [Sin tirada]", "2: Garras de la Bestia (Crear garras que infligen daño agravado) [Gasto 1 Sangre]", "3: Fusión con la Tierra (Dormir protegido bajo el suelo durante el día) [Gasto 1 Sangre]", "4: Forma de la Bestia (Transformarse en un lobo o murciélago veloz) [Gasto 1 Sangre]", "5: Forma de Niebla (Convertirse en una nube de niebla intangible) [Gasto 1 Sangre]"),
        ),
        "QUIETUS" to Info(
            "Magia de sangre asesina de los Assamitas, envenenar Vitae.",
            listOf("1: Silencio de Muerte (Crear un área de silencio absoluto a tu alrededor) [Sin tirada]", "2: Toque de Escorpión (Envenenar la sangre para debilitar atributos físicos) [FV, Dif variable]", "3: Llamada de Dagón (Causar daño interno masivo al explotar vasos sanguíneos) [FV, Dif variable]", "4: Caricia de Baal (Convertir la propia sangre en veneno letal para armas) [Gasto Sangre]", "5: Sabor de la Muerte (Escupir sangre ácida altamente corrosiva y letal) [Gasto Sangre]"),
        ),
        "SERPENTIS" to Info(
            "Corrupción corporal serpentina de los Seguidores de Set.",
            listOf("1: Ojos de la Serpiente (Paralizar a quien te mire directamente a los ojos) [Carisma + Intimidación, Dif FV]", "2: Lengua de la Serpiente (Lengua bífida larga que drena sangre y daña) [1 Sangre]", "3: Piel de la Serpiente (Piel escamosa resistente y huesos elásticos) [1 Sangre]", "4: Forma de la Serpiente (Transformarse en una cobra gigante y letal) [1 Sangre]", "5: Corazón de la Serpiente (Extraer el propio corazón para evitar la estaca) [Sin tirada]"),
        ),
        "THAUMATURGY" to Info(
            "Magia de sangre muy versátil de los Tremere. Magia pura.",
            listOf("Senda de la Sangre:", "1: Sabor de la Sangre (Conocer generación y salud del dueño de la sangre) [Percepción + Ocupación, Dif 7]", "2: Furia de la Sangre (Obligar al rival a gastar su sangre violentamente) [Astucia + Ocupación, Dif FV]", "3: Sangre de Potencia (Bajar tu propia generación temporalmente) [Manipulación + Ocupación, Dif 7]", "4: Robo de Vitae (Succionar sangre de una víctima a distancia) [Inteligencia + Ocupación, Dif Percepción + Esquiva]", "5: Caldero de Sangre (Hacer hervir la sangre en las venas del rival) [Manipulación + Ocupación, Dif FV]"),
        ),
        "VICISSITUDE" to Info(
            "Moldeo antinatural de hueso y carne, como arcilla roja.",
            listOf("1: Semblante Maleable (Cambiar rostro y voz de forma permanente) [Inteligencia + Medicina, Dif variable]", "2: Moldear Carne (Deformar carne y grasa propias o ajenas) [Destreza + Medicina, Dif variable]", "3: Moldear Hueso (Añadir púas, armadura ósea o deforma esqueletos) [Fuerza + Medicina, Dif variable]", "4: Forma Horrenda (Transformación en un monstruo de guerra de 4 brazos) [Gasto 2 Sangre]", "5: Forma Zulo (Convertirse en un gigante de pura destrucción y pesadilla) [Gasto 2 Sangre]"),
        ),
        "BRUISED" to Info(
            "Rasguños ligeros. Sin penalización a ninguna acción.",
            listOf(),
        ),
        "HURT" to Info(
            "Dolor leve. Pierdes 1 dado de tu reserva máxima.",
            listOf(),
        ),
        "INJURED" to Info(
            "Heridas moderadas. Pierdes 1 dado.",
            listOf(),
        ),
        "WOUNDED" to Info(
            "Heridas graves y dolorosas. Pierdes 2 dados.",
            listOf(),
        ),
        "MAULED" to Info(
            "Huesos rotos, músculos desgarrados. Pierdes 2 dados.",
            listOf(),
        ),
        "CRIPPLED" to Info(
            "Al borde de caer. Pierdes 5 dados, apenas te arrastras.",
            listOf(),
        ),
        "INCAPACITATED" to Info(
            "Inconsciente e inminente letargo. Ninguna acción posible.",
            listOf(),
        ),
    )

    private val archetypes: Map<String, String> = mapOf(
        "Ansioso de Emociones" to "lo que cuenta es el subidón.",
        "Arquitecto" to "construyes un mañana mejor.",
        "Autócrata" to "necesitas tener el control.",
        "Bellaco" to "Los que pueden ganan, los demás pierden. Tú puedes.",
        "Bizarro" to "¡tú eres el espectáculo!",
        "Bravucón" to "la fuerza es lo único que importa.",
        "Bufón" to "la risa atempera el dolor.",
        "Celebrante" to "existes para tu pasión.",
        "Competidor" to "tienes que ser el mejor.",
        "Confabulador" to "los demás existen para tu beneficio.",
        "Conformista" to "sigues y ayudas.",
        "Director" to "supervisas todo lo que debe hacerse.",
        "Fanático" to "solo importa la causa.",
        "Hosco" to "nada merece la pena.",
        "Juez" to "la verdad está ahí fuera.",
        "Mártir" to "sufres por un bien mayor.",
        "Masoquista" to "todas las noches pones a prueba tus límites.",
        "Monstruo" to "estás Condenado... ¡Actúa como tal!",
        "Niño" to "¿no hay nadie que cuide de ti?",
        "Pedagogo" to "salvas a los demás mediante el conocimiento.",
        "Penitente" to "la no-vida es una maldición que debes expiar.",
        "Perfeccionista" to "nada está nunca bien del todo.",
        "Pervertido" to "solo importan tus propios placeres.",
        "Protector" to "todo el mundo necesita consuelo.",
        "Rebelde" to "no sigues las reglas de nadie.",
        "Solitario" to "sigues tu propio camino.",
        "Superviviente" to "nada logrará acabar contigo.",
        "Tradicionalista" to "todo debe ser como siempre ha sido.",
        "Visionario" to "hay algo más allá de todo esto.",
        "Vividor" to "el sentido de la muerte es el placer.",
    )
}
