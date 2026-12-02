package dev.kevin.kevpagne.domain.campaign.pagnes

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Family
import dev.kevin.kevpagne.domain.model.Figure
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Place

/** Un pagne géométrique dessiné en texte (`#` : case teinte), nommé par son motif et son lieu. */
fun pagne(
    family: Family,
    place: Place,
    dye: Dye,
    vararg rows: String,
): Level = Level.parse(rows.toList(), PagneName.Woven(family, place), dye)

/** Un pagne figuratif dessiné en texte (`#` : case teinte). */
fun pagne(
    figure: Figure,
    dye: Dye,
    vararg rows: String,
): Level = Level.parse(rows.toList(), PagneName.Drawn(figure), dye)

/** Les pagnes dessinés à la main : les quatre leçons, puis le pagne figuratif qui ouvre chaque atelier. */
object Handmade {
    /** Une règle à la fois : un fil d'un geste, les chiffres, la croix, le recouvrement. */
    val TUTORIAL: List<Level> =
        listOf(
            pagne(Figure.FIRST_THREAD, Dye.ADIRE, ".....", ".....", "#####", ".....", "....."),
            pagne(Figure.CROSSING, Dye.ADIRE, "..#..", "..#..", "#####", "..#..", "..#.."),
            pagne(Figure.COWRIES, Dye.ADIRE, "#.#.#", ".....", "#.#.#", ".....", "#.#.#"),
            pagne(Figure.BRIDE_HEART, Dye.ADIRE, ".#.#.", "#####", "#####", ".###.", "..#.."),
        )

    /** Le pagne figuratif qui ouvre les ateliers 2 à 6. */
    val FIGURES: List<Level> =
        listOf(
            pagne(Figure.LAGOON_FISH, Dye.KENTE, "......", "#..##.", "##.###", "######", "##.###", "#..##."),
            pagne(
                Figure.WEAVER_BIRD,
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
                Figure.HANGING_NEST,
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
                Figure.SEA_TURTLE,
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
                Figure.KASAI_MASK,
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
