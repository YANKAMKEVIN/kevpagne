package dev.kevin.kevpagne.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevpagne.ui.theme.PagneColors

/** Humeurs et poses de Tiko, le tisserin. */
enum class Mood {
    /** Content, les ailes repliées. */
    HAPPY,

    /** Les deux ailes levées, bec grand ouvert. */
    CHEER,

    /** Un brin de paille au bec, un clin d'œil : il a fini son nid. */
    PROUD,

    /** Tête penchée, une aile au menton : il réfléchit (pause, indice). */
    THINK,
}

/**
 * Tiko, le tisserin : plumage jaune d'or, masque noir, œil rouge vif et bec conique de tisserand de
 * nids. Il se tient sur une branche. Dessiné en code, il reste net à toutes les tailles et change de
 * pose selon le moment.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawWeaver(mood) }
}

/** Repère de 100 x 100 unités centré dans le cadre. */
private class Frame(
    scope: DrawScope,
) {
    val u = scope.size.minDimension / UNITS
    private val left = (scope.size.width - UNITS * u) / 2
    private val top = (scope.size.height - UNITS * u) / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun size(
        w: Float,
        h: Float,
    ) = Size(w * u, h * u)
}

private fun DrawScope.drawWeaver(mood: Mood) {
    val f = Frame(this)
    drawOval(PagneColors.Shadow, f.at(20f, 92f), f.size(60f, 6f))
    drawBranch(f)
    drawTail(f)
    // Corps : jaune d'or, ventre plus clair.
    drawOval(PagneColors.FeatherDeep, f.at(27f, 44f), f.size(46f, 46f))
    drawOval(PagneColors.Feather, f.at(28.5f, 45.5f), f.size(43f, 43f))
    drawOval(PagneColors.White.copy(alpha = 0.25f), f.at(37f, 60f), f.size(26f, 24f))
    drawFeet(f)
    drawWings(f, mood)
    val tilt = if (mood == Mood.THINK) HEAD_TILT else 0f
    rotate(tilt, f.at(50f, 46f)) { drawHead(f, mood) }
}

/** La branche où il se tient, avec une feuille. */
private fun DrawScope.drawBranch(f: Frame) {
    drawLine(PagneColors.LoomDark, f.at(8f, 89f), f.at(92f, 87f), 4.5f * f.u, StrokeCap.Round)
    drawLine(PagneColors.Loom, f.at(10f, 88.5f), f.at(90f, 86.5f), 1.6f * f.u, StrokeCap.Round)
    val leaf = Path()
    leaf.moveTo(f.at(84f, 87f).x, f.at(84f, 87f).y)
    leaf.quadraticTo(f.at(96f, 78f).x, f.at(96f, 78f).y, f.at(98f, 70f).x, f.at(98f, 70f).y)
    leaf.quadraticTo(f.at(86f, 74f).x, f.at(86f, 74f).y, f.at(84f, 87f).x, f.at(84f, 87f).y)
    drawPath(leaf, PagneColors.Leaf)
}

/** Queue courte, plumes sombres en éventail. */
private fun DrawScope.drawTail(f: Frame) {
    for (i in 0..2) {
        rotate(TAIL_TILT + i * TAIL_SPREAD, f.at(62f, 80f)) {
            drawOval(PagneColors.LoomDark, f.at(60f, 76f), f.size(26f, 8f))
        }
    }
}

private fun DrawScope.drawFeet(f: Frame) {
    for (x in listOf(43f, 57f)) {
        drawLine(PagneColors.Beak, f.at(x, 84f), f.at(x, 89f), 2.2f * f.u, StrokeCap.Round)
        drawLine(PagneColors.Beak, f.at(x - 3f, 89f), f.at(x + 3f, 89f), 2.2f * f.u, StrokeCap.Round)
    }
}

/** Une aile : jaune foncé rayé de noir, comme les rémiges du tisserin. */
private fun DrawScope.drawWing(
    f: Frame,
    pivot: Offset,
    angle: Float,
    mirror: Boolean,
) {
    rotate(angle, pivot) {
        val x = if (mirror) pivot.x - 30f * f.u else pivot.x
        drawOval(PagneColors.LoomDark, Offset(x - f.u, pivot.y - 9f * f.u), f.size(32f, 18f))
        drawOval(PagneColors.FeatherDeep, Offset(x, pivot.y - 8f * f.u), f.size(30f, 16f))
        for (i in 1..3) {
            val sx = if (mirror) x + i * 6f * f.u else x + (30f - i * 6f) * f.u
            drawLine(PagneColors.Mask, Offset(sx, pivot.y - 5f * f.u), Offset(sx, pivot.y + 5f * f.u), 1.4f * f.u)
        }
    }
}

private fun DrawScope.drawWings(
    f: Frame,
    mood: Mood,
) {
    when (mood) {
        Mood.HAPPY, Mood.PROUD -> {
            drawWing(f, f.at(31f, 57f), WING_REST, mirror = true)
            drawWing(f, f.at(69f, 57f), -WING_REST, mirror = false)
        }
        Mood.CHEER -> {
            drawWing(f, f.at(32f, 58f), WING_UP, mirror = true)
            drawWing(f, f.at(68f, 58f), -WING_UP, mirror = false)
        }
        Mood.THINK -> {
            drawWing(f, f.at(31f, 57f), WING_REST, mirror = true)
            drawWing(f, f.at(64f, 62f), WING_CHIN, mirror = false)
        }
    }
}

private fun DrawScope.drawHead(
    f: Frame,
    mood: Mood,
) {
    drawCircle(PagneColors.FeatherDeep, 22f * f.u, f.at(50f, 32f))
    drawCircle(PagneColors.Feather, 20.8f * f.u, f.at(50f, 32f))
    // Le masque noir du tisserin mâle, du front à la gorge.
    val mask = Path()
    mask.moveTo(f.at(31f, 30f).x, f.at(31f, 30f).y)
    mask.quadraticTo(f.at(50f, 22f).x, f.at(50f, 22f).y, f.at(69f, 30f).x, f.at(69f, 30f).y)
    mask.quadraticTo(f.at(66f, 52f).x, f.at(66f, 52f).y, f.at(50f, 56f).x, f.at(50f, 56f).y)
    mask.quadraticTo(f.at(34f, 52f).x, f.at(34f, 52f).y, f.at(31f, 30f).x, f.at(31f, 30f).y)
    drawPath(mask, PagneColors.Mask)
    drawEyes(f, mood)
    drawBeak(f, mood)
    // Joues.
    drawCircle(PagneColors.SunDeep.copy(alpha = 0.45f), 3.5f * f.u, f.at(30f, 40f))
    drawCircle(PagneColors.SunDeep.copy(alpha = 0.45f), 3.5f * f.u, f.at(70f, 40f))
}

private fun DrawScope.drawBeak(
    f: Frame,
    mood: Mood,
) {
    val upper = Path()
    upper.moveTo(f.at(44f, 40f).x, f.at(44f, 40f).y)
    upper.lineTo(f.at(56f, 40f).x, f.at(56f, 40f).y)
    upper.lineTo(f.at(50f, if (mood == Mood.CHEER) 47f else 51f).x, f.at(50f, if (mood == Mood.CHEER) 47f else 51f).y)
    upper.close()
    drawPath(upper, PagneColors.Beak)
    if (mood == Mood.CHEER) {
        // Bec grand ouvert : la mandibule du bas descend, l'intérieur se voit.
        val lower = Path()
        lower.moveTo(f.at(45.5f, 49f).x, f.at(45.5f, 49f).y)
        lower.lineTo(f.at(54.5f, 49f).x, f.at(54.5f, 49f).y)
        lower.lineTo(f.at(50f, 55f).x, f.at(50f, 55f).y)
        lower.close()
        drawPath(lower, PagneColors.Beak)
        drawOval(PagneColors.Danger, f.at(47f, 47f), f.size(6f, 3f))
    }
    drawLine(PagneColors.White.copy(alpha = 0.35f), f.at(47f, 41f), f.at(49.5f, 47f), 1f * f.u, StrokeCap.Round)
    if (mood == Mood.PROUD) {
        // Un brin de paille au bec, pour le nid.
        drawLine(PagneColors.Straw, f.at(53f, 47f), f.at(82f, 54f), 2f * f.u, StrokeCap.Round)
        drawLine(PagneColors.Straw, f.at(76f, 52.5f), f.at(84f, 48f), 1.6f * f.u, StrokeCap.Round)
    }
}

private fun DrawScope.drawEyes(
    f: Frame,
    mood: Mood,
) {
    val gaze = if (mood == Mood.THINK) Offset(1.4f * f.u, -1.6f * f.u) else Offset.Zero
    for ((index, x) in listOf(41f, 59f).withIndex()) {
        val closed = mood == Mood.CHEER || (mood == Mood.PROUD && index == 1)
        if (closed) {
            // Œil rieur : un arc clair sur le masque.
            val arc = Path()
            arc.moveTo(f.at(x - 4f, 35f).x, f.at(x - 4f, 35f).y)
            arc.quadraticTo(f.at(x, 30f).x, f.at(x, 30f).y, f.at(x + 4f, 35f).x, f.at(x + 4f, 35f).y)
            drawPath(arc, PagneColors.Feather, style = Stroke(2.4f * f.u, cap = StrokeCap.Round))
        } else {
            // L'œil rouge vif du tisserin, cerclé de clair pour rester lisible sur le masque.
            drawCircle(PagneColors.Thread, 5.4f * f.u, f.at(x, 34f))
            drawCircle(PagneColors.Danger, 4.2f * f.u, f.at(x, 34f) + gaze)
            drawCircle(PagneColors.Mask, 2.2f * f.u, f.at(x, 34f) + gaze)
            drawCircle(PagneColors.White, 1.1f * f.u, f.at(x - 1.3f, 32.6f) + gaze)
        }
    }
}

private const val UNITS = 100f
private const val TAIL_TILT = 10f
private const val TAIL_SPREAD = 14f
private const val HEAD_TILT = -12f
private const val WING_REST = -72f
private const val WING_UP = 40f
private const val WING_CHIN = -130f
