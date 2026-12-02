package dev.kevin.kevpagne.game

import dev.kevin.kevpagne.domain.campaign.Feature
import dev.kevin.kevpagne.domain.campaign.Lesson
import dev.kevin.kevpagne.domain.model.Fault
import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.session.Hint

/** Ce qu'on joue : un niveau de la route, ou le pagne du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Nom du pagne, qui rejoint la collection (aucun pour une grille sans nom). */
        val name: PagneName?,
        /** Cases teintes du pagne et aide utilisée : la phrase de victoire les nomme. */
        val cells: Int,
        val hints: Int,
        /** Vrai si rien n'a été effacé ni annulé. */
        val clean: Boolean,
        /** Niveaux restants avant le prochain coffre (route seulement). */
        val toChest: Int,
        /** Atelier dont le coffre vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce pagne du jour, ou 0 sur la route. */
        val streak: Int,
    ) : Overlay
}

/**
 * Le geste que montre la main du tutoriel : glisser de la case [from] à la case [to] avec la marque
 * [mark]. Si [switchTool], il faut d'abord changer d'outil : la main touche le sélecteur.
 */
data class Pointer(
    val from: Int,
    val to: Int,
    val mark: Mark,
    val switchTool: Boolean = false,
)

data class GameUiState(
    val mode: GameMode,
    val game: GameState,
    /** Outil en main : teindre ou croiser. */
    val tool: Mark = Mark.FILL,
    val canUndo: Boolean = false,
    /** Règles enfreintes en ce moment, chacune avec sa ligne, expliquées sous le plateau. */
    val faults: List<Fault> = emptyList(),
    val hint: Hint? = null,
    val lesson: Lesson? = null,
    /** Geste montré par la main du tutoriel. */
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
    /** Lignes dont l'indice est respecté : le compteur en haut de l'écran. */
    val done: Int = 0,
) {
    val total: Int get() = game.level.lines.size
}

sealed interface GameEvent {
    /** Un trait du doigt de la case [from] à la case [to] (la même pour un simple toucher). */
    data class Stroke(
        val from: Int,
        val to: Int,
    ) : GameEvent

    /** Choisir l'outil (teindre ou croiser). */
    data class ToolChosen(
        val tool: Mark,
    ) : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du plateau (fournis par l'appli, muets en test). */
interface BoardFeedback {
    /** Des cases se teignent ; [step] est la longueur du trait. */
    fun fill(step: Int)

    fun cross()

    fun erase()

    /** Une ligne respecte son indice ; [step] : lignes justes, pour faire monter la note. */
    fun line(step: Int)

    /** Une ligne vient d'enfreindre son indice. */
    fun fault()

    fun tool()

    fun undo()

    fun hint()

    fun win()

    object Silent : BoardFeedback {
        override fun fill(step: Int) = Unit

        override fun cross() = Unit

        override fun erase() = Unit

        override fun line(step: Int) = Unit

        override fun fault() = Unit

        override fun tool() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit
    }
}
