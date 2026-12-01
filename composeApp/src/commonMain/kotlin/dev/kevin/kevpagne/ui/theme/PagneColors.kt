package dev.kevin.kevpagne.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevpagne.palette.Palette

/**
 * Couleurs de l'écran, lues dans la palette du moteur (où contrastes et daltonismes sont testés).
 * Fond crème, texte brun, toile écrue et indigo ; le vert feuille est réservé à l'action.
 */
object PagneColors {
    val Sand = Color(Palette.SAND)
    val SandDeep = Color(Palette.SAND_DEEP)
    val SandLine = Color(Palette.SAND_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_FAINT)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.SUN)
    val SunDeep = Color(Palette.SUN_DEEP)
    val Danger = Color(Palette.FAULT)
    val Loom = Color(Palette.LOOM)
    val LoomDark = Color(Palette.LOOM_DARK)
    val LoomLight = Color(Palette.LOOM_LIGHT)
    val Thread = Color(Palette.THREAD)
    val Feather = Color(Palette.FEATHER)
    val FeatherDeep = Color(Palette.FEATHER_DEEP)
    val Mask = Color(Palette.MASK)
    val Beak = Color(Palette.BEAK)
    val Straw = Color(Palette.STRAW)
    val Leaf = Color(Palette.LEAF)
    val CellEmpty = Color(Palette.CELL_EMPTY)
    val CellFill = Color(Palette.CELL_FILL)
    val CellCross = Color(Palette.CELL_CROSS)
    val LineDone = Color(Palette.LINE_DONE)
    val Fault = Color(Palette.FAULT)
    val White = Color(Palette.WHITE)
    val Shadow = Color(Palette.SHADOW)
    val Scrim = Color(Palette.SCRIM)

    /** Couleurs des six ateliers (tampons de la collection, confettis) : le ton principal de chaque teinture. */
    val Stages =
        listOf(
            Color(0xFF1C2763),
            Color(0xFF17703A),
            Color(0xFF7A4822),
            Color(0xFFCF4528),
            Color(0xFF34529E),
            Color(0xFF9B481A),
        )
}
