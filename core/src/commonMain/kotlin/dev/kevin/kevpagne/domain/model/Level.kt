package dev.kevin.kevpagne.domain.model

/** Une ligne de la grille : une rangée ([vertical] faux) ou une colonne, numérotée à partir de 0. */
data class Line(
    val vertical: Boolean,
    val index: Int,
) {
    companion object {
        fun row(index: Int) = Line(vertical = false, index = index)

        fun column(index: Int) = Line(vertical = true, index = index)
    }
}

/**
 * La teinture d'un pagne : la tradition textile dont il prend les couleurs une fois terminé. Elle ne
 * porte aucune règle (le motif se lit en indigo pendant la partie), seulement la récompense.
 */
enum class Dye {
    /** Adire d'Abeokuta : indigo réservé. */
    ADIRE,

    /** Kente de Bonwire : or, vert, rouge. */
    KENTE,

    /** Bogolan de Ségou : terre et boue. */
    BOGOLAN,

    /** Faso dan fani de Koudougou : rayures bleues et rouges. */
    FASO,

    /** Ndop des Grassfields : blanc sur indigo profond. */
    NDOP,

    /** Velours kuba du Kasaï : raphia et brun. */
    KUBA,
}

/**
 * Un pagne à tisser : sa grille ([width] x [height]) et le motif caché ([solution], case par case,
 * ligne après ligne). Les indices (longueurs des suites de cases teintes, dans l'ordre) sont calculés
 * une fois pour toutes. [name] est le nom du pagne dans la collection (aucun pour une grille de travail).
 */
class Level(
    val width: Int,
    val height: Int,
    val solution: List<Boolean>,
    val name: PagneName? = null,
    val dye: Dye = Dye.ADIRE,
) {
    /** Indices des rangées, de haut en bas. */
    val rows: List<List<Int>>

    /** Indices des colonnes, de gauche à droite. */
    val columns: List<List<Int>>

    /** Toutes les lignes : les rangées puis les colonnes. */
    val lines: List<Line>

    init {
        require(width in 1..MAX_SIDE && height in 1..MAX_SIDE) { "Grille de $width x $height hors limites" }
        require(solution.size == width * height) { "Le motif doit couvrir toute la grille" }
        rows = List(height) { y -> runs(List(width) { x -> solution[y * width + x] }) }
        columns = List(width) { x -> runs(List(height) { y -> solution[y * width + x] }) }
        lines = List(height) { Line.row(it) } + List(width) { Line.column(it) }
    }

    val size: Int get() = width * height

    /** Nombre de cases teintes du motif. */
    val filled: Int get() = solution.count { it }

    fun index(
        x: Int,
        y: Int,
    ): Int = y * width + x

    fun x(cell: Int): Int = cell % width

    fun y(cell: Int): Int = cell / width

    fun clue(line: Line): List<Int> = if (line.vertical) columns[line.index] else rows[line.index]

    /** Longueur d'une ligne. */
    fun length(line: Line): Int = if (line.vertical) height else width

    /** Les cases d'une ligne, dans l'ordre (de gauche à droite, ou de haut en bas). */
    fun cells(line: Line): List<Int> =
        if (line.vertical) List(height) { index(line.index, it) } else List(width) { index(it, line.index) }

    /** La rangée et la colonne qui passent par la case. */
    fun linesThrough(cell: Int): List<Line> = listOf(Line.row(y(cell)), Line.column(x(cell)))

    override fun equals(other: Any?): Boolean =
        other is Level && width == other.width && height == other.height && solution == other.solution

    override fun hashCode(): Int = (width * PRIME + height) * PRIME + solution.hashCode()

    override fun toString(): String = "Level($name, $width x $height)"

    companion object {
        const val MAX_SIDE = 15
        private const val PRIME = 31

        /** Longueurs des suites de cases vraies, dans l'ordre ; vide pour une ligne sans case teinte. */
        fun runs(cells: List<Boolean>): List<Int> {
            val out = ArrayList<Int>()
            var run = 0
            for (filled in cells) {
                if (filled) {
                    run++
                } else if (run > 0) {
                    out += run
                    run = 0
                }
            }
            if (run > 0) out += run
            return out
        }

        /** Un pagne dessiné en texte : `#` pour une case teinte, tout autre signe pour une case vide. */
        fun parse(
            rows: List<String>,
            name: PagneName? = null,
            dye: Dye = Dye.ADIRE,
        ): Level {
            val width = rows.first().length
            require(rows.all { it.length == width }) { "Rangées de longueurs différentes" }
            return Level(width, rows.size, rows.flatMap { row -> row.map { it == '#' } }, name, dye)
        }
    }
}
