package dev.kevin.kevpagne.ui.game

import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.domain.session.Hint
import dev.kevin.kevpagne.game.GameUiState
import dev.kevin.kevpagne.scene.BoardGeometry
import dev.kevin.kevpagne.scene.BoardScene

/** Ce que l'œil doit trouver : une ligne et des cases éclairées (indice ou tutoriel). */
data class Focus(
    val line: Line?,
    val cells: List<Int>,
    /** Marque que l'indice conseille sur ces cases ; EMPTY : une marque fausse à retirer (halo rouge). */
    val mark: Mark,
)

/** L'indice demandé, sinon le geste montré par le tutoriel. */
fun focusOf(state: GameUiState): Focus? {
    val level = state.game.level
    return when (val hint = state.hint) {
        is Hint.Deduce -> Focus(hint.line, hint.cells, hint.mark)
        is Hint.Wrong -> Focus(hint.line, listOf(hint.cell), Mark.EMPTY)
        else ->
            state.pointAt?.let { p ->
                val path = Rules.path(level, p.from, p.to)
                Focus(null, path, p.mark)
            }
    }
}

/** Le trait en cours : du doigt posé sur la case [from] jusqu'à la case [to]. */
data class Drag(
    val from: Int,
    val to: Int,
)

/** Ce que l'image doit savoir en plus de la scène. */
class BoardMarks(
    val focus: Focus?,
    /** Battement du halo (0..1). */
    val beat: Float,
    val drag: Drag?,
)

/** Les chiffres des indices déjà mesurés (de 0 à la plus longue ligne). */
class ClueDigits(
    val digits: List<TextLayoutResult>,
)

/** Tout le plateau à l'instant [t] : métier, cases, aperçu du trait, indices, halos. */
fun DrawScope.drawBoard(
    g: BoardGeometry,
    state: GameUiState,
    scene: BoardScene,
    t: Long,
    marks: BoardMarks,
    digits: ClueDigits,
) {
    val game = state.game
    val level = game.level
    drawLoom(g, level)
    val won = game.status == Status.WON
    for (cell in 0 until level.size) drawCell(g, level, cell, scene.cell(cell, t), won)
    drawGridLines(g, level)
    // Le trait en cours : les cases qu'il changerait, en transparence, avant de lâcher.
    marks.drag?.let { drag ->
        val path = Rules.path(level, drag.from, drag.to)
        drawCursor(g, level, drag.to)
        Rules.plan(game, path, state.tool)?.let { drawPreview(g, it) }
    }
    val glow = 0.35f + 0.65f * marks.beat
    marks.focus?.let { drawFocus(g, it, glow) }
    val faults = state.faults.map { it.line }.toSet()
    for (line in level.lines) {
        val pose = scene.line(line, t)
        if (pose.done >= 0f) drawLineFlash(g, line, 1f - pose.done)
        val fault = line in faults
        if (fault) drawFaultFrame(g, line, pose.fault)
        drawClue(g, level, line, digits, ClueLook.of(fault, Rules.isDone(game, line)), pose.fault)
    }
}
