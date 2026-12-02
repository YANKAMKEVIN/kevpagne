package dev.kevin.kevpagne.game

import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.domain.campaign.Daily
import dev.kevin.kevpagne.domain.campaign.Feature
import dev.kevin.kevpagne.domain.campaign.Lesson
import dev.kevin.kevpagne.domain.model.GameState
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.domain.session.GameSession
import dev.kevin.kevpagne.domain.session.Hints
import dev.kevin.kevpagne.domain.session.SavedRun
import dev.kevin.kevpagne.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpagne.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevpagne.domain.usecase.RecordWinUseCase
import dev.kevin.kevpagne.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevpagne.domain.usecase.SaveRunUseCase
import dev.kevin.kevpagne.scene.BoardScene
import dev.kevin.kevpagne.scene.Cue
import dev.kevin.kevpagne.scene.CueKind
import dev.kevin.kevpagne.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul des indices et du geste du tutoriel. */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il change les gestes en traits, programme la scène animée
 * et les sons, sauvegarde à chaque trait, montre les lignes fautives et présente la victoire une fois
 * la vague de couleur finie.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    val level: Level
    private val session: GameSession
    val scene: BoardScene
    private val mutable: MutableStateFlow<GameUiState>
    private var outcome: Job? = null
    private var analysis: Job? = null

    val state: StateFlow<GameUiState>

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun?
        when (mode) {
            is GameMode.Route -> {
                level = Campaign.level(mode.number)
                saved = progress.run.takeIf { mode.number == progress.level }
            }
            is GameMode.Daily -> {
                level = Daily.level(mode.day)
                saved = progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        }
        session = GameSession(level, saved ?: SavedRun())
        scene = BoardScene(level, deps.timing).also { it.reset(session.state) }
        mutable = MutableStateFlow(snapshot(GameUiState(mode, session.state)))
        state = mutable.asStateFlow()
        analyse()
    }

    fun onEvent(event: GameEvent) {
        when (event) {
            is GameEvent.Stroke -> play(event.from, event.to)
            is GameEvent.ToolChosen -> choose(event.tool)
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun play(
        from: Int,
        to: Int,
    ) {
        if (state.value.overlay != Overlay.None || from !in 0 until level.size || to !in 0 until level.size) return
        val stroke = Rules.plan(session.state, Rules.path(level, from, to), state.value.tool) ?: return
        val before = session.state
        val result = session.paint(stroke) as? MoveResult.Moved ?: return
        sound(scene.apply(result, deps.clock(), Rules.doneLines(result.state)))
        warnNewFaults(before, result.state)
        save()
        mutable.update { snapshot(it).copy(hint = null) }
        if (result.state.status == Status.WON) won() else analyse()
    }

    private fun choose(tool: Mark) {
        if (tool == Mark.EMPTY || tool == state.value.tool || state.value.overlay != Overlay.None) return
        deps.feedback.tool()
        mutable.update { it.copy(tool = tool) }
        analyse()
    }

    private fun undo() {
        if (state.value.overlay != Overlay.None) return
        val before = session.undo() ?: return
        val now = deps.clock()
        for (cell in 0 until level.size) {
            if (before.marks[cell] != session.state.marks[cell]) scene.change(cell, before.marks[cell], session.state.marks[cell], now)
        }
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(hint = null) }
        analyse()
    }

    private fun restart() {
        if (session.state.status == Status.WON) return
        outcome?.cancel()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val current = session.state
        scope.launch {
            val hint = withContext(deps.solver) { Hints.hintFor(current) }
            if (session.state !== current) return@launch
            mutable.update { it.copy(hint = hint) }
        }
    }

    /** Une ligne qui devient fautive tremble et se fait entendre, une seule fois. */
    private fun warnNewFaults(
        before: GameState,
        after: GameState,
    ) {
        val old = Rules.faults(before).map { it.line }.toSet()
        val fresh = Rules.faults(after).filter { it.line !in old }
        if (fresh.isEmpty()) return
        val now = deps.clock()
        fresh.forEach { scene.fault(it.line, now) }
        deps.feedback.fault()
    }

    /** Pendant le tutoriel, cherche en arrière-plan le prochain geste à montrer du doigt. */
    private fun analyse() {
        analysis?.cancel()
        val lesson = lesson()
        if (session.state.status != Status.PLAYING || lesson == null) return
        val current = session.state
        val tool = state.value.tool
        val prefer = if (lesson == Lesson.CROSS) Mark.CROSS else null
        analysis =
            scope.launch {
                val hint = withContext(deps.solver) { Hints.hintFor(current, prefer) }
                if (session.state !== current) return@launch
                mutable.update { it.copy(pointAt = Pointers.of(level, hint, tool)) }
            }
    }

    private fun won() {
        val stars = session.stars()
        val seed = (mode as? GameMode.Route)?.number ?: ((mode as GameMode.Daily).day % VICTORY_TITLES).toInt()
        val base =
            Overlay.Won(
                stars = stars,
                title = (seed * TITLE_STEP + stars) % VICTORY_TITLES,
                name = level.name,
                cells = level.filled,
                hints = session.hints,
                clean = session.isClean(),
                toChest = 0,
                chest = -1,
                unlocks = null,
                streak = 0,
            )
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    base.copy(
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    base.copy(
                        streak =
                            deps
                                .observeProgress()
                                .value.daily.streak,
                    )
                }
            }
        scene.celebrate(scene.settleAt.coerceAtLeast(deps.clock()))
        outcome?.cancel()
        outcome =
            scope.launch {
                // On savoure la grille résolue un instant avant que la fenêtre ne la recouvre.
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0) + deps.timing.solvedHoldMs)
                deps.feedback.win()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun sound(cues: List<Cue>) {
        scope.launch {
            for (cue in cues) {
                delay((cue.at - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_CUE_DELAY))
                when (cue.kind) {
                    CueKind.FILL -> deps.feedback.fill(cue.step)
                    CueKind.CROSS -> deps.feedback.cross()
                    CueKind.ERASE -> deps.feedback.erase()
                    CueKind.LINE -> deps.feedback.line(cue.step)
                }
            }
        }
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            faults = Rules.faults(session.state),
            lesson = lesson(),
            upcoming = upcoming(),
            pointAt = null,
            done = Rules.doneLines(session.state),
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_CUE_DELAY = 5_000L
    }
}
