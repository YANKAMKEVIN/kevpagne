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
                PagneColors.IslandOpen to Palette.ISLAND_OPEN,
                PagneColors.IslandDone to Palette.ISLAND_DONE,
                PagneColors.IslandOver to Palette.ISLAND_OVER,
                PagneColors.Water to Palette.WATER,
                PagneColors.Wood to Palette.WOOD,
            )
        pairs.forEach { (color, argb) -> assertEquals(Color(argb), color) }
    }

    @Test
    fun `chaque etang a sa propre encre de tampon`() {
        assertEquals(6, PagneColors.Stages.size)
        assertTrue(PagneColors.Stages.toSet().size == PagneColors.Stages.size)
    }
}
