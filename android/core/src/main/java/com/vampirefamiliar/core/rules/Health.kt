package com.vampirefamiliar.core.rules

import com.vampirefamiliar.core.model.DamageType
import com.vampirefamiliar.core.model.HealthLevel

object Health {
    const val LEVELS = 7

    /** Health level the character currently sits at, or null if unhurt. */
    fun level(damage: List<DamageType>): HealthLevel? =
        if (damage.isEmpty()) null else HealthLevel.entries[(damage.size - 1).coerceAtMost(LEVELS - 1)]

    fun dicePenalty(damage: List<DamageType>): Int = level(damage)?.penalty ?: 0

    fun isIncapacitated(damage: List<DamageType>) = damage.size >= LEVELS

    /** Lethal/bashing past Incapacitated = torpor; aggravated = Final Death. */
    fun isFinalDeath(damage: List<DamageType>) =
        damage.size >= LEVELS && damage.all { it == DamageType.AGGRAVATED }

    private fun sorted(list: List<DamageType>) = list.sortedByDescending { it.severity }

    /**
     * Applies [amount] levels of [type]. When the track is full, extra damage upgrades the
     * least severe box (bashing→lethal→aggravated), as in Revised.
     */
    fun applyDamage(damage: List<DamageType>, type: DamageType, amount: Int): List<DamageType> {
        var track = damage.toMutableList()
        repeat(amount.coerceAtLeast(0)) {
            if (track.size < LEVELS) {
                track.add(type)
            } else {
                val idx = track.indexOfLast { it.severity < DamageType.AGGRAVATED.severity }
                if (idx >= 0) {
                    track[idx] = if (track[idx] == DamageType.BASHING) DamageType.LETHAL else DamageType.AGGRAVATED
                }
            }
            track = sorted(track).toMutableList()
        }
        return track
    }

    /** Heals up to [levels] boxes of [type] (least severe first within that type). */
    fun heal(damage: List<DamageType>, type: DamageType, levels: Int): List<DamageType> {
        val track = damage.toMutableList()
        repeat(levels) {
            val idx = track.indexOfLast { it == type }
            if (idx >= 0) track.removeAt(idx)
        }
        return sorted(track)
    }

    /** Which box should be healed next with blood: bashing first, then lethal. */
    fun nextHealable(damage: List<DamageType>): DamageType? = when {
        DamageType.BASHING in damage -> DamageType.BASHING
        DamageType.LETHAL in damage -> DamageType.LETHAL
        else -> null
    }
}
