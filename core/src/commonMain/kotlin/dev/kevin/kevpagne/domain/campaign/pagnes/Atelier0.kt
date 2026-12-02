package dev.kevin.kevpagne.domain.campaign.pagnes

import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Family
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Place

/** Atelier 1 (teinture adire) : figé par `outils/FigerPagnes`, ne pas modifier à la main. */
internal val ATELIER_0: List<Level> =
    listOf(
        Handmade.TUTORIAL[0],
        Handmade.TUTORIAL[1],
        Handmade.TUTORIAL[2],
        Handmade.TUTORIAL[3],
        pagne(
            Family.SEEDS,
            Place.HILLS,
            Dye.ADIRE,
            "#...#",
            "..#..",
            "#####",
            "..#..",
            "#...#",
        ),
        pagne(
            Family.CHECKER,
            Place.ELDERS,
            Dye.ADIRE,
            "##.##",
            "##.##",
            "..#..",
            "##.##",
            "##.##",
        ),
        pagne(
            Family.WAVES,
            Place.WEAVERS,
            Dye.ADIRE,
            ".###.",
            "#####",
            "##.##",
            ".....",
            ".....",
        ),
        pagne(
            Family.DIAMOND,
            Place.HILLS,
            Dye.ADIRE,
            "#.#.#",
            "..#..",
            "##.##",
            "..#..",
            "#.#.#",
        ),
        pagne(
            Family.SEEDS,
            Place.MARKET,
            Dye.ADIRE,
            "#.#.#",
            "##.##",
            "#...#",
            "##.##",
            "#.#.#",
        ),
        pagne(
            Family.WAVES,
            Place.COURTYARD,
            Dye.ADIRE,
            "#...#",
            ".....",
            "..#..",
            ".###.",
            "##.##",
        ),
    )
