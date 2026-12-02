package dev.kevin.kevpagne.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevpagne.domain.model.Family
import dev.kevin.kevpagne.domain.model.Figure
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Place
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.figure_bride_heart
import dev.kevin.kevpagne.resources.figure_cowries
import dev.kevin.kevpagne.resources.figure_crossing
import dev.kevin.kevpagne.resources.figure_first_thread
import dev.kevin.kevpagne.resources.figure_hanging_nest
import dev.kevin.kevpagne.resources.figure_kasai_mask
import dev.kevin.kevpagne.resources.figure_lagoon_fish
import dev.kevin.kevpagne.resources.figure_sea_turtle
import dev.kevin.kevpagne.resources.figure_weaver_bird
import dev.kevin.kevpagne.resources.motif_checker
import dev.kevin.kevpagne.resources.motif_chevron
import dev.kevin.kevpagne.resources.motif_diamond
import dev.kevin.kevpagne.resources.motif_seeds
import dev.kevin.kevpagne.resources.motif_squares
import dev.kevin.kevpagne.resources.motif_star
import dev.kevin.kevpagne.resources.motif_stripes
import dev.kevin.kevpagne.resources.motif_waves
import dev.kevin.kevpagne.resources.pagne_plain
import dev.kevin.kevpagne.resources.place_baobab
import dev.kevin.kevpagne.resources.place_courtyard
import dev.kevin.kevpagne.resources.place_elders
import dev.kevin.kevpagne.resources.place_evening
import dev.kevin.kevpagne.resources.place_festival
import dev.kevin.kevpagne.resources.place_griot
import dev.kevin.kevpagne.resources.place_harmattan
import dev.kevin.kevpagne.resources.place_hills
import dev.kevin.kevpagne.resources.place_lagoon
import dev.kevin.kevpagne.resources.place_market
import dev.kevin.kevpagne.resources.place_morning
import dev.kevin.kevpagne.resources.place_port
import dev.kevin.kevpagne.resources.place_rain
import dev.kevin.kevpagne.resources.place_rice_fields
import dev.kevin.kevpagne.resources.place_river
import dev.kevin.kevpagne.resources.place_weavers
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Le nom d'un pagne dans la langue du joueur. Chaque motif est une phrase entière qui accueille le
 * lieu (« Losanges %1$s »), pour que chaque langue place et accorde le complément à sa façon.
 */
@Composable
fun pagneName(name: PagneName): String =
    when (name) {
        is PagneName.Drawn -> stringResource(name.figure.text)
        is PagneName.Woven -> stringResource(name.family.text, stringResource(name.place.text))
        PagneName.Plain -> stringResource(Res.string.pagne_plain)
    }

/** Titre d'un pagne figuratif dessiné à la main. */
val Figure.text: StringResource
    get() =
        when (this) {
            Figure.FIRST_THREAD -> Res.string.figure_first_thread
            Figure.CROSSING -> Res.string.figure_crossing
            Figure.COWRIES -> Res.string.figure_cowries
            Figure.BRIDE_HEART -> Res.string.figure_bride_heart
            Figure.LAGOON_FISH -> Res.string.figure_lagoon_fish
            Figure.WEAVER_BIRD -> Res.string.figure_weaver_bird
            Figure.HANGING_NEST -> Res.string.figure_hanging_nest
            Figure.SEA_TURTLE -> Res.string.figure_sea_turtle
            Figure.KASAI_MASK -> Res.string.figure_kasai_mask
        }

/** Motif d'un pagne géométrique, avec la place du lieu (`%1$s`). */
val Family.text: StringResource
    get() =
        when (this) {
            Family.DIAMOND -> Res.string.motif_diamond
            Family.CHEVRON -> Res.string.motif_chevron
            Family.SQUARES -> Res.string.motif_squares
            Family.CHECKER -> Res.string.motif_checker
            Family.STRIPES -> Res.string.motif_stripes
            Family.SEEDS -> Res.string.motif_seeds
            Family.STAR -> Res.string.motif_star
            Family.WAVES -> Res.string.motif_waves
        }

/** Lieu ou moment qui complète le nom d'un pagne géométrique. */
val Place.text: StringResource
    get() =
        when (this) {
            Place.MARKET -> Res.string.place_market
            Place.LAGOON -> Res.string.place_lagoon
            Place.GRIOT -> Res.string.place_griot
            Place.RICE_FIELDS -> Res.string.place_rice_fields
            Place.HARMATTAN -> Res.string.place_harmattan
            Place.RIVER -> Res.string.place_river
            Place.COURTYARD -> Res.string.place_courtyard
            Place.ELDERS -> Res.string.place_elders
            Place.EVENING -> Res.string.place_evening
            Place.RAIN -> Res.string.place_rain
            Place.WEAVERS -> Res.string.place_weavers
            Place.BAOBAB -> Res.string.place_baobab
            Place.FESTIVAL -> Res.string.place_festival
            Place.PORT -> Res.string.place_port
            Place.HILLS -> Res.string.place_hills
            Place.MORNING -> Res.string.place_morning
        }
