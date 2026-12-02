package dev.kevin.kevpagne.scene

import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import kotlin.math.abs
import kotlin.math.max

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val markMs: Long = 180,
    /** Décalage d'une case à la suivante dans un trait : la teinture court le long du doigt. */
    val strokeGapMs: Long = 16,
    val lineMs: Long = 420,
    val faultMs: Long = 360,
    val dyeMs: Long = 340,
    /** Décalage de la vague de couleur d'un anneau du pagne au suivant. */
    val waveGapMs: Long = 70,
    /** Grille résolue laissée à l'écran, animations finies, avant la fenêtre de victoire. */
    val solvedHoldMs: Long = 900,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0, 0)
    }
}

/** Où en est une case : passage de la marque [from] à [to], avancement 0..1. */
data class CellPose(
    val from: Mark,
    val to: Mark,
    val progress: Float,
    /** Avancement de la mise en couleur finale (0..1), ou -1 si elle n'a pas commencé. */
    val dye: Float,
)

/** Où en est une ligne : éclat « indice respecté » et secousse « faute », chacun 0..1 ou -1. */
data class LinePose(
    val done: Float,
    val fault: Float,
)

enum class CueKind { FILL, CROSS, ERASE, LINE }

/** Un son à jouer à l'instant [at] ; [step] : longueur du trait, ou nombre de lignes justes. */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/**
 * La scène animée du plateau, en Kotlin pur : elle transforme les traits en une chronologie (la
 * teinture court de case en case, une ligne juste s'éclaire, une ligne fautive tremble, puis à la
 * victoire le motif se colore en vague depuis le centre) que l'écran lit à chaque image.
 * Le joueur peut rejouer pendant une animation : les chronologies se chevauchent sans se gêner.
 */
class BoardScene(
    private val level: Level,
    private val timing: Timing = Timing(),
) {
    private val from = Array(level.size) { Mark.EMPTY }
    private val to = Array(level.size) { Mark.EMPTY }
    private val changedAt = LongArray(level.size) { PAST }
    private val dyeAt = LongArray(level.size) { NEVER }
    private val doneAt = LongArray(level.lines.size) { NEVER }
    private val faultAt = LongArray(level.lines.size) { NEVER }

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène dans l'état [state], sans animation (reprise, nouveau niveau, recommencer). */
    fun reset(state: GameState) {
        for (cell in 0 until level.size) {
            from[cell] = state.marks[cell]
            to[cell] = state.marks[cell]
        }
        changedAt.fill(PAST)
        dyeAt.fill(NEVER)
        doneAt.fill(NEVER)
        faultAt.fill(NEVER)
        settleAt = PAST
    }

    /** Programme l'animation d'un trait à partir de [now] et renvoie les sons à jouer. */
    fun apply(
        move: MoveResult.Moved,
        now: Long,
        doneLines: Int,
    ): List<Cue> {
        var end = now
        for ((rank, change) in move.before.withIndex()) {
            end = change(change.first, change.second, move.stroke.mark, now + rank * timing.strokeGapMs)
        }
        val kind =
            when (move.stroke.mark) {
                Mark.FILL -> CueKind.FILL
                Mark.CROSS -> CueKind.CROSS
                Mark.EMPTY -> CueKind.ERASE
            }
        val cues = arrayListOf(Cue(now, kind, move.before.size))
        for ((rank, line) in move.completed.withIndex()) {
            doneAt[lineIndex(line)] = end
            cues += Cue(end, CueKind.LINE, doneLines - move.completed.size + rank + 1)
            settleAt = maxOf(settleAt, end + timing.lineMs)
        }
        return cues
    }

    /** Fait passer la case [cell] de [before] à [after] à partir de [now] ; renvoie l'instant de fin. */
    fun change(
        cell: Int,
        before: Mark,
        after: Mark,
        now: Long,
    ): Long {
        from[cell] = before
        to[cell] = after
        changedAt[cell] = now
        val end = now + timing.markMs
        settleAt = maxOf(settleAt, end)
        return end
    }

    /** Une ligne vient d'enfreindre son indice : elle tremble. */
    fun fault(
        line: Line,
        now: Long,
    ) {
        faultAt[lineIndex(line)] = now
        settleAt = maxOf(settleAt, now + timing.faultMs)
    }

    /** Victoire : le motif prend ses couleurs en vague, du centre vers les bords. */
    fun celebrate(now: Long) {
        var last = now
        for (cell in 0 until level.size) {
            dyeAt[cell] = now + ring(cell) * timing.waveGapMs
            last = maxOf(last, dyeAt[cell])
        }
        settleAt = maxOf(settleAt, last + timing.dyeMs)
    }

    fun isAnimating(now: Long): Boolean = now < settleAt

    fun cell(
        cell: Int,
        now: Long,
    ): CellPose =
        CellPose(
            from = from[cell],
            to = to[cell],
            progress = progress(changedAt[cell], timing.markMs, now).let { if (it < 0f) 0f else it },
            dye = progress(dyeAt[cell], timing.dyeMs, now),
        )

    fun line(
        line: Line,
        now: Long,
    ): LinePose {
        val i = lineIndex(line)
        return LinePose(
            done = progress(doneAt[i], timing.lineMs, now).let { if (it >= 1f) -1f else it },
            fault = progress(faultAt[i], timing.faultMs, now).let { if (it >= 1f) -1f else it },
        )
    }

    /** Anneau (0 au centre) de la case, pour la vague de couleur. */
    private fun ring(cell: Int): Int {
        val dx = abs(2 * level.x(cell) - (level.width - 1))
        val dy = abs(2 * level.y(cell) - (level.height - 1))
        return max(dx, dy) / 2
    }

    private fun lineIndex(line: Line): Int = if (line.vertical) level.height + line.index else line.index

    /** Avancement (0..1) d'une animation lancée à [start] ; -1 si elle n'a pas commencé. */
    private fun progress(
        start: Long,
        duration: Long,
        now: Long,
    ): Float =
        when {
            start == NEVER || now < start -> -1f
            duration <= 0 || now >= start + duration -> 1f
            else -> (now - start).toFloat() / duration
        }

    private companion object {
        const val NEVER = Long.MAX_VALUE
        const val PAST = Long.MIN_VALUE / 2
    }
}
