package dev.kevin.kevpagne.domain.campaign

import dev.kevin.kevpagne.domain.generator.GenParams
import dev.kevin.kevpagne.domain.generator.LevelGenerator
import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level

/** Le pagne du jour : un par jour, le même pour tout le monde (la graine est le jour). */
object Daily {
    private const val SIDE = 9
    private const val MIN_SCORE = 50

    fun level(day: Long): Level {
        val dye = Dye.entries[(day % Dye.entries.size).toInt().coerceAtLeast(0)]
        return LevelGenerator.generate(GenParams(SIDE, SIDE, dye, minScore = MIN_SCORE), DAY_SEED + day)
    }

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 500_000L
}
