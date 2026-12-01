package dev.kevin.kevpagne.presentation.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Progress
import dev.kevin.kevpagne.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpagne.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Un pagne de la collection : son motif, montré en couleurs une fois tissé. */
data class PagneCard(
    val number: Int,
    val level: Level,
    val woven: Boolean,
)

/** Un atelier de la collection : ses dix pagnes. */
data class StageCard(
    val index: Int,
    /** Pagnes tissés dans cet atelier (0..10). */
    val won: Int,
    val stars: Int,
    /** Tampon obtenu : les dix niveaux sont gagnés. */
    val stamped: Boolean,
    /** Atelier en cours. */
    val current: Boolean,
    val pagnes: List<PagneCard> = emptyList(),
)

data class AlbumUiState(
    val stages: List<StageCard> = emptyList(),
    val stars: Int = 0,
    val bestStreak: Int = 0,
    /** Pagnes tissés au-delà des six ateliers. */
    val beyond: Int = 0,
)

class AlbumViewModel(
    observeProgress: ObserveProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val progress = observeProgress()

    val state: StateFlow<AlbumUiState> =
        progress
            .map(::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(progress.value))

    fun onBack() = navigator.back()

    private fun toUiState(p: Progress): AlbumUiState {
        val stages =
            (0 until Campaign.STAGES).map { i ->
                val from = i * Campaign.STAGE
                val won = (p.won - from).coerceIn(0, Campaign.STAGE)
                StageCard(
                    index = i,
                    won = won,
                    stars =
                        p.stars
                            .drop(from)
                            .take(Campaign.STAGE)
                            .sum(),
                    stamped = won == Campaign.STAGE,
                    current = Campaign.stage(p.level) == i && p.level <= Campaign.LEVELS,
                    pagnes = (from + 1..from + Campaign.STAGE).map { PagneCard(it, Campaign.level(it), it <= p.won) },
                )
            }
        return AlbumUiState(stages, p.totalStars, p.daily.bestStreak, (p.won - Campaign.LEVELS).coerceAtLeast(0))
    }
}
