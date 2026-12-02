package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.AMBIGUOUS
import dev.kevin.kevpagne.domain.generator.Difficulty
import dev.kevin.kevpagne.domain.generator.GenParams
import dev.kevin.kevpagne.domain.generator.LevelGenerator
import dev.kevin.kevpagne.domain.generator.Motifs
import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Family
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GeneratorTest {
    @Test
    fun `meme graine meme pagne`() {
        val params = GenParams(8, 8, Dye.FASO)
        assertEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 42))
        assertEquals(Dye.FASO, LevelGenerator.generate(params, 42).dye)
    }

    @Test
    fun `chaque pagne genere se resout sans deviner et reste agreable`() {
        for (side in 5..10) {
            for (seed in 0L until 6L) {
                val level = LevelGenerator.generate(GenParams(side, side), seed * 97 + side)
                assertTrue(Solver.isFair(level), "$side x $side graine $seed")
                val cells = level.solution.toBooleanArray()
                assertTrue(LevelGenerator.isPleasant(side, side, cells), "$side x $side graine $seed")
                assertIs<PagneName.Woven>(level.name)
            }
        }
    }

    @Test
    fun `chaque famille de motif est symetrique`() {
        for (family in Family.entries) {
            val cells = Motifs.draw(family, 7, 6, Mulberry32(family.ordinal.toLong()))
            for (y in 0 until 6) {
                for (x in 0 until 7) assertEquals(cells[y * 7 + x], cells[y * 7 + (6 - x)], "$family ($x, $y)")
            }
        }
    }

    @Test
    fun `la retouche rend une grille ambigue juste`() {
        val fixed = assertNotNull(LevelGenerator.repair(2, 2, booleanArrayOf(true, false, false, true), Mulberry32(3)))
        assertTrue(Solver.isFair(Level(2, 2, fixed.toList())))
        assertTrue(!Solver.isFair(AMBIGUOUS))
        // Une grille déjà juste reste telle quelle.
        val bar = booleanArrayOf(false, false, false, true, true, true, false, false, false)
        assertContentEquals(bar, LevelGenerator.repair(3, 3, bar, Mulberry32(1)))
    }

    @Test
    fun `une difficulte impossible retombe sur un pagne juste`() {
        val level = LevelGenerator.generate(GenParams(5, 5, minScore = 10_000), 7)
        assertTrue(Solver.isFair(level))
        assertTrue(Difficulty.score(level) < 10_000)
    }

    @Test
    fun `trop vide ou trop plein n'est pas agreable`() {
        assertTrue(!LevelGenerator.isPleasant(3, 3, BooleanArray(9)))
        assertTrue(!LevelGenerator.isPleasant(3, 3, BooleanArray(9) { true }))
    }

    @Test
    fun `la difficulte grandit avec la grille`() {
        val small = Difficulty.score(LevelGenerator.generate(GenParams(5, 5), 1))
        val big = Difficulty.score(LevelGenerator.generate(GenParams(10, 10), 1))
        assertTrue(big > small, "$small puis $big")
    }
}
