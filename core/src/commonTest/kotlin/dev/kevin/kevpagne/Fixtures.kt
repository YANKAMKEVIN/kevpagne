package dev.kevin.kevpagne

import dev.kevin.kevpagne.domain.model.Figure
import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Progress
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.repository.ProgressRepository
import dev.kevin.kevpagne.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Un pagne d'une seule rangée teinte au milieu : se gagne en un trait. */
val BAR = Level.parse(listOf(".....", ".....", "#####", ".....", "....."), PagneName.Drawn(Figure.FIRST_THREAD))

/**
 * Deux solutions : la diagonale ou l'anti-diagonale (indices 1 partout). La déduction seule n'avance pas.
 *   #.     .#
 *   .#  ou #.
 */
val AMBIGUOUS = Level.parse(listOf("#.", ".#"))

/**
 * Un petit pagne qui demande d'aller et venir entre rangées et colonnes.
 *   .#.
 *   ###
 *   .#.
 */
val PLUS = Level.parse(listOf(".#.", "###", ".#."), PagneName.Drawn(Figure.CROSSING))

/** Pose les cases [cells] avec la marque [mark], en un seul trait. */
fun GameState.paint(
    mark: Mark,
    vararg cells: Int,
): GameState = (Rules.paint(this, Stroke(mark, cells.toList())) as MoveResult.Moved).state

/** Le trait qui teint tout le motif d'un coup (pour gagner vite dans les tests). */
fun Level.solutionStroke(): Stroke = Stroke(Mark.FILL, solution.indices.filter { solution[it] })
