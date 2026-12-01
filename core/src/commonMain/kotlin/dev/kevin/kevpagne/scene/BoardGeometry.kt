package dev.kevin.kevpagne.scene

import dev.kevin.kevpagne.domain.model.Level
import kotlin.math.floor
import kotlin.math.min

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du plateau : la grille du pagne avec ses indices à gauche (rangées) et en haut
 * (colonnes), centrée dans un cadre de [width] x [height] (dans l'unité de l'écran). Dit quelle case
 * est sous le doigt et où écrire chaque chiffre. Kotlin pur, testé sans écran.
 */
class BoardGeometry(
    private val level: Level,
    val width: Float,
    val height: Float,
) {
    /** Nombre de chiffres le plus long d'une rangée (place réservée à gauche) et d'une colonne (en haut). */
    val rowSlots: Int = level.rows.maxOf { it.size }.coerceAtLeast(1)
    val columnSlots: Int = level.columns.maxOf { it.size }.coerceAtLeast(1)

    /** Côté d'une case. */
    val cell: Float =
        min(
            width / (level.width + rowSlots * CLUE_RATIO + MARGIN),
            height / (level.height + columnSlots * CLUE_RATIO + MARGIN),
        )

    /** Place d'un chiffre d'indice. */
    val slot: Float = cell * CLUE_RATIO

    /** Coin haut gauche de la grille (sans les indices). */
    val gridLeft: Float = (width - cell * level.width - slot * rowSlots) / 2 + slot * rowSlots
    val gridTop: Float = (height - cell * level.height - slot * columnSlots) / 2 + slot * columnSlots

    val gridWidth: Float get() = cell * level.width
    val gridHeight: Float get() = cell * level.height

    /** Coin haut gauche de la case. */
    fun corner(cellIndex: Int): Pt = Pt(gridLeft + level.x(cellIndex) * cell, gridTop + level.y(cellIndex) * cell)

    fun center(cellIndex: Int): Pt = corner(cellIndex).let { Pt(it.x + cell / 2, it.y + cell / 2) }

    /** La case sous le point, ou `null` hors de la grille. */
    fun cellAt(
        x: Float,
        y: Float,
    ): Int? {
        val cx = floor((x - gridLeft) / cell).toInt()
        val cy = floor((y - gridTop) / cell).toInt()
        return if (cx in 0 until level.width && cy in 0 until level.height) level.index(cx, cy) else null
    }

    /** La case la plus proche du point, même s'il a glissé hors de la grille (on continue le trait au bord). */
    fun nearestCell(
        x: Float,
        y: Float,
    ): Int {
        val cx = floor((x - gridLeft) / cell).toInt().coerceIn(0, level.width - 1)
        val cy = floor((y - gridTop) / cell).toInt().coerceIn(0, level.height - 1)
        return level.index(cx, cy)
    }

    /** Centre du chiffre [index] de l'indice de la rangée [row] : les chiffres sont serrés contre la grille. */
    fun rowClue(
        row: Int,
        index: Int,
    ): Pt {
        val count = level.rows[row].size.coerceAtLeast(1)
        return Pt(gridLeft - (count - index - HALF) * slot - GAP * cell, gridTop + (row + HALF) * cell)
    }

    /** Centre du chiffre [index] de l'indice de la colonne [column]. */
    fun columnClue(
        column: Int,
        index: Int,
    ): Pt {
        val count = level.columns[column].size.coerceAtLeast(1)
        return Pt(gridLeft + (column + HALF) * cell, gridTop - (count - index - HALF) * slot - GAP * cell)
    }

    companion object {
        /** Place d'un chiffre d'indice, en part de case. */
        const val CLUE_RATIO = 0.62f
        private const val MARGIN = 1.2f
        private const val GAP = 0.12f
        private const val HALF = 0.5f

        fun easeOut(t: Float): Float = 1f - (1f - t) * (1f - t)

        /** Rebond : dépasse légèrement puis revient (case qui se teint, ligne qui se complète). */
        fun overshoot(t: Float): Float {
            val u = t - 1f
            return 1f + u * u * ((BOUNCE + 1f) * u + BOUNCE)
        }

        private const val BOUNCE = 1.70158f
    }
}
