package dev.kevin.kevpagne.domain.generator

import dev.kevin.kit.random.Mulberry32
import kotlin.math.abs
import kotlin.math.max

/** Les familles de motifs géométriques des pagnes, toutes symétriques comme un tissage. */
enum class Family(
    /** Nom du motif dans la collection. */
    val label: String,
) {
    DIAMOND("Losanges"),
    CHEVRON("Chevrons"),
    SQUARES("Carrés emboîtés"),
    CHECKER("Damier"),
    STRIPES("Rayures"),
    SEEDS("Semis"),
    STAR("Étoile"),
    WAVES("Vagues"),
}

/**
 * Dessin des motifs : chaque famille est une petite formule sur la distance au centre (en
 * demi-cases, pour que les grilles paires restent symétriques), réglée par quelques tirages.
 */
object Motifs {
    /** Un motif d'une famille tirée au hasard, parfois croisé avec un second (ou exclusif). */
    fun draw(
        width: Int,
        height: Int,
        rng: Mulberry32,
    ): Pair<Family, BooleanArray> {
        val family = Family.entries[rng.nextInt(Family.entries.size)]
        val base = draw(family, width, height, rng)
        if (rng.next() >= MIX_CHANCE) return family to base
        val other = draw(Family.entries[rng.nextInt(Family.entries.size)], width, height, rng)
        return family to BooleanArray(base.size) { base[it] xor other[it] }
    }

    fun draw(
        family: Family,
        width: Int,
        height: Int,
        rng: Mulberry32,
    ): BooleanArray {
        val period = 2 + rng.nextInt(3)
        val thick = 1 + rng.nextInt(period - 1)
        val phase = rng.nextInt(period)
        val noise = 0.3 + rng.next() * 0.3
        val cells = BooleanArray(width * height)
        // Le semis est tiré case par case sur un quart de la grille, puis replié en miroir.
        val seeds = BooleanArray(width * height) { rng.next() < noise }
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dx = abs(2 * x - (width - 1))
                val dy = abs(2 * y - (height - 1))
                val mx = minOf(x, width - 1 - x)
                val my = minOf(y, height - 1 - y)
                val on =
                    when (family) {
                        Family.DIAMOND -> ((dx + dy) / 2 + phase) % period < thick
                        Family.CHEVRON -> ((2 * y + dx) / 2 + phase) % period < thick
                        Family.SQUARES -> (max(dx, dy) / 2 + phase) % period < thick
                        Family.CHECKER -> ((mx / period) + (my / period) + phase) % 2 == 0
                        Family.STRIPES -> (y + phase) % period < thick || (mx + phase) % (period + 1) == 0
                        Family.SEEDS -> seeds[my * width + mx]
                        Family.STAR -> dx <= thick || dy <= thick || abs(dx - dy) <= thick - 1 + phase % 2
                        Family.WAVES -> (y + tri(mx, period) + phase) % (period + 1) < thick
                    }
                cells[y * width + x] = on
            }
        }
        return cells
    }

    /** Dent de scie qui monte puis redescend, de hauteur [period]. */
    private fun tri(
        x: Int,
        period: Int,
    ): Int {
        val m = x % (2 * period)
        return if (m < period) m else 2 * period - m
    }

    private const val MIX_CHANCE = 0.35
}
