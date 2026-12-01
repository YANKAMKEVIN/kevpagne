package dev.kevin.kevpagne.domain.generator

import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.solver.Cell
import dev.kevin.kevpagne.domain.solver.LineSolver
import dev.kevin.kevpagne.domain.solver.Solver

/**
 * Mesure de difficulté d'un pagne, pour régler la courbe : nombre de lignes qui apportent quelque
 * chose, tours de grille nécessaires (les déductions en chaîne), et part des lignes muettes au départ
 * (celles qu'on ne peut pas commencer sans l'aide des autres).
 */
object Difficulty {
    private const val ROUND = 4
    private const val SILENT = 2

    fun score(level: Level): Int {
        val result = Solver.solve(level)
        val silent =
            level.lines.count { line ->
                val blank = IntArray(level.length(line))
                LineSolver.solve(level.clue(line), blank)?.all { it == Cell.UNKNOWN } ?: false
            }
        return result.steps + ROUND * result.rounds + SILENT * silent
    }
}
