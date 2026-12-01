package dev.kevin.kevpagne.game

import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.session.Hint

/** Traduit un indice en geste à montrer du doigt, sans ambiguïté : un seul trait, sur une seule ligne. */
object Pointers {
    fun of(
        level: Level,
        hint: Hint,
        tool: Mark,
    ): Pointer? =
        when (hint) {
            is Hint.Deduce -> {
                val run = firstRun(level, hint)
                Pointer(run.first(), run.last(), hint.mark, switchTool = hint.mark != tool)
            }
            // Pour effacer une marque fausse, on la touche avec l'outil qui l'a posée.
            is Hint.Wrong -> {
                val mark = if (level.solution[hint.cell]) Mark.CROSS else Mark.FILL
                Pointer(hint.cell, hint.cell, mark, switchTool = mark != tool)
            }
            Hint.None -> null
        }

    /** La première suite de cases voisines de l'indice, dans l'ordre de sa ligne : un seul glisser la couvre. */
    private fun firstRun(
        level: Level,
        hint: Hint.Deduce,
    ): List<Int> {
        val order = level.cells(hint.line)
        val wanted = hint.cells.toSet()
        val run = ArrayList<Int>()
        for (cell in order) {
            if (cell in wanted) {
                run += cell
            } else if (run.isNotEmpty()) {
                break
            }
        }
        return run
    }
}
