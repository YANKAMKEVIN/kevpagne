package dev.kevin.kevpagne.palette

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level
import kotlin.math.abs

/** Les couleurs d'une teinture : le fond de la toile et trois tons pour le motif. */
data class DyeColors(
    val ground: Long,
    val tones: List<Long>,
)

/**
 * La mise en couleur du pagne gagné. Elle ne porte aucune règle : c'est la récompense. Les tons du
 * motif changent par bandes en losange autour du centre, comme dans un pagne tissé à la main.
 */
object Dyes {
    fun colors(dye: Dye): DyeColors =
        when (dye) {
            Dye.ADIRE -> DyeColors(0xFFDCE4F2, listOf(0xFF1C2763, 0xFF34529E, 0xFF6F95CF))
            Dye.KENTE -> DyeColors(0xFFF3C43A, listOf(0xFF17703A, 0xFFC2341F, 0xFF1E1A16))
            Dye.BOGOLAN -> DyeColors(0xFFEBDDBE, listOf(0xFF34200F, 0xFF7A4822, 0xFFAE7438))
            Dye.FASO -> DyeColors(0xFFF5F0E4, listOf(0xFF1D4C9A, 0xFFCF4528, 0xFF2D2A28))
            Dye.NDOP -> DyeColors(0xFF1A2455, listOf(0xFFF6F3EA, 0xFFD3DAEA, 0xFFAEBBD8))
            Dye.KUBA -> DyeColors(0xFFE3C68F, listOf(0xFF5A2C10, 0xFF26170D, 0xFF9B481A))
        }

    /** Ton (0..2) de la case [cell] du pagne gagné. */
    fun tone(
        level: Level,
        cell: Int,
    ): Int {
        val dx = abs(2 * level.x(cell) - (level.width - 1))
        val dy = abs(2 * level.y(cell) - (level.height - 1))
        return ((dx + dy) / BAND) % TONES
    }

    /** Couleur finale de la case [cell] : un ton du motif si elle est teinte, le fond sinon. */
    fun colorOf(
        level: Level,
        cell: Int,
    ): Long {
        val colors = colors(level.dye)
        return if (level.solution[cell]) colors.tones[tone(level, cell)] else colors.ground
    }

    private const val BAND = 4
    private const val TONES = 3
}
