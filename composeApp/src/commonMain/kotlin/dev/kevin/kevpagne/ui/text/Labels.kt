package dev.kevin.kevpagne.ui.text

import dev.kevin.kevpagne.domain.campaign.Feature
import dev.kevin.kevpagne.domain.campaign.Lesson
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.feature_big_cloth
import dev.kevin.kevpagne.resources.feature_chains
import dev.kevin.kevpagne.resources.feature_grand_cloth
import dev.kevin.kevpagne.resources.lesson_clues
import dev.kevin.kevpagne.resources.lesson_cross
import dev.kevin.kevpagne.resources.lesson_drag
import dev.kevin.kevpagne.resources.lesson_overlap
import dev.kevin.kevpagne.resources.stage_0
import dev.kevin.kevpagne.resources.stage_1
import dev.kevin.kevpagne.resources.stage_2
import dev.kevin.kevpagne.resources.stage_3
import dev.kevin.kevpagne.resources.stage_4
import dev.kevin.kevpagne.resources.stage_5
import dev.kevin.kevpagne.resources.win_title_0
import dev.kevin.kevpagne.resources.win_title_1
import dev.kevin.kevpagne.resources.win_title_2
import dev.kevin.kevpagne.resources.win_title_3
import dev.kevin.kevpagne.resources.win_title_4
import dev.kevin.kevpagne.resources.win_title_5
import dev.kevin.kevpagne.resources.win_title_6
import dev.kevin.kevpagne.resources.win_title_7
import org.jetbrains.compose.resources.StringResource

/** Nom d'un atelier de tissage (un monde de dix pagnes). */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté du métier. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.BIG_CLOTH -> Res.string.feature_big_cloth
            Feature.CHAINS -> Res.string.feature_chains
            Feature.GRAND_CLOTH -> Res.string.feature_grand_cloth
        }

/** La règle qu'apprend un niveau du tutoriel, une à la fois. */
val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.DRAG -> Res.string.lesson_drag
            Lesson.CLUES -> Res.string.lesson_clues
            Lesson.CROSS -> Res.string.lesson_cross
            Lesson.OVERLAP -> Res.string.lesson_overlap
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
