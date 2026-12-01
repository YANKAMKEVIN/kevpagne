package dev.kevin.kevpagne.domain.campaign.pagnes

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level

/** Un pagne dessiné en texte (`#` : case teinte). */
fun pagne(
    name: String,
    dye: Dye,
    vararg rows: String,
): Level = Level.parse(rows.toList(), name, dye)

/** Les pagnes dessinés à la main : les quatre leçons, puis le pagne figuratif qui ouvre chaque atelier. */
object Handmade {
    /** Une règle à la fois : un fil d'un geste, les chiffres, la croix, le recouvrement. */
    val TUTORIAL: List<Level> =
        listOf(
            pagne("Le premier fil", Dye.ADIRE, ".....", ".....", "#####", ".....", "....."),
            pagne("La croisée", Dye.ADIRE, "..#..", "..#..", "#####", "..#..", "..#.."),
            pagne("Les cauris", Dye.ADIRE, "#.#.#", ".....", "#.#.#", ".....", "#.#.#"),
            pagne("Le cœur de la mariée", Dye.ADIRE, ".#.#.", "#####", "#####", ".###.", "..#.."),
        )

    /** Le pagne figuratif qui ouvre les ateliers 2 à 6. */
    val FIGURES: List<Level> =
        listOf(
            pagne("Le poisson de la lagune", Dye.KENTE, "......", "#..##.", "##.###", "######", "##.###", "#..##."),
            pagne(
                "Le tisserin",
                Dye.BOGOLAN,
                "..##...",
                ".####..",
                "##.####",
                ".######",
                "..#####",
                "...###.",
                "...#.#.",
            ),
            pagne(
                "Le nid suspendu",
                Dye.FASO,
                "...##...",
                "...##...",
                "..####..",
                ".######.",
                "########",
                "###..###",
                ".##..##.",
                "..#..#..",
            ),
            pagne(
                "La tortue de mer",
                Dye.NDOP,
                "....#....",
                "...###...",
                ".#.###.#.",
                "..#####..",
                ".#######.",
                ".##.#.##.",
                "..#####..",
                ".#.###.#.",
                "....#....",
            ),
            pagne(
                "Le masque du Kasaï",
                Dye.KUBA,
                "...####...",
                "..######..",
                ".########.",
                ".#..##..#.",
                ".########.",
                "..######..",
                "..#.##.#..",
                "..######..",
                "...####...",
                "....##....",
            ),
        )
}
