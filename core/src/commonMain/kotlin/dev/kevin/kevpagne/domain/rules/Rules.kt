package dev.kevin.kevpagne.domain.rules

import dev.kevin.kevpagne.domain.model.Fault
import dev.kevin.kevpagne.domain.model.FaultKind
import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.solver.Cell
import dev.kevin.kevpagne.domain.solver.LineSolver
import kotlin.math.abs

/**
 * Règles du pagne.
 *  - Chaque ligne et chaque colonne porte un indice : les longueurs de ses suites de cases teintes, dans l'ordre.
 *  - Deux suites d'une même ligne sont séparées par au moins une case vide.
 *  - Gagné quand toutes les lignes montrent exactement leur indice. Les croix aident à réfléchir,
 *    elles ne sont jamais exigées.
 */
object Rules {
    fun initial(level: Level): GameState = GameState(level, List(level.size) { Mark.EMPTY }, Status.PLAYING)

    /** Applique un trait : chaque case du trait reçoit sa marque. */
    fun paint(
        state: GameState,
        stroke: Stroke,
    ): MoveResult {
        if (state.status != Status.PLAYING) return MoveResult.Ignored
        val marks = state.marks.toMutableList()
        val before = ArrayList<Pair<Int, Mark>>()
        for (cell in stroke.cells) {
            if (cell !in marks.indices || marks[cell] == stroke.mark) continue
            before += cell to marks[cell]
            marks[cell] = stroke.mark
        }
        if (before.isEmpty()) return MoveResult.Ignored
        val touched = before.flatMap { state.level.linesThrough(it.first) }.distinct()
        val next = evaluate(state.copy(marks = marks))
        val completed = touched.filter { isDone(next, it) && !isDone(state, it) }.sortedWith(LINE_ORDER)
        return MoveResult.Moved(next, stroke, before, completed)
    }

    /**
     * Le trait d'un geste qui part de la case [from] avec l'outil [tool] et passe par [path] (dans l'ordre).
     * La première case décide : si elle porte déjà la marque de l'outil, le geste efface cette marque ;
     * sinon il la pose, sur les cases encore libres seulement (on ne recouvre pas l'autre marque en glissant).
     */
    fun plan(
        state: GameState,
        path: List<Int>,
        tool: Mark,
    ): Stroke? {
        val first = path.firstOrNull() ?: return null
        if (tool == Mark.EMPTY || first !in state.marks.indices) return null
        val erase = state.marks[first] == tool
        val mark = if (erase) Mark.EMPTY else tool
        val cells =
            path.filterIndexed { i, cell ->
                cell in state.marks.indices &&
                    if (erase) state.marks[cell] == tool else i == 0 || state.marks[cell] == Mark.EMPTY
            }
        return Stroke(mark, cells.distinct())
    }

    /**
     * Les cases parcourues en glissant de [from] vers [to] : le geste reste sur la rangée ou la colonne
     * de départ, celle qui suit le mieux le doigt.
     */
    fun path(
        level: Level,
        from: Int,
        to: Int,
    ): List<Int> {
        val x0 = level.x(from)
        val y0 = level.y(from)
        val dx = level.x(to) - x0
        val dy = level.y(to) - y0
        return if (abs(dx) >= abs(dy)) {
            val step = if (dx >= 0) 1 else -1
            (0..abs(dx)).map { level.index(x0 + it * step, y0) }
        } else {
            val step = if (dy >= 0) 1 else -1
            (0..abs(dy)).map { level.index(x0, y0 + it * step) }
        }
    }

    /** La ligne montre exactement les suites de son indice. */
    fun isDone(
        state: GameState,
        line: Line,
    ): Boolean = Level.runs(state.line(line).map { it == Mark.FILL }) == state.level.clue(line)

    fun isSolved(state: GameState): Boolean = state.level.lines.all { isDone(state, it) }

    /** Lignes dont l'indice est respecté : le compteur du haut de l'écran. */
    fun doneLines(state: GameState): Int = state.level.lines.count { isDone(state, it) }

    /** Ce que le joueur a posé sur une ligne, en langage du solveur. */
    fun known(
        state: GameState,
        line: Line,
    ): IntArray =
        state
            .line(line)
            .map {
                when (it) {
                    Mark.FILL -> Cell.FILLED
                    Mark.CROSS -> Cell.BLANK
                    Mark.EMPTY -> Cell.UNKNOWN
                }
            }.toIntArray()

    /** La règle enfreinte par une ligne, d'après ce qu'elle montre, ou `null` si elle peut encore être juste. */
    fun fault(
        state: GameState,
        line: Line,
    ): Fault? {
        val clue = state.level.clue(line)
        val known = known(state, line)
        if (LineSolver.isConsistent(clue, known)) return null
        val marks = state.line(line)
        val runs = Level.runs(marks.map { it == Mark.FILL })
        val kind =
            when {
                marks.count { it == Mark.FILL } > clue.sum() -> FaultKind.TOO_MANY
                runs.isNotEmpty() && runs.max() > (clue.maxOrNull() ?: 0) -> FaultKind.TOO_LONG
                runs.size > clue.size -> FaultKind.TOO_MANY_RUNS
                else -> FaultKind.NO_ROOM
            }
        return Fault(line, kind)
    }

    /** Toutes les règles enfreintes, rangées d'abord puis colonnes. */
    fun faults(state: GameState): List<Fault> = state.level.lines.mapNotNull { fault(state, it) }

    private fun evaluate(state: GameState): GameState = state.copy(status = if (isSolved(state)) Status.WON else Status.PLAYING)

    /** Les rangées avant les colonnes, puis dans l'ordre. */
    val LINE_ORDER: Comparator<Line> = compareBy<Line>({ it.vertical }, { it.index })
}
