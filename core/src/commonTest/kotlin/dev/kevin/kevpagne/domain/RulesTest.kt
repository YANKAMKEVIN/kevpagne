package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.PLUS
import dev.kevin.kevpagne.domain.model.Fault
import dev.kevin.kevpagne.domain.model.FaultKind
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.paint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val start = Rules.initial(BAR)

    @Test
    fun `un trait teint ses cases et dit les lignes completees`() {
        val moved = assertIs<MoveResult.Moved>(Rules.paint(start, Stroke(Mark.FILL, listOf(10, 11, 12, 13, 14))))
        assertEquals(5, moved.state.fills)
        assertEquals(Status.WON, moved.state.status)
        // La rangée 2 et les cinq colonnes viennent d'être respectées ; les rangées vides l'étaient déjà.
        assertEquals(listOf(Line.row(2)) + (0..4).map { Line.column(it) }, moved.completed)
        assertEquals(listOf(10 to Mark.EMPTY, 11 to Mark.EMPTY, 12 to Mark.EMPTY, 13 to Mark.EMPTY, 14 to Mark.EMPTY), moved.before)
    }

    @Test
    fun `les croix ne sont jamais exigees ni ne comptent comme teinte`() {
        val crossed = start.paint(Mark.CROSS, 0, 1, 2).paint(Mark.FILL, 10, 11, 12, 13, 14)
        assertEquals(Status.WON, crossed.status)
        assertEquals(Mark.CROSS, crossed.mark(1, 0))
        val partial = start.paint(Mark.FILL, 10, 11)
        assertEquals(Status.PLAYING, partial.status)
    }

    @Test
    fun `un trait sans effet est ignore`() {
        assertEquals(MoveResult.Ignored, Rules.paint(start, Stroke(Mark.EMPTY, listOf(0, 1))))
        assertEquals(MoveResult.Ignored, Rules.paint(start, Stroke(Mark.FILL, listOf(-1, 99))))
        val won = start.paint(Mark.FILL, 10, 11, 12, 13, 14)
        assertEquals(MoveResult.Ignored, Rules.paint(won, Stroke(Mark.CROSS, listOf(0))))
    }

    @Test
    fun `la premiere case decide entre poser et effacer`() {
        val state = start.paint(Mark.FILL, 1).paint(Mark.CROSS, 3)
        // Poser : la première case prend la marque, les suivantes seulement si elles sont libres.
        assertEquals(Stroke(Mark.FILL, listOf(0, 2, 4)), Rules.plan(state, listOf(0, 1, 2, 3, 4), Mark.FILL))
        assertEquals(Stroke(Mark.FILL, listOf(3, 2)), Rules.plan(state, listOf(3, 2), Mark.FILL))
        // Effacer : partir d'une case qui porte déjà la marque de l'outil retire cette marque seulement.
        assertEquals(Stroke(Mark.EMPTY, listOf(1)), Rules.plan(state, listOf(1, 2, 3), Mark.FILL))
        assertEquals(Stroke(Mark.EMPTY, listOf(3)), Rules.plan(state, listOf(3), Mark.CROSS))
        assertNull(Rules.plan(state, emptyList(), Mark.FILL))
        assertNull(Rules.plan(state, listOf(0), Mark.EMPTY))
        assertNull(Rules.plan(state, listOf(99), Mark.FILL))
    }

    @Test
    fun `le geste suit la rangee ou la colonne de depart`() {
        assertEquals(listOf(10, 11, 12, 13), Rules.path(BAR, 10, 13))
        assertEquals(listOf(14, 13, 12), Rules.path(BAR, 14, 12))
        assertEquals(listOf(2, 7, 12, 17), Rules.path(BAR, 2, 17))
        assertEquals(listOf(22, 17), Rules.path(BAR, 22, 17))
        // En diagonale, la direction dominante l'emporte : ici trois colonnes contre une rangée.
        assertEquals(listOf(5, 6, 7, 8), Rules.path(BAR, 5, 13))
        assertEquals(listOf(7), Rules.path(BAR, 7, 7))
    }

    @Test
    fun `une ligne fautive se reconnait a ce qu'elle montre`() {
        val level = Level.parse(listOf("###.#", ".....", "#.#.#"))
        val s = Rules.initial(level)
        assertEquals(Fault(Line.row(1), FaultKind.TOO_MANY), Rules.fault(s.paint(Mark.FILL, 5), Line.row(1)))
        assertEquals(Fault(Line.row(0), FaultKind.TOO_LONG), Rules.fault(s.paint(Mark.FILL, 0, 1, 2, 3), Line.row(0)))
        val scattered = s.paint(Mark.FILL, 0, 2, 4).paint(Mark.CROSS, 1, 3)
        assertEquals(Fault(Line.row(0), FaultKind.TOO_MANY_RUNS), Rules.fault(scattered, Line.row(0)))
        // Des cases éparses qui peuvent encore former les suites ne sont pas une faute.
        assertNull(Rules.fault(s.paint(Mark.FILL, 10, 12).paint(Mark.CROSS, 11), Line.row(2)))
        assertEquals(Fault(Line.row(0), FaultKind.NO_ROOM), Rules.fault(s.paint(Mark.CROSS, 1), Line.row(0)))
        assertNull(Rules.fault(s.paint(Mark.FILL, 0), Line.row(0)))
        assertEquals(listOf(Line.row(1), Line.column(0)), Rules.faults(s.paint(Mark.FILL, 5)).map { it.line })
    }

    @Test
    fun `les lignes justes se comptent`() {
        val s = Rules.initial(PLUS)
        assertEquals(0, Rules.doneLines(s))
        // La rangée du milieu, et les colonnes de bord qui n'attendent qu'une case.
        assertEquals(3, Rules.doneLines(s.paint(Mark.FILL, 3, 4, 5)))
        assertTrue(Rules.isDone(s.paint(Mark.FILL, 3, 4, 5), Line.row(1)))
        assertEquals(6, Rules.doneLines(s.paint(Mark.FILL, 1, 3, 4, 5, 7)))
    }

    @Test
    fun `un pagne se dessine en texte et se verifie`() {
        assertEquals(BAR, Level.parse(listOf(".....", ".....", "#####", ".....", "....."), PagneName.Plain))
        assertEquals(5, BAR.length(Line.row(0)))
        assertEquals(listOf(2, 7, 12, 17, 22), BAR.cells(Line.column(2)))
        assertEquals(listOf(Line.row(1), Line.column(3)), BAR.linesThrough(8))
        assertFailsWith<IllegalArgumentException> { Level.parse(listOf("##", "#")) }
        assertFailsWith<IllegalArgumentException> { Level(2, 2, listOf(true)) }
        assertFailsWith<IllegalArgumentException> { Level(0, 2, emptyList()) }
    }
}
