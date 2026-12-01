package dev.kevin.kevpagne.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.palette.Dyes
import dev.kevin.kevpagne.scene.BoardGeometry
import dev.kevin.kevpagne.scene.CellPose
import dev.kevin.kevpagne.ui.theme.PagneColors
import kotlin.math.PI
import kotlin.math.sin
import dev.kevin.kevpagne.domain.model.Stroke as PaintStroke

/** Le rectangle d'une ligne de la grille. */
fun lineRect(
    g: BoardGeometry,
    line: Line,
): Rect =
    if (line.vertical) {
        Rect(Offset(g.gridLeft + line.index * g.cell, g.gridTop), Size(g.cell, g.gridHeight))
    } else {
        Rect(Offset(g.gridLeft, g.gridTop + line.index * g.cell), Size(g.gridWidth, g.cell))
    }

private fun cellRect(
    g: BoardGeometry,
    cell: Int,
    inset: Float = 0f,
): Rect {
    val c = g.corner(cell)
    return Rect(Offset(c.x + inset, c.y + inset), Size(g.cell - 2 * inset, g.cell - 2 * inset))
}

/**
 * Le métier à tisser : les bandeaux des indices (une rangée sur deux plus foncée, pour suivre la ligne
 * de l'œil), le cadre de bois et la toile écrue. Décor fixe.
 */
fun DrawScope.drawLoom(
    g: BoardGeometry,
    level: Level,
) {
    val pad = g.cell * 0.12f
    val rowPanel = g.slot * g.rowSlots + pad
    val columnPanel = g.slot * g.columnSlots + pad
    val corner = CornerRadius(g.cell * 0.25f)
    drawRoundRect(PagneColors.Paper, Offset(g.gridLeft - rowPanel, g.gridTop), Size(rowPanel, g.gridHeight), corner)
    drawRoundRect(PagneColors.Paper, Offset(g.gridLeft, g.gridTop - columnPanel), Size(g.gridWidth, columnPanel), corner)
    val stripe = PagneColors.SandDeep.copy(alpha = 0.6f)
    for (y in 0 until level.height step 2) {
        drawRect(stripe, Offset(g.gridLeft - rowPanel, g.gridTop + y * g.cell), Size(rowPanel, g.cell))
    }
    for (x in 0 until level.width step 2) {
        drawRect(stripe, Offset(g.gridLeft + x * g.cell, g.gridTop - columnPanel), Size(g.cell, columnPanel))
    }
    // Le cadre : deux barres de bois, l'ombre dessous.
    val frame = g.cell * 0.16f
    drawRoundRect(
        PagneColors.Shadow,
        Offset(g.gridLeft - frame, g.gridTop - frame + frame * 0.6f),
        Size(g.gridWidth + 2 * frame, g.gridHeight + 2 * frame),
        corner,
    )
    val outer = Size(g.gridWidth + 2 * frame, g.gridHeight + 2 * frame)
    drawRoundRect(PagneColors.LoomDark, Offset(g.gridLeft - frame, g.gridTop - frame), outer, corner)
    drawRoundRect(
        PagneColors.Loom,
        Offset(g.gridLeft - frame * 0.6f, g.gridTop - frame * 0.6f),
        Size(g.gridWidth + 1.2f * frame, g.gridHeight + 1.2f * frame),
        corner,
    )
    drawRect(PagneColors.CellEmpty, Offset(g.gridLeft, g.gridTop), Size(g.gridWidth, g.gridHeight))
}

/** Les fils de la trame : fins entre les cases, plus marqués toutes les cinq cases pour compter. */
fun DrawScope.drawGridLines(
    g: BoardGeometry,
    level: Level,
) {
    for (x in 0..level.width) {
        val major = x % MAJOR == 0 || x == level.width
        val px = g.gridLeft + x * g.cell
        drawLine(
            if (major) PagneColors.LoomLight else PagneColors.Thread,
            Offset(px, g.gridTop),
            Offset(px, g.gridTop + g.gridHeight),
            g.cell * if (major) 0.05f else 0.025f,
        )
    }
    for (y in 0..level.height) {
        val major = y % MAJOR == 0 || y == level.height
        val py = g.gridTop + y * g.cell
        drawLine(
            if (major) PagneColors.LoomLight else PagneColors.Thread,
            Offset(g.gridLeft, py),
            Offset(g.gridLeft + g.gridWidth, py),
            g.cell * if (major) 0.05f else 0.025f,
        )
    }
}

/** Une case teinte : indigo, avec le grain d'un sergé (fines diagonales claires). */
private fun DrawScope.drawDyed(
    g: BoardGeometry,
    rect: Rect,
    color: Color,
    alpha: Float = 1f,
) {
    drawRoundRect(color, rect.topLeft, rect.size, CornerRadius(g.cell * 0.08f), alpha = alpha)
    val step = g.cell * 0.22f
    var d = step
    while (d < rect.width * 2) {
        val from = Offset(rect.left + minOf(d, rect.width), rect.top + maxOf(0f, d - rect.width))
        val to = Offset(rect.left + maxOf(0f, d - rect.height), rect.top + minOf(d, rect.height))
        drawLine(PagneColors.White, from, to, g.cell * 0.02f, alpha = 0.12f * alpha)
        d += step
    }
}

/** Une croix : la case est vide pour sûr. [length] (0..1) la fait se tracer. */
private fun DrawScope.drawCross(
    g: BoardGeometry,
    cell: Int,
    length: Float,
    alpha: Float = 1f,
) {
    val r = cellRect(g, cell, g.cell * 0.28f)
    val w = g.cell * 0.07f
    val l = length.coerceIn(0f, 1f)
    drawLine(PagneColors.CellCross, r.topLeft, Offset(r.left + r.width * l, r.top + r.height * l), w, StrokeCap.Round, alpha = alpha)
    drawLine(PagneColors.CellCross, r.topRight, Offset(r.right - r.width * l, r.top + r.height * l), w, StrokeCap.Round, alpha = alpha)
}

private fun DrawScope.drawMark(
    g: BoardGeometry,
    cell: Int,
    mark: Mark,
    progress: Float,
    alpha: Float,
) {
    when (mark) {
        Mark.FILL -> {
            val grow = BoardGeometry.overshoot(progress.coerceIn(0f, 1f))
            val inset = g.cell * (INSET + (1f - grow) * 0.3f)
            drawDyed(g, cellRect(g, cell, inset.coerceAtLeast(0f)), PagneColors.CellFill, alpha)
        }
        Mark.CROSS -> drawCross(g, cell, BoardGeometry.easeOut(progress), alpha)
        Mark.EMPTY -> Unit
    }
}

/**
 * Une case à l'instant présent : la nouvelle marque apparaît en rebondissant, l'ancienne s'efface.
 * À la victoire, la case prend la couleur de sa teinture (le fond pour une case vide).
 */
fun DrawScope.drawCell(
    g: BoardGeometry,
    level: Level,
    cell: Int,
    pose: CellPose,
    won: Boolean,
) {
    if (won && pose.dye >= 0f) {
        val d = pose.dye
        val target = Color(Dyes.colorOf(level, cell))
        if (level.solution[cell]) {
            drawDyed(g, cellRect(g, cell, g.cell * INSET * (1f - d)), lerp(PagneColors.CellFill, target, d))
        } else {
            drawRect(target, cellRect(g, cell).topLeft, cellRect(g, cell).size, alpha = d)
            if (pose.to == Mark.CROSS) drawCross(g, cell, 1f, alpha = 1f - d)
        }
        return
    }
    val p = pose.progress
    if (pose.from != pose.to && p < 1f) drawMark(g, cell, pose.from, 1f, 1f - p)
    drawMark(g, cell, pose.to, p, if (pose.from == pose.to) 1f else p.coerceAtLeast(MIN_ALPHA))
}

/** La rangée et la colonne sous le doigt, éclairées pour ne pas se perdre dans les petites cases. */
fun DrawScope.drawCursor(
    g: BoardGeometry,
    level: Level,
    cell: Int,
) {
    for (line in level.linesThrough(cell)) {
        val r = lineRect(g, line)
        drawRect(PagneColors.Sun, r.topLeft, r.size, alpha = 0.18f)
    }
}

/** Aperçu avant de lâcher : ce que le trait changerait, en transparence. */
fun DrawScope.drawPreview(
    g: BoardGeometry,
    stroke: PaintStroke,
) {
    for (cell in stroke.cells) {
        when (stroke.mark) {
            Mark.FILL -> drawDyed(g, cellRect(g, cell, g.cell * INSET), PagneColors.CellFill, PREVIEW_ALPHA)
            Mark.CROSS -> drawCross(g, cell, 1f, PREVIEW_ALPHA)
            Mark.EMPTY -> {
                val r = cellRect(g, cell, g.cell * INSET)
                drawRect(PagneColors.CellEmpty, r.topLeft, r.size, alpha = 0.7f)
                drawRect(PagneColors.Danger, r.topLeft, r.size, style = dashed(g), alpha = 0.8f)
            }
        }
    }
}

/** Halo de l'indice ou du tutoriel : la ligne en jaune, chaque case visée cerclée, la marque suggérée en filigrane. */
fun DrawScope.drawFocus(
    g: BoardGeometry,
    focus: Focus,
    strength: Float,
) {
    val color = if (focus.mark == Mark.EMPTY) PagneColors.Danger else PagneColors.Sun
    focus.line?.let { lineRect(g, it).let { r -> drawRect(color, r.topLeft, r.size, alpha = 0.22f * strength) } }
    for (cell in focus.cells) {
        val r = cellRect(g, cell, g.cell * 0.06f)
        val ring = Stroke(g.cell * 0.09f)
        drawRoundRect(color, r.topLeft, r.size, CornerRadius(g.cell * 0.12f), style = ring, alpha = 0.5f + 0.5f * strength)
        val c = r.center
        when (focus.mark) {
            Mark.FILL -> drawCircle(PagneColors.CellFill, g.cell * 0.12f, c, alpha = 0.55f)
            Mark.CROSS -> drawCross(g, cell, 1f, alpha = 0.45f)
            Mark.EMPTY -> Unit
        }
    }
}

/** Une ligne qui vient de respecter son indice s'éclaire un instant. */
fun DrawScope.drawLineFlash(
    g: BoardGeometry,
    line: Line,
    strength: Float,
) {
    if (strength <= 0f) return
    val r = lineRect(g, line)
    drawRect(PagneColors.Sun, r.topLeft, r.size, alpha = 0.45f * strength)
}

/** Une ligne fautive : cadre rouge en pointillé, qui tremble quand la faute apparaît. */
fun DrawScope.drawFaultFrame(
    g: BoardGeometry,
    line: Line,
    shake: Float,
) {
    val amount = if (shake in 0f..1f) sin(shake * PI.toFloat() * SHAKES) * g.cell * 0.1f * (1f - shake) else 0f
    val r = lineRect(g, line).translate(if (line.vertical) Offset(0f, amount) else Offset(amount, 0f))
    drawRect(PagneColors.Danger, r.topLeft, r.size, style = dashed(g, g.cell * 0.08f))
}

private fun dashed(
    g: BoardGeometry,
    width: Float = g.cell * 0.05f,
): Stroke = Stroke(width, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(g.cell * 0.16f, g.cell * 0.12f)))

private const val MAJOR = 5
private const val INSET = 0.07f
private const val MIN_ALPHA = 0.6f
private const val PREVIEW_ALPHA = 0.45f
private const val SHAKES = 6f
