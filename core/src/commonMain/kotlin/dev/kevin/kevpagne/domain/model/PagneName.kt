package dev.kevin.kevpagne.domain.model

/**
 * Le nom d'un pagne dans la collection, sous forme de donnée : l'interface le met en mots dans la
 * langue du joueur (une phrase entière par motif, pour que l'accord avec le lieu reste juste partout).
 */
sealed interface PagneName {
    /** Un pagne figuratif dessiné à la main (« Le tisserin »). */
    data class Drawn(
        val figure: Figure,
    ) : PagneName

    /** Un pagne géométrique : son motif et le lieu qui le nomme (« Losanges du marché »). */
    data class Woven(
        val family: Family,
        val place: Place,
    ) : PagneName

    /** Le pagne de secours du générateur, d'une seule teinte. */
    data object Plain : PagneName
}

/** Les pagnes dessinés à la main : les quatre leçons puis les figures qui ouvrent les ateliers. */
enum class Figure {
    FIRST_THREAD,
    CROSSING,
    COWRIES,
    BRIDE_HEART,
    LAGOON_FISH,
    WEAVER_BIRD,
    HANGING_NEST,
    SEA_TURTLE,
    KASAI_MASK,
}

/** Les familles de motifs géométriques des pagnes, toutes symétriques comme un tissage. */
enum class Family {
    DIAMOND,
    CHEVRON,
    SQUARES,
    CHECKER,
    STRIPES,
    SEEDS,
    STAR,
    WAVES,
}

/**
 * Compléments des noms de pagnes : des lieux et des moments du quotidien. L'ordre compte : le
 * générateur tire un rang au hasard, le changer changerait les pagnes générés.
 */
enum class Place {
    MARKET,
    LAGOON,
    GRIOT,
    RICE_FIELDS,
    HARMATTAN,
    RIVER,
    COURTYARD,
    ELDERS,
    EVENING,
    RAIN,
    WEAVERS,
    BAOBAB,
    FESTIVAL,
    PORT,
    HILLS,
    MORNING,
}
