package dev.kevin.kevpagne.domain.session

import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.rules.Rules

/** Partie en cours, telle qu'on la sauvegarde : les traits dans l'ordre et l'aide utilisée. */
data class SavedRun(
    val moves: List<Stroke> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
)

/**
 * Une partie sur un pagne : état courant, historique pour annuler (gratuit et illimité), et
 * décompte de l'aide utilisée pour les étoiles.
 */
class GameSession(
    val level: Level,
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Stroke>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    /** Vrai dès qu'un trait a effacé quelque chose. */
    private var erased = false

    val moves: List<Stroke> get() = played.toList()

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier trait sans effet : la partie reste jouable.
        for (stroke in saved.moves) {
            if (paint(stroke) !is MoveResult.Moved) break
        }
    }

    /** Applique un trait (déjà planifié par [Rules.plan]). */
    fun paint(stroke: Stroke): MoveResult {
        if (played.size >= MAX_MOVES) compact()
        val result = Rules.paint(state, stroke)
        if (result is MoveResult.Moved) {
            history += state
            played += stroke
            state = result.state
            if (stroke.mark == Mark.EMPTY) erased = true
        }
        return result
    }

    /** Annule le dernier trait. Renvoie l'état d'avant l'annulation, ou `null` s'il n'y a rien à annuler. */
    fun undo(): GameState? {
        if (!canUndo) return null
        val before = state
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return before
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
        erased = false
    }

    fun snapshot(): SavedRun = SavedRun(moves, undos, hints)

    /** Compte un indice demandé (les étoiles en dépendent). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 sans indice, 2 avec un ou deux, 1 au-delà. */
    fun stars(): Int =
        when {
            hints == 0 -> 3
            hints <= 2 -> 2
            else -> 1
        }

    /** Vrai si rien n'a été défait : ni annulation, ni case effacée. */
    fun isClean(): Boolean = undos == 0 && !erased

    /**
     * Une très longue partie est réécrite au plus court (un trait par marque), pour que la sauvegarde
     * reste petite. L'annulation repart de là.
     */
    private fun compact() {
        val marks = state.marks
        history.clear()
        played.clear()
        state = Rules.initial(level)
        for (mark in listOf(Mark.FILL, Mark.CROSS)) {
            val cells = marks.indices.filter { marks[it] == mark }
            if (cells.isEmpty()) continue
            val stroke = Stroke(mark, cells)
            history += state
            played += stroke
            state = (Rules.paint(state, stroke) as MoveResult.Moved).state
        }
        // L'historique réécrit ne dit plus ce qui a été défait : on le retient autrement.
        undos = maxOf(undos, 1)
    }

    companion object {
        /** Au-delà, l'historique est compacté. */
        const val MAX_MOVES = 300
    }
}
