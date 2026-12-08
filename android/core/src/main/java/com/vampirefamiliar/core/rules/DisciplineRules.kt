package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.data.DisciplinePower
import com.vampirefamiliar.core.model.Character
import com.vampirefamiliar.core.model.Discipline

object DisciplineRules {
    /** Pays a power's cost (blood within the per-turn limit, Willpower) and applies its effect. */
    fun use(c: Character, p: DisciplinePower): BloodResult {
        if (c.turn.actionsLocked) return BloodResult.Denied("Acciones bloqueadas: ${c.turn.lockReason.ifBlank { "este turno" }}")
        if (p.willpower > c.effectiveWillpower) return BloodResult.Denied("Necesitás ${p.willpower} de Fuerza de Voluntad")
        var next = c
        if (p.blood > 0) {
            when (val r = BloodRules.spendBlood(c, p.blood, p.name)) {
                is BloodResult.Denied -> return r
                is BloodResult.Ok -> next = r.character
            }
        }
        if (p.willpower > 0) next = next.copy(willpowerCurrent = next.effectiveWillpower - p.willpower)
        if (p.discipline == Discipline.CELERITY) next = next.copy(turn = next.turn.copy(extraActions = c.disc(Discipline.CELERITY)))
        val cost = listOfNotNull(
            p.blood.takeIf { it > 0 }?.let { "$it de sangre" },
            p.willpower.takeIf { it > 0 }?.let { "$it de FV" },
        ).joinToString(" y ")
        val effect = if (p.discipline == Discipline.CELERITY) " · +${c.disc(Discipline.CELERITY)} acción(es) este turno" else ""
        return BloodResult.Ok(next, "${p.name}: gastaste $cost$effect")
    }
}
