package dev.kevin.kevpagne.domain.generator

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.solver.Cell
import dev.kevin.kevpagne.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32

/** Réglages d'un pagne généré : sa taille, sa teinture et la difficulté visée (bornes de [Difficulty.score]). */
data class GenParams(
    val width: Int,
    val height: Int,
    val dye: Dye = Dye.ADIRE,
    val minScore: Int = 0,
    val maxScore: Int = Int.MAX_VALUE,
)

/**
 * Générateur de pagnes : un motif géométrique symétrique, puis des retouches case par case là où la
 * déduction bloque, jusqu'à ce que la grille se résolve entièrement ligne par ligne (solution unique,
 * sans deviner). Reproductible : même graine, même pagne.
 */
object LevelGenerator {
    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        val rng = Mulberry32(seed)
        var fallback: Level? = null
        repeat(MAX_TRIES) {
            val (family, drawn) = Motifs.draw(params.width, params.height, rng)
            val cells = repair(params.width, params.height, drawn, rng) ?: return@repeat
            if (!isPleasant(params.width, params.height, cells)) return@repeat
            val level = Level(params.width, params.height, cells.toList(), name(family, rng), params.dye)
            val score = Difficulty.score(level)
            if (score in params.minScore..params.maxScore) return level
            if (fallback == null) fallback = level
        }
        return fallback ?: Level(params.width, params.height, List(params.width * params.height) { true }, FALLBACK_NAME, params.dye)
    }

    /**
     * Retouche le motif tant que la déduction laisse des cases inconnues : on inverse une case inconnue
     * (avec son reflet, pour garder la symétrie, sinon seule) et on garde la retouche si elle éclaire la grille.
     */
    fun repair(
        width: Int,
        height: Int,
        start: BooleanArray,
        rng: Mulberry32,
    ): BooleanArray? {
        val cells = start.copyOf()
        var unknown = unknownCells(width, height, cells)
        var attempts = 0
        while (unknown.isNotEmpty() && attempts < MAX_FLIPS) {
            attempts++
            val cell = unknown[rng.nextInt(unknown.size)]
            val x = cell % width
            val y = cell / width
            val mirror = y * width + (width - 1 - x)
            val groups = if (mirror != cell) listOf(listOf(cell, mirror), listOf(cell)) else listOf(listOf(cell))
            for (group in groups) {
                group.forEach { cells[it] = !cells[it] }
                val next = unknownCells(width, height, cells)
                if (next.size < unknown.size) {
                    unknown = next
                    break
                }
                group.forEach { cells[it] = !cells[it] }
            }
        }
        return cells.takeIf { unknown.isEmpty() }
    }

    private fun unknownCells(
        width: Int,
        height: Int,
        cells: BooleanArray,
    ): List<Int> {
        val result = Solver.solve(Level(width, height, cells.toList()))
        return result.grid.indices.filter { result.grid[it] == Cell.UNKNOWN }
    }

    /** Ni trop vide ni trop plein, et pas plus d'une ligne sur cinq sans case teinte. */
    fun isPleasant(
        width: Int,
        height: Int,
        cells: BooleanArray,
    ): Boolean {
        val density = cells.count { it }.toDouble() / cells.size
        val level = Level(width, height, cells.toList())
        val empty = (level.rows + level.columns).count { it.isEmpty() }
        return density in MIN_DENSITY..MAX_DENSITY && empty * EMPTY_SHARE <= width + height
    }

    private fun name(
        family: Family,
        rng: Mulberry32,
    ): String = "${family.label} ${PLACES[rng.nextInt(PLACES.size)]}"

    private const val MAX_TRIES = 60
    private const val MAX_FLIPS = 80
    private const val MIN_DENSITY = 0.36
    private const val MAX_DENSITY = 0.72
    private const val EMPTY_SHARE = 5
    private const val FALLBACK_NAME = "Pagne uni"

    /** Compléments des noms de pagnes : des lieux et des moments du quotidien. */
    val PLACES =
        listOf(
            "du marché",
            "de la lagune",
            "du griot",
            "des rizières",
            "de l'harmattan",
            "du fleuve",
            "de la cour",
            "des anciens",
            "du soir",
            "de la pluie",
            "des tisserands",
            "du baobab",
            "de la fête",
            "du port",
            "des collines",
            "du matin",
        )
}
