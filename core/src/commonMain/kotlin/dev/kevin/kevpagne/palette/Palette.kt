package dev.kevin.kevpagne.palette

/**
 * Palette du jeu, en ARGB, en Kotlin pur pour être vérifiée par les tests du moteur (contraste,
 * daltonismes). L'écran la lit telle quelle. Fond crème, texte brun, toile écrue et teinture indigo ;
 * une seule couleur d'action (le vert feuille des boutons) que rien d'autre n'utilise.
 */
object Palette {
    // Fonds : crème et sable.
    const val SAND = 0xFFF7EEDC
    const val SAND_DEEP = 0xFFECDDBF
    const val SAND_LINE = 0xFFD3BC92
    const val PAPER = 0xFFFFFBF3

    // Textes : brun.
    const val INK = 0xFF3E2516
    const val INK_SOFT = 0xFF6A4A35
    const val INK_FAINT = 0x666A4A35

    // Action (boutons seulement).
    const val ACTION = 0xFF1E7B57
    const val ACTION_LIGHT = 0xFF46B286
    const val ACTION_DEEP = 0xFF0F563B

    // Récompenses et indices.
    const val SUN = 0xFFFFC23A
    const val SUN_DEEP = 0xFFD9870B

    // Le métier à tisser : bois du cadre, toile écrue, fil.
    const val LOOM = 0xFF8E5A33
    const val LOOM_DARK = 0xFF5C3418
    const val LOOM_LIGHT = 0xFFC48F5C
    const val THREAD = 0xFFE3D2B0

    // Le tisserin : plumage jaune, masque noir, bec, paille du nid.
    const val FEATHER = 0xFFF2C11D
    const val FEATHER_DEEP = 0xFFC98F0A
    const val MASK = 0xFF2A1D14
    const val BEAK = 0xFF5A4636
    const val STRAW = 0xFFC9A055
    const val LEAF = 0xFF4F8A3C

    // États des cases et des lignes : ils portent une règle ; chacun a aussi sa forme (croix, coche, point d'exclamation).
    const val CELL_EMPTY = 0xFFFFF7E6
    const val CELL_FILL = 0xFF26306E
    const val CELL_CROSS = 0xFF8C6A50
    const val LINE_DONE = 0xFFB9A88C
    const val FAULT = 0xFFB8322A

    const val WHITE = 0xFFFFFFFF
    const val SHADOW = 0x33301808
    const val SCRIM = 0xB82A1608
    const val SCRIM_SOLID = 0xFF2A1608

    /** Couleurs qui portent une règle et doivent rester distinctes pour tous les regards. */
    val RULE_COLORS: Map<String, Long> =
        mapOf("case vide" to CELL_EMPTY, "case teinte" to CELL_FILL, "faute" to FAULT)

    /** Paires texte / fond utilisées à l'écran : contraste de 4,5:1 au moins. */
    val TEXT_PAIRS: Map<String, Pair<Long, Long>> =
        mapOf(
            "encre sur papier" to (INK to PAPER),
            "encre sur sable" to (INK to SAND),
            "encre sur sable foncé" to (INK to SAND_DEEP),
            "encre sur jaune" to (INK to SUN),
            "encre douce sur papier" to (INK_SOFT to PAPER),
            "encre douce sur sable" to (INK_SOFT to SAND),
            "encre douce sur sable foncé" to (INK_SOFT to SAND_DEEP),
            "blanc sur le bouton" to (WHITE to ACTION_DEEP),
            "blanc sur le voile" to (WHITE to SCRIM_SOLID),
            "indice sur la toile" to (INK to CELL_EMPTY),
            "blanc sur la faute" to (WHITE to FAULT),
            "blanc sur l'indigo" to (WHITE to CELL_FILL),
        )

    /** Couleur de la croix sur une case vide : elle se distingue par sa forme, mais reste lisible. */
    const val CROSS_MIN_CONTRAST = 3.0
}
