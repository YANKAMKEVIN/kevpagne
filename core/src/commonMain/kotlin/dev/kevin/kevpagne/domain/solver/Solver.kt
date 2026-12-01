package dev.kevin.kevpagne.domain.solver

import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line

/** Ce que la déduction ligne par ligne a tiré d'une grille. */
class SolveResult(
    /** Une valeur [Cell] par case. */
    val grid: IntArray,
    /** Vrai si deux lignes se contredisent : la position de départ est impossible. */
    val contradiction: Boolean,
    /** Nombre de lignes qui ont apporté au moins une case nouvelle. */
    val steps: Int,
    /** Nombre de tours de la grille (chaque tour relit les lignes touchées au tour d'avant). */
    val rounds: Int,
) {
    /** Toutes les cases sont connues : le motif est trouvé, et c'est le seul possible. */
    val solved: Boolean get() = !contradiction && grid.none { it == Cell.UNKNOWN }

    val unknown: Int get() = grid.count { it == Cell.UNKNOWN }
}

/**
 * Le solveur du tisserand : il ne fait que des déductions ligne par ligne, répétées jusqu'à ce que
 * plus rien ne bouge, sans jamais supposer. S'il remplit toute la grille, le pagne a une solution
 * unique et se résout sans deviner : c'est la condition pour qu'un niveau existe.
 */
object Solver {
    fun solve(
        level: Level,
        start: IntArray = IntArray(level.size),
    ): SolveResult {
        val grid = start.copyOf()
        var dirty: Set<Line> = LinkedHashSet(level.lines)
        var steps = 0
        var rounds = 0
        while (dirty.isNotEmpty()) {
            rounds++
            val next = LinkedHashSet<Line>()
            for (line in dirty) {
                val changed = deduce(level, line, grid) ?: return SolveResult(grid, true, steps, rounds)
                if (changed.isNotEmpty()) steps++
                for (cell in changed) next += if (line.vertical) Line.row(level.y(cell)) else Line.column(level.x(cell))
            }
            dirty = next
        }
        return SolveResult(grid, false, steps, rounds)
    }

    /** Déduit une ligne dans [grid] ; renvoie les cases apprises, ou `null` si la ligne se contredit. */
    private fun deduce(
        level: Level,
        line: Line,
        grid: IntArray,
    ): List<Int>? {
        val cells = level.cells(line)
        val known = IntArray(cells.size) { grid[cells[it]] }
        val found = LineSolver.solve(level.clue(line), known) ?: return null
        val changed = cells.filterIndexed { i, _ -> found[i] != known[i] }
        for ((i, cell) in cells.withIndex()) grid[cell] = found[i]
        return changed
    }

    /** Vrai si la déduction seule retrouve exactement le motif du niveau. */
    fun isFair(level: Level): Boolean {
        val result = solve(level)
        return result.solved && result.grid.withIndex().all { (cell, v) -> (v == Cell.FILLED) == level.solution[cell] }
    }
}
