package dev.kevin.kevpagne.scene

import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.paint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing(markMs = 100, strokeGapMs = 10, lineMs = 200, faultMs = 300, dyeMs = 100, waveGapMs = 50)

    private fun move(
        mark: Mark,
        vararg cells: Int,
    ) = Rules.paint(Rules.initial(BAR), Stroke(mark, cells.toList())) as MoveResult.Moved

    @Test
    fun `la teinture court le long du trait`() {
        val scene = BoardScene(BAR, timing)
        scene.reset(Rules.initial(BAR))
        val cues = scene.apply(move(Mark.FILL, 10, 11, 12), 1_000, doneLines = 2)
        assertEquals(Cue(1_000, CueKind.FILL, 3), cues.first())
        // La première case répond tout de suite, la troisième 20 ms plus tard.
        assertEquals(0.5f, scene.cell(10, 1_050).progress, 0.001f)
        assertEquals(0.3f, scene.cell(12, 1_050).progress, 0.001f)
        assertEquals(Mark.EMPTY, scene.cell(12, 1_050).from)
        assertEquals(Mark.FILL, scene.cell(12, 1_050).to)
        assertEquals(1f, scene.cell(12, 2_000).progress)
        // Les colonnes 0 à 2 viennent d'être respectées : leur éclat prolonge l'animation.
        assertEquals(4, cues.size)
        assertTrue(scene.isAnimating(1_300))
        assertFalse(scene.isAnimating(1_400))
    }

    @Test
    fun `une ligne completee s'eclaire et sonne`() {
        val scene = BoardScene(BAR, timing)
        val cues = scene.apply(move(Mark.FILL, 10, 11, 12, 13, 14), 0, doneLines = 10)
        val lines = cues.filter { it.kind == CueKind.LINE }
        assertEquals(6, lines.size)
        assertEquals(listOf(5, 6, 7, 8, 9, 10), lines.map { it.step })
        val end = lines.first().at
        assertEquals(140L, end)
        assertEquals(0.5f, scene.line(Line.row(2), end + 100).done, 0.001f)
        assertEquals(-1f, scene.line(Line.row(2), end + 300).done)
        assertEquals(-1f, scene.line(Line.row(0), end).done)
    }

    @Test
    fun `croix et effacement ont leur son`() {
        val scene = BoardScene(BAR, timing)
        assertEquals(CueKind.CROSS, scene.apply(move(Mark.CROSS, 0), 0, 0).single().kind)
        val erase = Rules.paint(Rules.initial(BAR).paint(Mark.CROSS, 0), Stroke(Mark.EMPTY, listOf(0))) as MoveResult.Moved
        assertEquals(CueKind.ERASE, scene.apply(erase, 0, 0).single().kind)
    }

    @Test
    fun `une ligne fautive tremble puis se calme`() {
        val scene = BoardScene(BAR, timing)
        scene.fault(Line.column(3), 500)
        assertEquals(-1f, scene.line(Line.column(3), 400).fault)
        assertEquals(0.5f, scene.line(Line.column(3), 650).fault, 0.001f)
        assertEquals(-1f, scene.line(Line.column(3), 900).fault)
        assertEquals(-1f, scene.line(Line.row(3), 650).fault)
    }

    @Test
    fun `a la victoire le motif se colore du centre vers les bords`() {
        val scene = BoardScene(BAR, timing)
        scene.celebrate(1_000)
        assertEquals(0f, scene.cell(12, 1_000).dye, 0.001f)
        assertEquals(-1f, scene.cell(0, 1_000).dye)
        // Le coin est à deux anneaux du centre : il commence 100 ms plus tard.
        assertEquals(0.5f, scene.cell(0, 1_150).dye, 0.001f)
        assertEquals(1f, scene.cell(0, 5_000).dye)
        assertTrue(scene.isAnimating(1_150))
        assertFalse(scene.isAnimating(1_200))
        scene.reset(Rules.initial(BAR))
        assertEquals(-1f, scene.cell(0, 5_000).dye)
        assertFalse(scene.isAnimating(0))
    }

    @Test
    fun `en mode rapide tout est deja fini`() {
        val scene = BoardScene(BAR, Timing.INSTANT)
        scene.apply(move(Mark.FILL, 10, 11, 12, 13, 14), 0, 6)
        scene.celebrate(0)
        assertEquals(1f, scene.cell(14, 0).progress)
        assertEquals(1f, scene.cell(0, 0).dye)
        assertFalse(scene.isAnimating(0))
    }
}
