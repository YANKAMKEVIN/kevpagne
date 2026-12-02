package dev.kevin.kevpagne.game

import dev.kevin.kevpagne.FakeProgressRepository
import dev.kevin.kevpagne.domain.campaign.Daily
import dev.kevin.kevpagne.domain.campaign.Feature
import dev.kevin.kevpagne.domain.campaign.Lesson
import dev.kevin.kevpagne.domain.model.DailyProgress
import dev.kevin.kevpagne.domain.model.Fault
import dev.kevin.kevpagne.domain.model.FaultKind
import dev.kevin.kevpagne.domain.model.Figure
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Progress
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.session.Hint
import dev.kevin.kevpagne.domain.session.SavedRun
import dev.kevin.kevpagne.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevpagne.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevpagne.domain.usecase.RecordWinUseCase
import dev.kevin.kevpagne.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevpagne.domain.usecase.SaveRunUseCase
import dev.kevin.kevpagne.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun fill(step: Int) = log.add("fill$step").let { }

    override fun cross() = log.add("cross").let { }

    override fun erase() = log.add("erase").let { }

    override fun line(step: Int) = log.add("line$step").let { }

    override fun fault() = log.add("fault").let { }

    override fun tool() = log.add("tool").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }
}

/** Les traits qui teignent le motif : une suite de chaque rangée à la fois. */
private fun Level.solutionStrokes(): List<Pair<Int, Int>> =
    (0 until height).flatMap { y ->
        val runs = ArrayList<Pair<Int, Int>>()
        var x = 0
        while (x < width) {
            if (solution[index(x, y)]) {
                val start = x
                while (x + 1 < width && solution[index(x + 1, y)]) x++
                runs += index(start, y) to index(x, y)
            }
            x++
        }
        runs
    }

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.stroke(
        c: GameController,
        from: Int,
        to: Int = from,
    ) {
        c.onEvent(GameEvent.Stroke(from, to))
        settle()
    }

    /** Teint ce qui manque du motif, suite par suite, en partant de la première case encore libre. */
    private fun TestScope.solve(c: GameController) {
        for ((from, to) in c.level.solutionStrokes()) {
            val start =
                (from..to).firstOrNull {
                    c.state.value.game
                        .mark(it) == Mark.EMPTY
                } ?: continue
            stroke(c, start, to)
        }
    }

    private fun at(number: Int) = FakeProgressRepository(Progress(level = number, stars = List(number - 1) { 3 }))

    @Test
    fun `le premier niveau montre le geste et se gagne en un glisser`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertEquals(Lesson.DRAG, c.state.value.lesson)
            assertEquals(Pointer(10, 14, Mark.FILL), c.state.value.pointAt)
            assertEquals(Feature.BIG_CLOTH, c.state.value.upcoming)
            assertEquals(4, c.state.value.done)
            assertEquals(10, c.state.value.total)
            stroke(c, 10, 14)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(5, won.cells)
            assertEquals(PagneName.Drawn(Figure.FIRST_THREAD), won.name)
            assertTrue(won.clean)
            assertEquals(10, c.state.value.done)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("fill5", "line5", "line6", "line7", "line8", "line9", "line10", "win"), feedback.log)
            // Plus rien ne bouge sous la fenêtre.
            c.onEvent(GameEvent.RestartClicked)
            c.onEvent(GameEvent.UndoClicked)
            c.onEvent(GameEvent.HintClicked)
            stroke(c, 0)
            assertEquals(Status.WON, c.state.value.game.status)
        }

    @Test
    fun `la lecon des croix montre d'abord l'outil puis la ligne vide`() =
        runTest {
            val c = controller(GameMode.Route(3), at(3))
            assertEquals(Lesson.CROSS, c.state.value.lesson)
            assertEquals(Pointer(5, 9, Mark.CROSS, switchTool = true), c.state.value.pointAt)
            c.onEvent(GameEvent.ToolChosen(Mark.CROSS))
            settle()
            assertEquals(Mark.CROSS, c.state.value.tool)
            assertEquals(Pointer(5, 9, Mark.CROSS), c.state.value.pointAt)
            stroke(c, 5, 9)
            assertEquals(listOf("tool", "cross"), feedback.log)
            assertEquals(
                Mark.CROSS,
                c.state.value.game
                    .mark(7),
            )
            // Choisir l'outil déjà en main, ou « vide », ne fait rien.
            c.onEvent(GameEvent.ToolChosen(Mark.CROSS))
            c.onEvent(GameEvent.ToolChosen(Mark.EMPTY))
            assertEquals(listOf("tool", "cross"), feedback.log)
        }

    @Test
    fun `une ligne fautive est montree avec sa raison puis annulee`() =
        runTest {
            val repo = at(2)
            val c = controller(GameMode.Route(2), repo)
            // Niveau 2 : la croisée. La rangée du haut n'a qu'une case teinte : en teindre trois est une faute.
            stroke(c, 0, 2)
            assertEquals(
                Fault(Line.row(0), FaultKind.TOO_MANY),
                c.state.value.faults
                    .first(),
            )
            assertTrue("fault" in feedback.log)
            assertTrue(c.scene.line(Line.row(0), currentTime).fault < 1f)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(emptyList(), c.state.value.faults)
            assertEquals("undo", feedback.log.last())
            assertNull(repo.progress.value.run)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertFalse(won.clean)
        }

    @Test
    fun `chaque trait est sauvegarde et la partie reprend`() =
        runTest {
            val repo = at(2)
            val c = controller(GameMode.Route(2), repo)
            stroke(c, 10, 14)
            assertEquals(SavedRun(listOf(Stroke(Mark.FILL, listOf(10, 11, 12, 13, 14)))), repo.progress.value.run)
            val again = controller(GameMode.Route(2), repo)
            assertEquals(
                Mark.FILL,
                again.state.value.game
                    .mark(12),
            )
            assertTrue(again.state.value.canUndo)
            assertEquals(1f, again.scene.cell(12, currentTime).progress)
            // La partie en cours d'un autre niveau n'est pas reprise.
            assertFalse(controller(GameMode.Route(1), repo).state.value.canUndo)
        }

    @Test
    fun `l'indice explique sans jouer et coute une etoile`() =
        runTest {
            val repo = at(2)
            val c = controller(GameMode.Route(2), repo)
            c.onEvent(GameEvent.HintClicked)
            settle()
            assertIs<Hint.Deduce>(c.state.value.hint)
            assertEquals(0, c.state.value.game.fills)
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.HintClicked)
            settle()
            stroke(c, 10, 14)
            assertNull(c.state.value.hint)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.hints,
            )
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(2, won.stars)
            assertEquals(2, won.hints)
            assertEquals(listOf(3, 2), repo.progress.value.stars)
        }

    @Test
    fun `glisser depuis une case teinte efface`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2))
            stroke(c, 10, 14)
            stroke(c, 11, 13)
            assertEquals(
                Mark.EMPTY,
                c.state.value.game
                    .mark(12),
            )
            assertEquals(
                Mark.FILL,
                c.state.value.game
                    .mark(10),
            )
            assertEquals("erase", feedback.log.last())
            // Un trait hors de la grille est ignoré.
            stroke(c, -1, 3)
            stroke(c, 0, 99)
            assertEquals(2, c.state.value.game.fills)
        }

    @Test
    fun `recommencer efface tout et la partie sauvegardee`() =
        runTest {
            val repo = at(2)
            val c = controller(GameMode.Route(2), repo)
            stroke(c, 10, 14)
            c.onEvent(GameEvent.RestartClicked)
            settle()
            assertEquals(0, c.state.value.game.fills)
            assertNull(repo.progress.value.run)
            assertFalse(c.state.value.canUndo)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertFalse("undo" in feedback.log)
        }

    @Test
    fun `la pause s'ouvre et se referme sans toucher au plateau`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            stroke(c, 10, 14)
            c.onEvent(GameEvent.ToolChosen(Mark.CROSS))
            assertEquals(0, c.state.value.game.fills)
            assertEquals(Mark.FILL, c.state.value.tool)
            c.onEvent(GameEvent.HintClicked)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre et annonce la nouveaute`() =
        runTest {
            val repo = at(10)
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.pointAt)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.BIG_CLOTH, won.unlocks)
            assertEquals(11, repo.progress.value.level)
            assertTrue(won.title in 0 until GameController.VICTORY_TITLES)
        }

    @Test
    fun `apres la route il n'y a plus de coffre ni de nouveaute`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 70, stars = List(69) { 1 }))
            val c = controller(GameMode.Route(70), repo)
            assertNull(c.state.value.upcoming)
            solve(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
            assertNull(won.unlocks)
        }

    @Test
    fun `le pagne du jour garde sa partie et fait avancer la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(lastWin = day - 1, streak = 2, bestStreak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val strokes = Daily.level(day).solutionStrokes()
            stroke(c, strokes.first().first, strokes.first().second)
            assertEquals(day, repo.progress.value.daily.runDay)
            assertEquals(
                1,
                repo.progress.value.daily.run
                    ?.moves
                    ?.size,
            )
            val again = controller(GameMode.Daily(day), repo)
            assertTrue(again.state.value.canUndo)
            strokes.drop(1).forEach { (from, to) -> stroke(again, from, to) }
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(3, repo.progress.value.daily.streak)
            assertNull(repo.progress.value.daily.run)
            assertEquals(1, repo.progress.value.level)
            // La partie d'hier n'est pas reprise aujourd'hui.
            val old = SavedRun(listOf(Stroke(Mark.FILL, listOf(0))))
            val stale = FakeProgressRepository(Progress(daily = DailyProgress(runDay = day - 1, run = old)))
            assertFalse(controller(GameMode.Daily(day), stale).state.value.canUndo)
        }

    @Test
    fun `la victoire attend la vague de couleur et les sons suivent la scene`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.Stroke(14, 10))
            advanceTimeBy(10)
            assertEquals(Status.WON, c.state.value.game.status)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(listOf("fill5"), feedback.log)
            assertTrue(c.scene.isAnimating(currentTime))
            advanceTimeBy(c.scene.settleAt - currentTime)
            // Animations finies : la grille résolue reste seule à l'écran un moment.
            advanceTimeBy(Timing().solvedHoldMs - 1)
            assertEquals(Overlay.None, c.state.value.overlay)
            advanceTimeBy(2)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals("win", feedback.log.last())
            assertTrue(c.scene.cell(0, currentTime).dye >= 1f)
        }

    @Test
    fun `annuler anime les cases qui reviennent`() =
        runTest {
            val c = controller(GameMode.Route(2), at(2), Timing())
            stroke(c, 10, 14)
            c.onEvent(GameEvent.UndoClicked)
            runCurrent()
            val pose = c.scene.cell(12, currentTime + 10)
            assertEquals(Mark.FILL, pose.from)
            assertEquals(Mark.EMPTY, pose.to)
            assertTrue(pose.progress < 1f)
        }
}
