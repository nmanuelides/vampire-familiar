package com.vampirefamiliar.core.rules

import kotlin.random.Random

data class RollResult(val faces: List<Int>, val difficulty: Int, val successes: Int, val botch: Boolean, val autoSuccesses: Int) {
    val failed get() = successes <= 0
}

object Dice {
    const val DEFAULT_DIFFICULTY = 6

    /** Evaluates faces with Revised rules: 1s cancel successes; specialty 10s count double. */
    fun evaluate(faces: List<Int>, difficulty: Int, specialty: Boolean = false, autoSuccesses: Int = 0): RollResult {
        val diff = difficulty.coerceIn(2, 10)
        val hits = faces.sumOf { f -> if (f >= diff) (if (specialty && f == 10) 2 else 1).toInt() else 0 }
        val ones = faces.count { it == 1 }
        val raw = hits - ones
        val botch = hits == 0 && ones > 0 && autoSuccesses == 0
        val total = raw.coerceAtLeast(0) + autoSuccesses
        return RollResult(faces, diff, total, botch, autoSuccesses)
    }

    fun roll(pool: Int, difficulty: Int, specialty: Boolean = false, autoSuccesses: Int = 0, random: Random = Random.Default): RollResult =
        evaluate(List(pool.coerceAtLeast(0)) { random.nextInt(1, 11) }, difficulty, specialty, autoSuccesses)

    fun initiative(dexterity: Int, wits: Int, woundPenalty: Int, random: Random = Random.Default): Int =
        dexterity + wits + random.nextInt(1, 11) + woundPenalty
}
