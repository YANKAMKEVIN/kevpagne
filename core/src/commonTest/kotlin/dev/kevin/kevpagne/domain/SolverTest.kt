package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.AMBIGUOUS
import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.PLUS
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.solver.Cell
import dev.kevin.kevpagne.domain.solver.LineSolver
import dev.kevin.kevpagne.domain.solver.Solver
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val U = Cell.UNKNOWN
private const val F = Cell.FILLED
private const val B = Cell.BLANK

class SolverTest {
    private fun line(vararg cells: Int) = cells

    @Test
    fun `une longue suite recouvre le milieu de sa ligne`() {
        assertContentEquals(line(U, F, F, F, U), LineSolver.solve(listOf(4), IntArray(5)))
        assertContentEquals(line(U, U, U, U, U), LineSolver.solve(listOf(2), IntArray(5)))
    }

    @Test
    fun `des suites qui remplissent la ligne la decident entierement`() {
        assertContentEquals(line(F, F, B, F, F), LineSolver.solve(listOf(2, 2), IntArray(5)))
        assertContentEquals(line(F, B, F, B, F), LineSolver.solve(listOf(1, 1, 1), IntArray(5)))
        assertContentEquals(line(F, F, F), LineSolver.solve(listOf(3), IntArray(3)))
    }

    @Test
    fun `un indice vide rend toute la ligne vide`() {
        assertContentEquals(line(B, B, B, B), LineSolver.solve(emptyList(), IntArray(4)))
    }

    @Test
    fun `les cases connues guident la deduction`() {
        // Une suite de 2 qui touche le bord gauche : la case d'après est vide, le reste aussi.
        assertContentEquals(line(F, F, B, B, B), LineSolver.solve(listOf(2), line(F, U, U, U, U)))
        // Une croix coupe la ligne : la suite de 3 ne tient qu'à droite.
        assertContentEquals(line(B, B, F, F, F), LineSolver.solve(listOf(3), line(U, B, U, U, U)))
        // Toutes les cases teintes sont posées : le reste est vide.
        assertContentEquals(line(B, F, B, F, B), LineSolver.solve(listOf(1, 1), line(U, F, U, F, U)))
    }

    @Test
    fun `une ligne contradictoire est reconnue`() {
        assertNull(LineSolver.solve(listOf(2), line(F, B, F, U)))
        assertNull(LineSolver.solve(listOf(1), line(F, F, U)))
        assertNull(LineSolver.solve(listOf(4), IntArray(3)))
        assertNull(LineSolver.solve(emptyList(), line(U, F)))
        assertFalse(LineSolver.isConsistent(listOf(1, 1), line(F, F, U, U)))
        assertTrue(LineSolver.isConsistent(listOf(1, 1), line(F, B, U, U)))
    }

    @Test
    fun `la deduction ligne par ligne retrouve un motif unique`() {
        val result = Solver.solve(BAR)
        assertTrue(result.solved)
        assertEquals(0, result.unknown)
        assertTrue(Solver.isFair(BAR))
        assertTrue(Solver.isFair(PLUS))
        assertTrue(Solver.solve(PLUS).rounds >= 1)
    }

    @Test
    fun `un motif ambigu n'est pas retenu`() {
        val result = Solver.solve(AMBIGUOUS)
        assertFalse(result.solved)
        assertEquals(4, result.unknown)
        assertFalse(Solver.isFair(AMBIGUOUS))
    }

    @Test
    fun `une position impossible est une contradiction`() {
        // On part d'une grille qui pose une case vide là où la rangée pleine en exige une teinte.
        val start = IntArray(BAR.size).also { it[BAR.index(0, 2)] = B }
        val result = Solver.solve(BAR, start)
        assertTrue(result.contradiction)
        assertFalse(result.solved)
    }

    @Test
    fun `les indices se lisent suite par suite`() {
        val level = Level.parse(listOf("##.#.", ".....", "#####"))
        assertEquals(listOf(listOf(2, 1), emptyList(), listOf(5)), level.rows)
        assertEquals(listOf(1, 1), level.columns[0])
        assertEquals(listOf(1), level.columns[2])
        assertEquals(8, level.filled)
        assertEquals(listOf(3, 1), Level.runs(listOf(true, true, true, false, true)))
    }
}
