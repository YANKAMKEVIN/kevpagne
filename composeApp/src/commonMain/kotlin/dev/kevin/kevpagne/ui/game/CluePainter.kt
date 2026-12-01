package dev.kevin.kevpagne.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.drawText
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.scene.BoardGeometry
import dev.kevin.kevpagne.scene.Pt
import dev.kevin.kevpagne.ui.theme.PagneColors
import kotlin.math.PI
import kotlin.math.sin

/** Ce que montre un indice : jamais la couleur seule, chaque état a aussi sa forme. */
enum class ClueLook(
    val color: Color,
) {
    /** À faire : encre brune. */
    OPEN(PagneColors.Ink),

    /** Respecté : pâli et barré d'un trait. */
    DONE(PagneColors.LineDone),

    /** Enfreint : rouge, avec un point d'exclamation au bout. */
    FAULT(PagneColors.Fault),
    ;

    companion object {
        fun of(
            fault: Boolean,
            done: Boolean,
        ): ClueLook =
            when {
                fault -> FAULT
                done -> DONE
                else -> OPEN
            }
    }
}

private fun Pt.offset(): Offset = Offset(x, y)

/**
 * L'indice d'une ligne : ses chiffres serrés contre la grille (un « 0 » pour une ligne vide). Barré
 * quand la ligne est juste, rouge et marqué d'un « ! » quand elle est fautive ; il tremble avec elle.
 */
fun DrawScope.drawClue(
    g: BoardGeometry,
    level: Level,
    line: Line,
    digits: ClueDigits,
    look: ClueLook,
    shake: Float,
) {
    val clue = level.clue(line).ifEmpty { listOf(0) }
    val amount = if (shake in 0f..1f) sin(shake * PI.toFloat() * SHAKES) * g.cell * 0.08f * (1f - shake) else 0f
    val nudge = if (line.vertical) Offset(0f, amount) else Offset(amount, 0f)
    val centers = clue.indices.map { (if (line.vertical) g.columnClue(line.index, it) else g.rowClue(line.index, it)).offset() + nudge }
    for ((i, n) in clue.withIndex()) {
        val text = digits.digits[n.coerceIn(0, digits.digits.lastIndex)]
        val c = centers[i]
        drawText(text, color = look.color, topLeft = Offset(c.x - text.size.width / 2f, c.y - text.size.height / 2f))
    }
    val half = g.slot * 0.45f
    when (look) {
        ClueLook.OPEN -> Unit
        ClueLook.DONE -> {
            // Un trait qui barre l'indice d'un bout à l'autre.
            val first = centers.first()
            val last = centers.last()
            val (from, to) =
                if (line.vertical) {
                    Offset(first.x, first.y - half) to Offset(last.x, last.y + half)
                } else {
                    Offset(first.x - half, first.y) to Offset(last.x + half, last.y)
                }
            drawLine(PagneColors.LineDone, from, to, g.cell * 0.05f, StrokeCap.Round)
        }
        ClueLook.FAULT -> {
            // Le « ! » au bout opposé de la ligne, juste après le cadre : il ne cache aucun chiffre.
            val c = centers.last()
            val at =
                if (line.vertical) {
                    Offset(c.x, g.gridTop + g.gridHeight + g.cell * BANG_GAP)
                } else {
                    Offset(g.gridLeft + g.gridWidth + g.cell * BANG_GAP, c.y)
                }
            drawBang(at, g.cell * BANG_SIZE)
        }
    }
}

/** Pastille « ! » rouge. */
private fun DrawScope.drawBang(
    c: Offset,
    r: Float,
) {
    drawCircle(PagneColors.Fault, r, c)
    drawLine(PagneColors.White, Offset(c.x, c.y - r * 0.55f), Offset(c.x, c.y + r * 0.1f), r * 0.3f, StrokeCap.Round)
    drawCircle(PagneColors.White, r * 0.16f, Offset(c.x, c.y + r * 0.5f))
}

private const val SHAKES = 6f
private const val BANG_GAP = 0.38f
private const val BANG_SIZE = 0.2f
