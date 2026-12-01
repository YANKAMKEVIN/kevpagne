package dev.kevin.kevpagne.scene

import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardGeometryTest {
    /** Rangées à deux suites au plus, colonnes à trois : la place des indices en dépend. */
    private val level = Level.parse(listOf("#.#.#.", "##..##", "......", "#.##.#"))

    @Test
    fun `la grille et ses indices tiennent dans le cadre - centres`() {
        val g = BoardGeometry(level, 400f, 300f)
        assertEquals(3, g.rowSlots)
        assertEquals(2, g.columnSlots)
        val left = g.gridLeft - g.slot * g.rowSlots
        val top = g.gridTop - g.slot * g.columnSlots
        assertTrue(left >= 0f && g.gridLeft + g.gridWidth <= 400f)
        assertTrue(top >= 0f && g.gridTop + g.gridHeight <= 300f)
        // Centrée : autant de marge de chaque côté sur l'axe le plus serré.
        assertEquals(400f - (g.gridLeft + g.gridWidth), left, 0.01f)
        assertEquals(g.cell * BoardGeometry.CLUE_RATIO, g.slot, 0.001f)
    }

    @Test
    fun `le doigt tombe sur la bonne case`() {
        val g = BoardGeometry(level, 400f, 300f)
        val c = g.center(level.index(4, 1))
        assertEquals(level.index(4, 1), g.cellAt(c.x, c.y))
        assertEquals(level.index(0, 0), g.cellAt(g.gridLeft + 1f, g.gridTop + 1f))
        assertNull(g.cellAt(g.gridLeft - 1f, g.gridTop + 1f))
        assertNull(g.cellAt(g.gridLeft + 1f, g.gridTop + g.gridHeight + 1f))
        // Hors de la grille, le trait continue sur la case du bord la plus proche.
        assertEquals(level.index(5, 3), g.nearestCell(1_000f, 1_000f))
        assertEquals(level.index(0, 0), g.nearestCell(-50f, -50f))
        assertEquals(g.gridLeft, g.corner(0).x, 0.001f)
    }

    @Test
    fun `les chiffres des indices se serrent contre la grille`() {
        val g = BoardGeometry(level, 400f, 300f)
        // Rangée 0 : « 1 1 1 » ; le dernier chiffre est le plus proche de la grille.
        val last = g.rowClue(0, 2)
        val first = g.rowClue(0, 0)
        assertTrue(last.x < g.gridLeft && first.x < last.x)
        assertEquals(g.center(0).y, last.y, 0.001f)
        // Colonne 0 : « 2 1 » ; les chiffres s'empilent au-dessus de la grille.
        val bottom = g.columnClue(0, 1)
        assertTrue(bottom.y < g.gridTop && g.columnClue(0, 0).y < bottom.y)
        assertEquals(g.center(0).x, bottom.x, 0.001f)
        // Une ligne vide garde la place d'un « 0 ».
        assertTrue(g.rowClue(2, 0).x < g.gridLeft)
    }

    @Test
    fun `les courbes d'animation partent de 0 et arrivent a 1`() {
        assertEquals(0f, BoardGeometry.easeOut(0f), 0.001f)
        assertEquals(1f, BoardGeometry.easeOut(1f), 0.001f)
        assertEquals(1f, BoardGeometry.overshoot(1f), 0.001f)
        assertTrue(BoardGeometry.overshoot(0.8f) > 1f)
    }
}
