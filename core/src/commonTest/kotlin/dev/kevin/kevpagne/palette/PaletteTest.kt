package dev.kevin.kevpagne.palette

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), couleurs qui portent une règle
 * distinctes pour les trois daltonismes, couleur d'action unique, teintures lisibles.
 */
class PaletteTest {
    @Test
    fun `le calcul de contraste suit le WCAG`() {
        assertEquals(21.0, ColorMath.contrast(Palette.WHITE, 0xFF000000), 0.01)
        assertEquals(1.0, ColorMath.contrast(Palette.INK, Palette.INK), 0.001)
        assertEquals(0.0, ColorMath.deltaE(Palette.SUN, Palette.SUN, Vision.TRITAN), 1e-9)
        assertTrue(ColorMath.luminance(Palette.WHITE) > ColorMath.luminance(Palette.SAND))
    }

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        Palette.TEXT_PAIRS.forEach { (name, pair) ->
            val ratio = ColorMath.contrast(pair.first, pair.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les couleurs qui portent une regle restent distinctes pour tous les regards`() {
        val colors = Palette.RULE_COLORS.entries.toList()
        for (vision in Vision.entries) {
            for (i in colors.indices) {
                for (j in i + 1 until colors.size) {
                    val d = ColorMath.deltaE(colors[i].value, colors[j].value, vision)
                    assertTrue(d >= MIN_DISTANCE, "$vision : ${colors[i].key} et ${colors[j].key} trop proches ($d)")
                }
            }
        }
    }

    @Test
    fun `rien ne ressemble a la couleur d'action`() {
        val others = Palette.RULE_COLORS.values + listOf(Palette.LOOM, Palette.SUN, Palette.FEATHER, Palette.SAND, Palette.LEAF)
        for (vision in listOf(Vision.NORMAL, Vision.DEUTAN)) {
            others.forEach { c ->
                assertTrue(ColorMath.deltaE(c, Palette.ACTION, vision) >= MIN_DISTANCE, "$vision : ${c.toString(16)}")
            }
        }
    }

    @Test
    fun `la croix se lit sur la toile et le cadre se detache du fond`() {
        assertTrue(ColorMath.contrast(Palette.CELL_CROSS, Palette.CELL_EMPTY) >= Palette.CROSS_MIN_CONTRAST)
        assertTrue(ColorMath.contrast(Palette.LOOM_DARK, Palette.SAND) >= TEXT_CONTRAST)
        // Un indice respecté pâlit mais reste lisible.
        assertTrue(ColorMath.contrast(Palette.LINE_DONE, Palette.PAPER) < ColorMath.contrast(Palette.INK, Palette.PAPER))
    }

    @Test
    fun `chaque teinture distingue son motif de son fond`() {
        val level = Level.parse(List(9) { "#########" }, dye = Dye.KENTE)
        for (dye in Dye.entries) {
            val colors = Dyes.colors(dye)
            assertEquals(3, colors.tones.size)
            for (tone in colors.tones.distinct()) {
                assertTrue(ColorMath.deltaE(tone, colors.ground) >= MIN_DISTANCE, "$dye : ${tone.toString(16)}")
            }
        }
        // Les tons tournent en bandes autour du centre ; une case vide prend le fond.
        assertEquals(0, Dyes.tone(level, level.index(4, 4)))
        assertEquals(
            setOf(0, 1, 2),
            level.solution.indices
                .map { Dyes.tone(level, it) }
                .toSet(),
        )
        assertEquals(Dyes.colors(Dye.KENTE).tones[0], Dyes.colorOf(level, level.index(4, 4)))
        val hollow = Level.parse(listOf("#.#"), dye = Dye.NDOP)
        assertEquals(Dyes.colors(Dye.NDOP).ground, Dyes.colorOf(hollow, 1))
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val MIN_DISTANCE = 12.0
    }
}
