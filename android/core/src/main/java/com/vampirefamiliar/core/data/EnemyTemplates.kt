package com.vampirefamiliar.core.data

import com.vampirefamiliar.core.model.Clan
import com.vampirefamiliar.core.rules.EnemyPower
import com.vampirefamiliar.core.rules.EnemyRole
import com.vampirefamiliar.core.rules.EnemySpec

data class EnemyTemplate(val title: String, val blurb: String, val spec: EnemySpec)

/** Antagonistas típicos listos para usar: cada uno genera una ficha nueva con su clan, rol y poder. */
object EnemyTemplates {
    private fun t(title: String, blurb: String, clan: Clan?, role: EnemyRole?, power: EnemyPower) =
        EnemyTemplate(title, blurb, EnemySpec(clan = clan, role = role, power = power, concept = title))

    val all = listOf(
        t("Matón del Sabbat", "Carne de cañón de una manada: fuerte y temerario.", Clan.BRUJAH, EnemyRole.BRUISER, EnemyPower.NEONATE),
        t("Caitiff callejero", "Sin clan ni lealtad; una pistola y mala suerte.", Clan.CAITIFF, EnemyRole.SHOOTER, EnemyPower.WEAK),
        t("Recién Abrazado", "Neonato confundido y hambriento, de cualquier clan.", null, null, EnemyPower.WEAK),
        t("Espía Nosferatu", "Oculto en las cloacas, sabe demasiado.", Clan.NOSFERATU, EnemyRole.STALKER, EnemyPower.NEONATE),
        t("Embaucador Ravnos", "Ilusiones y engaños; nunca pelea limpio.", Clan.RAVNOS, EnemyRole.STALKER, EnemyPower.NEONATE),
        t("Bestia Gangrel", "Garras, resistencia y furia de lobo.", Clan.GANGREL, EnemyRole.BRUISER, EnemyPower.DANGEROUS),
        t("Asesino Assamita", "Silencioso, rápido y con veneno en la sangre.", Clan.ASSAMITE, EnemyRole.STALKER, EnemyPower.DANGEROUS),
        t("Arpía Toreador", "Belleza que encadena y lengua venenosa.", Clan.TOREADOR, EnemyRole.SCHEMER, EnemyPower.DANGEROUS),
        t("Profeta Malkavian", "Ve lo que nadie ve y quiebra mentes.", Clan.MALKAVIAN, EnemyRole.SCHEMER, EnemyPower.DANGEROUS),
        t("Sacerdote Setita", "Corruptor paciente, adorador de Set.", Clan.FOLLOWERS_OF_SET, EnemyRole.SCHEMER, EnemyPower.DANGEROUS),
        t("Nigromante Giovanni", "Habla con los muertos y los manda.", Clan.GIOVANNI, EnemyRole.OCCULTIST, EnemyPower.DANGEROUS),
        t("Regente Tremere", "Señor de una capilla; la sangre hierve a su orden.", Clan.TREMERE, EnemyRole.OCCULTIST, EnemyPower.FEARSOME),
        t("Demonio Tzimisce", "Moldea la carne ajena como arcilla.", Clan.TZIMISCE, EnemyRole.OCCULTIST, EnemyPower.FEARSOME),
        t("Guardaespaldas Ventrue", "Ex militar con chaleco y rifle.", Clan.VENTRUE, EnemyRole.SHOOTER, EnemyPower.DANGEROUS),
        t("Arzobispo Lasombra", "Sombras vivas y un ejército a sus pies.", Clan.LASOMBRA, EnemyRole.SCHEMER, EnemyPower.ELDER),
        t("Príncipe Ventrue", "Antiguo y dominante; nadie le dice que no.", Clan.VENTRUE, EnemyRole.SCHEMER, EnemyPower.ELDER),
    )
}
