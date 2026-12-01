package dev.kevin.kevpagne.domain.campaign

import dev.kevin.kevpagne.domain.campaign.pagnes.Pagnes
import dev.kevin.kevpagne.domain.generator.GenParams
import dev.kevin.kevpagne.domain.generator.LevelGenerator
import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level

/** Une nouveauté de la route des pagnes, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    /** Pagnes plus grands : 6 x 6. */
    BIG_CLOTH(11),

    /** Lignes qui se répondent : il faut aller et venir entre rangées et colonnes. */
    CHAINS(21),

    /** Grands pagnes de 9 x 9 et plus. */
    GRAND_CLOTH(41),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson {
    /** Glisser le long d'une ligne teint ses cases. */
    DRAG,

    /** Les chiffres comptent les cases teintes, suite par suite. */
    CLUES,

    /** La croix marque une case vide (indice 0). */
    CROSS,

    /** Une longue suite recouvre forcément le milieu de sa ligne. */
    OVERLAP,
}

/**
 * La route des pagnes : 60 niveaux en 6 ateliers de 10, chacun avec sa tradition de teinture. Les
 * quatre premiers sont dessinés à la main (ils apprennent les règles), le premier de chaque atelier
 * suivant est un pagne figuratif dessiné à la main, les autres sont sortis du générateur puis figés
 * (voir `outils/FigerPagnes`). Tous se résolvent ligne par ligne, sans deviner. Après le niveau 60, la
 * route continue sans fin avec des pagnes générés : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    /** Côté des pagnes de chaque atelier. */
    val SIDES = listOf(5, 6, 7, 8, 9, 10)

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        Pagnes.ALL.getOrNull(number - 1)?.let { return it }
        return LevelGenerator.generate(params(number), seed(number))
    }

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Atelier (0..5) du niveau ; au-delà de la route, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Teinture d'un atelier ; la route sans fin les fait tourner. */
    fun dye(number: Int): Dye =
        if (number <= LEVELS) Dye.entries[stage(number)] else Dye.entries[(number - 1) % Dye.entries.size]

    /** Niveaux corsés : le 5e et le 10e de chaque atelier. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = ENDLESS_SEED + number * SEED_STEP

    /** Au-delà de la route : de grands pagnes, corsés une fois sur cinq. */
    fun params(number: Int): GenParams {
        val side = SIDES.last()
        val hard = number % (STAGE / 2) == 0
        return GenParams(side, side, dye(number), minScore = if (hard) HARD_SCORE else ENDLESS_SCORE)
    }

    private const val ENDLESS_SEED = 70_000L
    private const val SEED_STEP = 13L
    private const val ENDLESS_SCORE = 60
    private const val HARD_SCORE = 80
}
