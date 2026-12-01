package dev.kevin.kevpagne.domain.solver

/** Ce qu'on sait d'une case pendant la déduction. */
object Cell {
    const val UNKNOWN = 0
    const val FILLED = 1
    const val BLANK = 2
}

/**
 * Déduction sur une seule ligne : parmi toutes les façons de placer les suites de l'indice qui
 * respectent ce qu'on sait déjà, une case teinte dans toutes est sûre, une case vide dans toutes aussi.
 * C'est exactement le raisonnement d'un joueur qui regarde une ligne ; aucune supposition.
 *
 * Programmation dynamique en O(longueur x suites x plus longue suite) : instantané sur nos grilles.
 */
object LineSolver {
    /**
     * Renvoie la ligne complétée de tout ce qui est sûr (cases [Cell]), ou `null` si aucun placement
     * des suites ne respecte ce qu'on sait : la ligne est contradictoire.
     */
    fun solve(
        clue: List<Int>,
        known: IntArray,
    ): IntArray? {
        val n = known.size
        val k = clue.size
        val tail = tails(clue, known)
        if (!tail[0][0]) return null
        val canFill = BooleanArray(n)
        val canBlank = BooleanArray(n)
        val reach = Array(n + 1) { BooleanArray(k + 1) }
        reach[0][0] = true
        val marks = Marks(canFill, canBlank, reach)
        for (i in 0 until n) {
            for (j in 0..k) {
                if (reach[i][j]) step(clue, known, tail, i, j, marks)
            }
        }
        return IntArray(n) { i ->
            when {
                canFill[i] && !canBlank[i] -> Cell.FILLED
                canBlank[i] && !canFill[i] -> Cell.BLANK
                else -> known[i]
            }
        }
    }

    /** Ce que les placements valides permettent, case par case, et les états atteints. */
    private class Marks(
        val canFill: BooleanArray,
        val canBlank: BooleanArray,
        val reach: Array<BooleanArray>,
    )

    /** Depuis la case [i] avec [j] suites placées : laisser la case vide, ou y commencer la suite [j]. */
    private fun step(
        clue: List<Int>,
        known: IntArray,
        tail: Array<BooleanArray>,
        i: Int,
        j: Int,
        marks: Marks,
    ) {
        val n = known.size
        if (known[i] != Cell.FILLED && tail[i + 1][j]) {
            marks.canBlank[i] = true
            marks.reach[i + 1][j] = true
        }
        if (j >= clue.size || !fits(clue[j], i, known)) return
        val end = i + clue[j]
        val next = minOf(end + 1, n)
        if (!tail[next][j + 1]) return
        for (c in i until end) marks.canFill[c] = true
        if (end < n) marks.canBlank[end] = true
        marks.reach[next][j + 1] = true
    }

    /** Vrai si la ligne peut encore respecter l'indice. */
    fun isConsistent(
        clue: List<Int>,
        known: IntArray,
    ): Boolean = tails(clue, known)[0][0]

    /**
     * `tail[i][j]` : les cases à partir de [i] peuvent recevoir exactement les suites [j] et suivantes.
     * [i] vaut au plus la longueur de la ligne (une suite qui finit au bord ne laisse pas d'espace après elle).
     */
    private fun tails(
        clue: List<Int>,
        known: IntArray,
    ): Array<BooleanArray> {
        val n = known.size
        val k = clue.size
        val tail = Array(n + 1) { BooleanArray(k + 1) }
        tail[n][k] = true
        for (i in n - 1 downTo 0) {
            for (j in k downTo 0) {
                var ok = known[i] != Cell.FILLED && tail[i + 1][j]
                if (!ok && j < k && fits(clue[j], i, known)) ok = tail[minOf(i + clue[j] + 1, n)][j + 1]
                tail[i][j] = ok
            }
        }
        return tail
    }

    /** Une suite de [length] peut commencer en [start] : aucune case vide sous elle, aucune case teinte juste après. */
    private fun fits(
        length: Int,
        start: Int,
        known: IntArray,
    ): Boolean {
        val end = start + length
        if (end > known.size) return false
        for (c in start until end) if (known[c] == Cell.BLANK) return false
        return end == known.size || known[end] != Cell.FILLED
    }
}
