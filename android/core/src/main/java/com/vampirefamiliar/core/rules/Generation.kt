package com.vampirefamiliar.core.rules

data class GenerationStats(val generation: Int, val maxTrait: Int, val bloodPool: Int, val bloodPerTurn: Int)

object Generation {
    private val table = mapOf(
        4 to GenerationStats(4, 9, 50, 10),
        5 to GenerationStats(5, 8, 40, 8),
        6 to GenerationStats(6, 7, 30, 6),
        7 to GenerationStats(7, 6, 20, 4),
        8 to GenerationStats(8, 5, 15, 3),
        9 to GenerationStats(9, 5, 14, 2),
        10 to GenerationStats(10, 5, 13, 1),
        11 to GenerationStats(11, 5, 12, 1),
        12 to GenerationStats(12, 5, 11, 1),
        13 to GenerationStats(13, 5, 10, 1),
        14 to GenerationStats(14, 5, 10, 1),
        15 to GenerationStats(15, 5, 10, 1),
    )

    fun of(generation: Int): GenerationStats = table.getValue(generation.coerceIn(4, 15))
}
