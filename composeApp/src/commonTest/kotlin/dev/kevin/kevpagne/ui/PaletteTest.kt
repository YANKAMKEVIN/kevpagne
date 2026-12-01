package dev.kevin.kevpagne.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevpagne.palette.Palette
import dev.kevin.kevpagne.ui.theme.PagneColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Contrastes et daltonismes sont vérifiés dans le moteur (`core`, PaletteTest) ; ici, on vérifie que
 * l'écran utilise bien ces couleurs-là, sans retouche.
 */
class PaletteTest {
    @Test
    fun `l'ecran reprend la palette verifiee du moteur`() {
        val pairs =
            listOf(
                PagneColors.Sand to Palette.SAND,
                PagneColors.Ink to Palette.INK,
                PagneColors.Action to Palette.ACTION,
                PagneColors.ActionDeep to Palette.ACTION_DEEP,
                PagneColors.CellEmpty to Palette.CELL_EMPTY,
                PagneColors.CellFill to Palette.CELL_FILL,
                PagneColors.CellCross to Palette.CELL_CROSS,
                PagneColors.LineDone to Palette.LINE_DONE,
                PagneColors.Fault to Palette.FAULT,
                PagneColors.Loom to Palette.LOOM,
            )
        pairs.forEach { (color, argb) -> assertEquals(Color(argb), color) }
    }

    @Test
    fun `chaque atelier a sa propre couleur`() {
        assertEquals(6, PagneColors.Stages.size)
        assertTrue(PagneColors.Stages.toSet().size == PagneColors.Stages.size)
    }
}
