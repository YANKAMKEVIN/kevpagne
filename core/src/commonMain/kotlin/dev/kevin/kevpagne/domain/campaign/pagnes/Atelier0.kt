package dev.kevin.kevpagne.domain.campaign.pagnes

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Level

/** Atelier 1 (teinture adire) : figé par `outils/FigerPagnes`, ne pas modifier à la main. */
internal val ATELIER_0: List<Level> =
    listOf(
        Handmade.TUTORIAL[0],
        Handmade.TUTORIAL[1],
        Handmade.TUTORIAL[2],
        Handmade.TUTORIAL[3],
        pagne(
            "Semis des collines",
            Dye.ADIRE,
            "#...#",
            "..#..",
            "#####",
            "..#..",
            "#...#",
        ),
        pagne(
            "Damier des anciens",
            Dye.ADIRE,
            "##.##",
            "##.##",
            "..#..",
            "##.##",
            "##.##",
        ),
        pagne(
            "Vagues des tisserands",
            Dye.ADIRE,
            ".###.",
            "#####",
            "##.##",
            ".....",
            ".....",
        ),
        pagne(
            "Losanges des collines",
            Dye.ADIRE,
            "#.#.#",
            "..#..",
            "##.##",
            "..#..",
            "#.#.#",
        ),
        pagne(
            "Semis du marché",
            Dye.ADIRE,
            "#.#.#",
            "##.##",
            "#...#",
            "##.##",
            "#.#.#",
        ),
        pagne(
            "Vagues de la cour",
            Dye.ADIRE,
            "#...#",
            ".....",
            "..#..",
            ".###.",
            "##.##",
        ),
    )
