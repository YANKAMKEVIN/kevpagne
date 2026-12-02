package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.domain.campaign.Daily
import dev.kevin.kevpagne.domain.campaign.Feature
import dev.kevin.kevpagne.domain.campaign.Lesson
import dev.kevin.kevpagne.domain.campaign.pagnes.Handmade
import dev.kevin.kevpagne.domain.campaign.pagnes.Pagnes
import dev.kevin.kevpagne.domain.generator.Difficulty
import dev.kevin.kevpagne.domain.model.Dye
import dev.kevin.kevpagne.domain.model.Figure
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.domain.session.Hint
import dev.kevin.kevpagne.domain.session.HintReason
import dev.kevin.kevpagne.domain.session.Hints
import dev.kevin.kevpagne.domain.solver.Solver
import dev.kevin.kevpagne.paint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    private val levels: List<Level> by lazy { (1..Campaign.LEVELS).map(Campaign::level) }

    @Test
    fun `les soixante pagnes se resolvent ligne par ligne sans deviner`() {
        assertEquals(Campaign.LEVELS, Pagnes.ALL.size)
        for ((index, level) in levels.withIndex()) {
            val number = index + 1
            // La déduction seule remplit toute la grille et retrouve le motif : solution unique, sans pari.
            assertTrue(Solver.isFair(level), "niveau $number « ${level.name} »")
            val side = Campaign.SIDES[Campaign.stage(number)]
            assertEquals(side to side, level.width to level.height, "niveau $number")
            assertEquals(Campaign.dye(number), level.dye, "niveau $number")
            assertNotNull(level.name, "niveau $number")
        }
    }

    @Test
    fun `chaque pagne a son nom et son motif propres`() {
        assertEquals(levels.size, levels.map { it.solution }.toSet().size)
        for (stage in 0 until Campaign.STAGES) {
            val names = levels.subList(stage * Campaign.STAGE, (stage + 1) * Campaign.STAGE).map { it.name }
            assertEquals(names.size, names.toSet().size, "atelier $stage : $names")
        }
    }

    @Test
    fun `chaque figure dessinee nomme un seul pagne fait main`() {
        val drawn = (Handmade.TUTORIAL + Handmade.FIGURES).map { it.name }
        assertEquals(Figure.entries.map { PagneName.Drawn(it) }, drawn)
    }

    @Test
    fun `le premier niveau se gagne en un geste`() {
        val level = Campaign.level(1)
        assertEquals(Lesson.DRAG, Campaign.lesson(1))
        val start = Rules.initial(level)
        val hint = assertIs<Hint.Deduce>(Hints.hintFor(start))
        assertEquals(HintReason.FULL_LINE, hint.reason)
        // Un seul glisser le long de la rangée indiquée suffit à gagner.
        val stroke = Rules.plan(start, Rules.path(level, hint.cells.first(), hint.cells.last()), Mark.FILL)!!
        assertEquals(Status.WON, start.paint(stroke.mark, *stroke.cells.toIntArray()).status)
    }

    @Test
    fun `chaque lecon arrive une fois dans l'ordre et s'apprend en jouant`() {
        assertEquals(listOf(Lesson.DRAG, Lesson.CLUES, Lesson.CROSS, Lesson.OVERLAP, null), (1..5).map(Campaign::lesson))
        assertEquals(Handmade.TUTORIAL, levels.take(4))
        // La leçon des croix a des lignes à 0 ; celle du recouvrement commence par une ligne pleine puis recouvre.
        assertTrue(Campaign.level(3).rows.any { it.isEmpty() })
        val cross = assertIs<Hint.Deduce>(Hints.hintFor(Rules.initial(Campaign.level(3)), prefer = Mark.CROSS))
        assertEquals(HintReason.EMPTY_LINE, cross.reason)
        val heart = Campaign.level(4)
        assertTrue(heart.columns.any { it == listOf(4) })
    }

    @Test
    fun `un atelier figuratif ouvre chaque atelier`() {
        for (stage in 1 until Campaign.STAGES) assertEquals(Handmade.FIGURES[stage - 1], levels[stage * Campaign.STAGE])
    }

    @Test
    fun `la difficulte monte d'atelier en atelier`() {
        val byStage =
            (0 until Campaign.STAGES).map { stage ->
                levels.subList(stage * Campaign.STAGE, (stage + 1) * Campaign.STAGE).map(Difficulty::score).average()
            }
        for (i in 1 until byStage.size) assertTrue(byStage[i] > byStage[i - 1], "ateliers ${i - 1} et $i : $byStage")
    }

    @Test
    fun `les niveaux corses sont plus durs que leurs voisins`() {
        val hard = (1..Campaign.LEVELS).filter(Campaign::isHard)
        assertEquals(listOf(10, 15, 20, 25, 30, 35, 40, 45, 50, 55, 60), hard)
        for (number in hard) {
            val score = Difficulty.score(Campaign.level(number))
            assertTrue(score > Difficulty.score(Campaign.level(number - 1)), "niveau $number")
            // Le répit d'après, sauf quand il ouvre un atelier plus grand : la grille grandit, c'est un nouveau départ.
            val opensStage = number % Campaign.STAGE == 0
            if (number < Campaign.LEVELS && !opensStage) {
                assertTrue(score > Difficulty.score(Campaign.level(number + 1)), "niveau $number")
            }
        }
    }

    @Test
    fun `la route continue sans fin avec des pagnes justes`() {
        for (number in listOf(61, 62, 65, 70)) {
            val level = Campaign.level(number)
            assertTrue(Solver.isFair(level), "niveau $number")
            assertEquals(Campaign.SIDES.last(), level.width)
            assertEquals(level, Campaign.level(number))
        }
        assertEquals(Campaign.STAGES - 1, Campaign.stage(200))
        assertEquals(Dye.entries[(61 - 1) % Dye.entries.size], Campaign.dye(61))
        assertFailsWith<IllegalArgumentException> { Campaign.level(0) }
    }

    @Test
    fun `le pagne du jour est le meme pour tous et change chaque jour`() {
        val today = Daily.level(20_800)
        assertEquals(today, Daily.level(20_800))
        assertFalse(today == Daily.level(20_801))
        assertTrue(Solver.isFair(today))
        assertTrue(Difficulty.score(today) >= 40)
        assertEquals(3, Daily.nextStreak(20_800, 20_799, 2))
        assertEquals(2, Daily.nextStreak(20_800, 20_800, 2))
        assertEquals(1, Daily.nextStreak(20_800, 20_700, 9))
        assertEquals(4, Daily.liveStreak(20_800, 20_799, 4))
        assertEquals(0, Daily.liveStreak(20_800, 20_797, 4))
    }

    @Test
    fun `les nouveautes et les coffres sont annonces a l'avance`() {
        assertEquals(Feature.BIG_CLOTH, Campaign.unlockedAt(11))
        assertEquals(Feature.CHAINS, Campaign.unlockedAt(21))
        assertNull(Campaign.unlockedAt(12))
        assertEquals(Campaign.SIDES[1], Campaign.level(Feature.BIG_CLOTH.level).width)
        assertTrue(Campaign.level(Feature.GRAND_CLOTH.level).width >= 9)
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(0, Campaign.chests(9))
        assertEquals(6, Campaign.chests(75))
    }

    @Test
    fun `un pagne se gagne en teignant tout son motif`() {
        for (number in listOf(5, 33, 60)) {
            val level = Campaign.level(number)
            val cells = level.solution.indices.filter { level.solution[it] }
            val state = Rules.initial(level).paint(Mark.FILL, *cells.toIntArray())
            assertEquals(Status.WON, state.status, "niveau $number")
            assertTrue(Rules.faults(state).isEmpty())
            assertEquals(level.lines.size, Rules.doneLines(state))
            assertEquals(level.height, level.lines.count { !it.vertical })
            assertTrue(level.lines.contains(Line.column(level.width - 1)))
        }
    }
}
