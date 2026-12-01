package dev.kevin.kevpagne.presentation.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevpagne.game.GameController
import dev.kevin.kevpagne.game.GameDeps
import dev.kevin.kevpagne.game.GameEvent
import dev.kevin.kevpagne.game.GameMode
import dev.kevin.kevpagne.game.GameUiState
import dev.kevin.kevpagne.game.Overlay
import dev.kevin.kevpagne.presentation.GameClock
import dev.kevin.kevpagne.presentation.feedback.GameFeedback
import dev.kevin.kevpagne.presentation.navigation.AppNavigator
import dev.kevin.kevpagne.presentation.navigation.Route
import dev.kevin.kevpagne.scene.BoardScene
import kotlinx.coroutines.flow.StateFlow

/** Une partie à l'écran : le déroulé vit dans [GameController] (Kotlin pur), ici la navigation. */
class GameViewModel(
    mode: GameMode,
    deps: GameDeps,
    private val navigator: AppNavigator,
    private val feedback: GameFeedback,
    private val clock: GameClock,
) : ViewModel() {
    private val controller = GameController(mode, deps, viewModelScope)

    val state: StateFlow<GameUiState> = controller.state

    val scene: BoardScene get() = controller.scene

    fun now(): Long = clock.now()

    fun onEvent(event: GameEvent) {
        when (event) {
            GameEvent.NextClicked -> next()
            GameEvent.HomeClicked -> navigator.home()
            else -> controller.onEvent(event)
        }
    }

    /** Retour système : ouvre la pause, ou la referme. */
    fun onBack() {
        when (state.value.overlay) {
            Overlay.None -> controller.onEvent(GameEvent.PauseClicked)
            Overlay.Pause -> controller.onEvent(GameEvent.ResumeClicked)
            else -> navigator.home()
        }
    }

    fun starShown(index: Int) = feedback.star(index)

    fun chestShown() = feedback.chest()

    private fun next() {
        val mode = controller.mode
        if (mode is GameMode.Route && state.value.overlay is Overlay.Won) {
            navigator.replace(Route.Game(GameMode.Route(mode.number + 1)))
        } else {
            navigator.home()
        }
    }
}
