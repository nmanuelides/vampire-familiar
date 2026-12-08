package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.Clan

/** Short descriptions written for this app (not quoted from the books). */
object Lore {
    val archetypes = listOf(
        "Arquitecto", "Autócrata", "Bellaco", "Bon Vivant", "Bravucón", "Bufón", "Burócrata", "Camaleón",
        "Celebrante", "Competidor", "Conformista", "Confabulador", "Director", "Excéntrico", "Fanático",
        "Galante", "Hosco", "Juez", "Mártir", "Masoquista", "Monstruo", "Niño", "Pedagogo", "Penitente",
        "Perfeccionista", "Protector", "Rebelde", "Solitario", "Superviviente", "Tradicionalista", "Visionario",
    )

    val clanBlurb = mapOf(
        Clan.ASSAMITE to "Asesinos del desierto, jueces y verdugos de otros vástagos.",
        Clan.BRUJAH to "Rebeldes e idealistas de temperamento explosivo.",
        Clan.FOLLOWERS_OF_SET to "Corruptores que sirven a un dios oscuro y comercian con vicios.",
        Clan.GANGREL to "Nómadas salvajes, cercanos a la Bestia y a los animales.",
        Clan.GIOVANNI to "Familia de nigromantes y banqueros que trata con los muertos.",
        Clan.LASOMBRA to "Señores de las sombras, aristócratas despiadados del Sabbat.",
        Clan.MALKAVIAN to "Locos y oráculos; su demencia esconde verdades.",
        Clan.NOSFERATU to "Deformes y ocultos, los mejores espías de la noche.",
        Clan.RAVNOS to "Embaucadores errantes, maestros de la ilusión.",
        Clan.TOREADOR to "Artistas y estetas, obsesionados con la belleza.",
        Clan.TREMERE to "Brujos de sangre organizados en una jerarquía estricta.",
        Clan.TZIMISCE to "Señores feudales que esculpen la carne a su antojo.",
        Clan.VENTRUE to "Nobles y líderes de la Camarilla, sangre de reyes.",
        Clan.CAITIFF to "Sin clan: nadie reconoce su linaje.",
    )

    val clanWeakness = mapOf(
        Clan.ASSAMITE to "Adicción a la sangre de vástagos; marcados por su linaje.",
        Clan.BRUJAH to "Frenesí más fácil: +2 a la dificultad para resistirlo.",
        Clan.FOLLOWERS_OF_SET to "La luz intensa les hace más daño y los entorpece.",
        Clan.GANGREL to "Cada frenesí deja un rasgo animal permanente.",
        Clan.GIOVANNI to "Su mordisco causa el doble de daño y dolor al mortal.",
        Clan.LASOMBRA to "No se reflejan en espejos ni superficies.",
        Clan.MALKAVIAN to "Sufren al menos un trastorno mental permanente.",
        Clan.NOSFERATU to "Apariencia 0: su aspecto es monstruoso.",
        Clan.RAVNOS to "Cada uno tiene un vicio compulsivo que no puede resistir.",
        Clan.TOREADOR to "La belleza los puede dejar en trance.",
        Clan.TREMERE to "Vinculados por la sangre a los ancianos del clan.",
        Clan.TZIMISCE to "Necesitan dormir con tierra de su tierra natal.",
        Clan.VENTRUE to "Solo pueden alimentarse de un tipo concreto de mortal.",
        Clan.CAITIFF to "Sin debilidad de clan, pero despreciados por todos.",
    )
}
