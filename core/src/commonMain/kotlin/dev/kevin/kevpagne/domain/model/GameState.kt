package dev.kevin.kevpagne.domain.model

/** Ce que le joueur a posé sur une case : rien, de la teinture, ou une croix (« ici, c'est vide »). */
enum class Mark { EMPTY, FILL, CROSS }

enum class Status { PLAYING, WON }

/**
 * État d'une partie : la marque de chaque case ([marks], ligne après ligne). La partie est gagnée
 * quand chaque ligne montre exactement les suites de son indice (les croix ne comptent pas).
 */
data class GameState(
    val level: Level,
    val marks: List<Mark>,
    val status: Status,
) {
    fun mark(cell: Int): Mark = marks[cell]

    fun mark(
        x: Int,
        y: Int,
    ): Mark = marks[level.index(x, y)]

    /** Cases teintes par le joueur. */
    val fills: Int get() = marks.count { it == Mark.FILL }

    /** Les marques d'une ligne, dans l'ordre. */
    fun line(line: Line): List<Mark> = level.cells(line).map { marks[it] }
}

/**
 * Un trait : les cases [cells] reçoivent toutes la marque [mark] (EMPTY efface). C'est l'unité du
 * geste, de l'annulation et de la sauvegarde.
 */
data class Stroke(
    val mark: Mark,
    val cells: List<Int>,
)

/** Résultat d'un trait. */
sealed interface MoveResult {
    /** Des cases ont changé ; [completed] : lignes dont l'indice vient d'être tout juste respecté. */
    data class Moved(
        val state: GameState,
        val stroke: Stroke,
        /** Les cases réellement changées et leur marque d'avant, dans l'ordre du trait. */
        val before: List<Pair<Int, Mark>>,
        val completed: List<Line>,
    ) : MoveResult

    /** Trait sans effet (partie finie, aucune case ne change, case hors de la grille). */
    data object Ignored : MoveResult
}

/** Pourquoi une ligne ne peut plus respecter son indice, d'après ce qu'elle montre (jamais d'après le motif caché). */
enum class FaultKind {
    /** Plus de cases teintes que l'indice n'en compte au total. */
    TOO_MANY,

    /** Une suite teinte plus longue que la plus grande de l'indice. */
    TOO_LONG,

    /** Plus de suites que l'indice n'en annonce. */
    TOO_MANY_RUNS,

    /** Les croix ne laissent plus la place aux suites de l'indice. */
    NO_ROOM,
}

/** Une règle enfreinte, montrée avec la ligne en cause. */
data class Fault(
    val line: Line,
    val kind: FaultKind,
)
