package dev.kevin.kevpagne

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevpagne.di.appModules
import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.domain.campaign.Daily
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.Progress
import dev.kevin.kevpagne.domain.repository.ProgressRepository
import dev.kevin.kevpagne.domain.usecase.TodayUseCase
import dev.kevin.kevpagne.presentation.AppConfig
import dev.kevin.kevpagne.presentation.home.HomeViewModel
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait), au doigt sur le plateau :
 * du premier lancement au premier coffre, avec ligne fautive annulée, changement d'outil, pause,
 * reprise, indice, pagne du jour, collection et réglages.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    /** Les traits de la solution : une suite de cases teintes par trait, rangée après rangée. */
    private fun solution(level: Level): List<Pair<Int, Int>> =
        (0 until level.height).flatMap { y ->
            val row = (0 until level.width).map { level.index(it, y) }
            buildList {
                var start = -1
                row.forEachIndexed { i, cell ->
                    if (level.solution[cell] && start < 0) start = i
                    val ends = level.solution[cell] && (i == row.lastIndex || !level.solution[row[i + 1]])
                    if (ends) {
                        add(row[start] to cell)
                        start = -1
                    }
                }
            }
        }

    /** Glisse le doigt de la case [from] à la case [to] (ou la touche si c'est la même), comme un joueur. */
    private fun ComposeUiTest.stroke(
        from: Int,
        to: Int,
    ) {
        waitTag("case-$from")
        val board = onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val start = onNodeWithTag("case-$from").fetchSemanticsNode().boundsInRoot.center - board.topLeft
        val end = onNodeWithTag("case-$to").fetchSemanticsNode().boundsInRoot.center - board.topLeft
        onNodeWithTag("plateau").performTouchInput { if (from == to) click(start) else swipe(start, end, SWIPE_MS) }
        waitForIdle()
    }

    private fun ComposeUiTest.win(
        level: Level,
        moves: List<Pair<Int, Int>> = solution(level),
    ) {
        moves.forEach { (a, b) -> stroke(a, b) }
        waitTag("victoire")
    }

    @Test
    fun `du premier lancement au premier coffre - puis pagne du jour - collection et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstLevels()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            albumAndSettings()
        }

    /**
     * Un écran, un bouton : le premier niveau se gagne en un geste montré par la main. Puis une règle
     * par niveau : lire les indices (une ligne fautive s'explique et s'annule), la croix, le chevauchement.
     */
    private fun ComposeUiTest.firstLevels() {
        waitTag("ecran-accueil")
        assertFalse(exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        waitTag("main")
        val first = solution(Campaign.level(1))
        assertEquals(1, first.size)
        stroke(first[0].first, first[0].second)
        waitTag("victoire")
        assertTrue(exists("collection-gain"))
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()

        // Niveau 2 : toute la première rangée teinte, c'est trop pour son indice ; on annule et on gagne.
        val level2 = Campaign.level(2)
        assertTrue(level2.rows[0].sum() < level2.width)
        stroke(0, level2.width - 1)
        assertTrue(exists("conseil"))
        tap("annuler")
        assertEquals(0, progress.run?.moves?.size ?: 0)
        stroke(0, level2.width - 1)
        tap("pause")
        tap("pause-recommencer")
        assertNull(progress.run)
        win(level2)
        next()

        // Niveau 3 : la croix marque une case vide, puis on reprend la teinture pour finir.
        val level3 = Campaign.level(3)
        tap("outil-croix")
        val blank = (0 until level3.size).first { !level3.solution[it] }
        stroke(blank, blank)
        assertEquals(
            Mark.CROSS,
            progress.run
                ?.moves
                ?.last()
                ?.mark,
        )
        tap("outil-teinte")
        win(level3)
        next()

        win(Campaign.level(LAST_LESSON))
        next()
        win(Campaign.level(LAST_LESSON + 1))
        next()
    }

    /** Niveau 6 : un trait, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val level = Campaign.level(LAST_LESSON + 2)
        val moves = solution(level)
        stroke(moves.first().first, moves.first().second)
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(1, progress.run?.moves?.size)
        // Le défi du jour n'ouvre qu'après le niveau DAILY_FROM.
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("annuler"))
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        assertTrue(exists("conseil"))
        win(level, moves.drop(1))
        assertTrue(exists("performance"))
        assertEquals(2, progress.stars.last())
        next()
    }

    /** Jusqu'au niveau 10 : le coffre du premier atelier s'ouvre. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in LAST_LESSON + 3..Campaign.STAGE) {
            win(Campaign.level(n))
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Pagne du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.level(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        tap("jour")
        assertTrue(exists("ecran-accueil"))
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("collection")
        waitTag("ecran-collection")
        assertTrue(exists("atelier-0"))
        assertTrue(exists("pagne-1"))
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 70 et 80 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le plateau est le deuxième écran.
            tap("jouer")
            waitTag("ecran-partie")
            assertTrue(exists("case-0"))
            assertTargets("niveau 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            waitGone("pause-fenetre")
            val first = solution(Campaign.level(1)).single()
            stroke(first.first, first.second)
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - boutons d'au moins 44 dp et trait qui porte sur les plateaux les plus denses`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2, Campaign.STAGE * 4, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("niveau $level")
                // Sur les plus grands pagnes, un trait glissé porte toujours sur les bonnes cases.
                val first = solution(Campaign.level(level)).first()
                stroke(first.first, first.second)
                assertEquals(1, progress.run?.moves?.size)
                tap("pause")
                tap("accueil")
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 8, stars = List(7) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf(
                    "jouer" to "ecran-partie",
                    "jour" to "ecran-partie",
                    "collection" to "ecran-collection",
                    "reglages" to "ecran-reglages",
                )
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val SWIPE_MS = 250L
        const val LAST_LESSON = 4
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 5.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}

/** La CI tourne en anglais : les tests d'interface fixent le français, langue d'origine du jeu. */
private fun frenchStore(): MemoryStore = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
