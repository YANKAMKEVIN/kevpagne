package dev.kevin.kevpagne.domain.session

import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.domain.solver.Cell
import dev.kevin.kevpagne.domain.solver.LineSolver

/** Le raisonnement derrière un indice, du plus simple au plus fin. */
enum class HintReason {
    /** Les suites et leurs espaces remplissent la ligne d'un bord à l'autre. */
    FULL_LINE,

    /** Une suite est si longue que, où qu'on la place, elle recouvre ces cases. */
    OVERLAP,

    /** La ligne a déjà toutes ses cases teintes : le reste est vide. */
    DONE_LINE,

    /** Indice 0 : aucune case teinte sur la ligne. */
    EMPTY_LINE,

    /** Avec les cases déjà posées, il ne reste qu'une façon de placer ces cases. */
    EDGE,
}

/** Un indice qui s'explique : il nomme la ligne et la déduction, et montre les cases sans les poser. */
sealed interface Hint {
    data class Deduce(
        val line: Line,
        val reason: HintReason,
        /** Cases que la déduction impose (toutes de la marque [mark]). */
        val cells: List<Int>,
        /** FILL : ces cases sont teintes ; CROSS : elles sont vides. */
        val mark: Mark,
    ) : Hint

    /** La case [cell] porte une marque qui ne va pas avec le motif : à revoir. [line] : sa rangée. */
    data class Wrong(
        val cell: Int,
        val line: Line,
    ) : Hint

    /** Rien à conseiller (partie finie). */
    data object None : Hint
}

/** Calcul des indices : pur, utilisable hors du fil principal. */
object Hints {
    /**
     * L'indice pour la position : d'abord une marque fausse s'il y en a, sinon la déduction de ligne la
     * plus simple. [prefer] fait passer devant les déductions de cette marque (le tutoriel des croix).
     */
    fun hintFor(
        state: GameState,
        prefer: Mark? = null,
    ): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        wrong(state)?.let { return it }
        val known = knowledge(state)
        val candidates = state.level.lines.mapNotNull { deduce(state, known, it) }
        val order =
            compareBy<Hint.Deduce>(
                { if (prefer != null && it.mark != prefer) 1 else 0 },
                { it.reason.ordinal },
                { -it.cells.size },
            )
        return candidates.minWithOrNull(order.then(compareBy(Rules.LINE_ORDER) { it.line })) ?: Hint.None
    }

    /** La première marque qui contredit le motif, en lisant la grille ligne après ligne. */
    private fun wrong(state: GameState): Hint.Wrong? {
        val level = state.level
        val cell =
            state.marks.indices.firstOrNull {
                val mark = state.marks[it]
                (mark == Mark.FILL && !level.solution[it]) || (mark == Mark.CROSS && level.solution[it])
            } ?: return null
        return Hint.Wrong(cell, Line.row(level.y(cell)))
    }

    /** Ce que le joueur a posé, sachant qu'aucune de ses marques n'est fausse. */
    private fun knowledge(state: GameState): IntArray =
        IntArray(state.level.size) {
            when (state.marks[it]) {
                Mark.FILL -> Cell.FILLED
                Mark.CROSS -> Cell.BLANK
                Mark.EMPTY -> Cell.UNKNOWN
            }
        }

    private fun deduce(
        state: GameState,
        known: IntArray,
        line: Line,
    ): Hint.Deduce? {
        val level = state.level
        val cells = level.cells(line)
        val before = IntArray(cells.size) { known[cells[it]] }
        val clue = level.clue(line)
        val after = LineSolver.solve(clue, before) ?: return null
        val fills = cells.filterIndexed { i, _ -> before[i] == Cell.UNKNOWN && after[i] == Cell.FILLED }
        val blanks = cells.filterIndexed { i, _ -> before[i] == Cell.UNKNOWN && after[i] == Cell.BLANK }
        if (fills.isEmpty() && blanks.isEmpty()) return null
        val blank = before.all { it == Cell.UNKNOWN }
        val reason =
            when {
                clue.isEmpty() -> HintReason.EMPTY_LINE
                blank && clue.sum() + clue.size - 1 == cells.size -> HintReason.FULL_LINE
                blank -> HintReason.OVERLAP
                fills.isEmpty() && before.count { it == Cell.FILLED } == clue.sum() -> HintReason.DONE_LINE
                else -> HintReason.EDGE
            }
        return if (fills.isNotEmpty()) Hint.Deduce(line, reason, fills, Mark.FILL) else Hint.Deduce(line, reason, blanks, Mark.CROSS)
    }
}
