package dev.kevin.kevpagne.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android, au doigt : accueil, premier niveau gagné en un glisser, ligne
 * fautive annulée, croix posée, retour système (pause), reprise après fermeture, indice, collection et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevpagne", 0)
            .edit()
            .clear()
            // La CI tourne en anglais : le parcours se joue dans la langue d'origine du jeu.
            .putString(LanguagePreference.KEY, AppLanguage.FRENCH.code)
            .commit()
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Les traits de la solution : une suite de cases teintes par trait, rangée après rangée. */
    private fun moves(number: Int): List<Pair<Int, Int>> {
        val level = Campaign.level(number)
        return (0 until level.height).flatMap { y ->
            val row = (0 until level.width).map { level.index(it, y) }
            buildList {
                var start = -1
                row.forEachIndexed { i, cell ->
                    if (level.solution[cell] && start < 0) start = i
                    if (level.solution[cell] && (i == row.lastIndex || !level.solution[row[i + 1]])) {
                        add(row[start] to cell)
                        start = -1
                    }
                }
            }
        }
    }

    /** Glisse le doigt de la case [from] à la case [to] sur le plateau (ou la touche si c'est la même). */
    private fun stroke(
        from: Int,
        to: Int,
    ) {
        rule.waitTag("case-$from")
        val board = rule.onNodeWithTag("plateau").fetchSemanticsNode().boundsInRoot
        val start =
            rule
                .onNodeWithTag("case-$from")
                .fetchSemanticsNode()
                .boundsInRoot.center - board.topLeft
        val end =
            rule
                .onNodeWithTag("case-$to")
                .fetchSemanticsNode()
                .boundsInRoot.center - board.topLeft
        rule.onNodeWithTag("plateau").performTouchInput { if (from == to) click(start) else swipe(start, end, SWIPE_MS) }
        rule.waitForIdle()
    }

    private fun win(
        number: Int,
        list: List<Pair<Int, Int>> = moves(number),
    ) {
        list.forEach { (a, b) -> stroke(a, b) }
        rule.waitTag("victoire")
    }

    private fun next() {
        rule.tap("suivant")
        rule.waitGone("victoire")
    }

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le plateau. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("case-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        win(1)
        capture("03-victoire")
        next()

        // Niveau 2 : toute la première rangée teinte, c'est trop pour son indice ; elle s'explique, on annule.
        val width = Campaign.level(2).width
        stroke(0, width - 1)
        capture("04-ligne-fautive")
        rule.tap("annuler")
        win(2)
        next()

        // Niveau 3 : la croix marque une case vide, puis on reprend la teinture.
        rule.tap("outil-croix")
        val level3 = Campaign.level(LAST_LESSON - 1)
        val blank = (0 until level3.size).first { !level3.solution[it] }
        stroke(blank, blank)
        capture("05-croix")
        rule.tap("outil-teinte")
        win(LAST_LESSON - 1)
        next()
        win(LAST_LESSON)
        next()
        win(LAST_LESSON + 1)
        next()

        // Niveau 6 : un trait, retour système (pause), puis l'appli se ferme et reprend la partie.
        val six = moves(LAST_LESSON + 2)
        stroke(six.first().first, six.first().second)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("06-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("07-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        rule.tap("indice")
        capture("08-reprise-indice")
        win(LAST_LESSON + 2, six.drop(1))
        capture("09-victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Collection et réglages.
        rule.tap("collection")
        rule.waitTag("ecran-collection")
        capture("10-collection")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val SWIPE_MS = 250L
    }
}
