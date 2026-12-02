package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.domain.model.Family
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.PagneName
import dev.kevin.kevpagne.domain.model.Place
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.domain.session.Hint
import dev.kevin.kevpagne.domain.session.HintReason
import dev.kevin.kevpagne.domain.session.Hints
import dev.kevin.kevpagne.game.Pointer
import dev.kevin.kevpagne.game.Pointers
import dev.kevin.kevpagne.paint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HintsTest {
    /** Rangées « 4 » et « 1 » : un recouvrement, puis des lignes qui se terminent. */
    private val comb = Level.parse(listOf("####.", "#...."), PagneName.Woven(Family.STRIPES, Place.MARKET))

    @Test
    fun `une ligne pleine a ras passe en premier`() {
        assertEquals(
            Hint.Deduce(Line.row(2), HintReason.FULL_LINE, listOf(10, 11, 12, 13, 14), Mark.FILL),
            Hints.hintFor(Rules.initial(BAR)),
        )
    }

    @Test
    fun `le tutoriel des croix prefere une ligne vide`() {
        assertEquals(
            Hint.Deduce(Line.row(0), HintReason.EMPTY_LINE, listOf(0, 1, 2, 3, 4), Mark.CROSS),
            Hints.hintFor(Rules.initial(BAR), prefer = Mark.CROSS),
        )
    }

    @Test
    fun `une longue suite recouvre le milieu`() {
        val level = Level.parse(listOf("####.", "....#", "....."))
        assertEquals(Hint.Deduce(Line.row(0), HintReason.OVERLAP, listOf(1, 2, 3), Mark.FILL), Hints.hintFor(Rules.initial(level)))
        // Sur le peigne, la première colonne est pleine à ras : elle passe avant le recouvrement.
        assertEquals(Hint.Deduce(Line.column(0), HintReason.FULL_LINE, listOf(0, 5), Mark.FILL), Hints.hintFor(Rules.initial(comb)))
    }

    @Test
    fun `une ligne terminee se croise`() {
        val state = Rules.initial(comb).paint(Mark.FILL, 0, 1, 2, 3)
        assertEquals(Hint.Deduce(Line.row(0), HintReason.DONE_LINE, listOf(4), Mark.CROSS), Hints.hintFor(state))
    }

    @Test
    fun `avec les cases posees il ne reste qu'une place`() {
        val state = Rules.initial(comb).paint(Mark.FILL, 0, 1, 2, 3).paint(Mark.CROSS, 4, 6, 7, 8, 9)
        assertEquals(Hint.Deduce(Line.row(1), HintReason.EDGE, listOf(5), Mark.FILL), Hints.hintFor(state))
    }

    @Test
    fun `une marque fausse est signalee avant tout`() {
        val filled = Rules.initial(comb).paint(Mark.FILL, 1, 7)
        assertEquals(Hint.Wrong(7, Line.row(1)), Hints.hintFor(filled))
        val crossed = Rules.initial(comb).paint(Mark.CROSS, 2)
        assertEquals(Hint.Wrong(2, Line.row(0)), Hints.hintFor(crossed))
    }

    @Test
    fun `rien a conseiller une fois gagne`() {
        assertEquals(Hint.None, Hints.hintFor(Rules.initial(BAR).paint(Mark.FILL, 10, 11, 12, 13, 14)))
    }

    @Test
    fun `l'indice devient un seul geste a montrer`() {
        val full = Hint.Deduce(Line.row(2), HintReason.FULL_LINE, listOf(10, 11, 12, 13, 14), Mark.FILL)
        assertEquals(Pointer(10, 14, Mark.FILL), Pointers.of(BAR, full, Mark.FILL))
        assertEquals(Pointer(10, 14, Mark.FILL, switchTool = true), Pointers.of(BAR, full, Mark.CROSS))
        // Des cases séparées : la main ne montre que la première suite.
        val split = Hint.Deduce(Line.column(1), HintReason.FULL_LINE, listOf(1, 6, 16, 21), Mark.FILL)
        assertEquals(Pointer(1, 6, Mark.FILL), Pointers.of(BAR, split, Mark.FILL))
        // Une marque fausse s'efface avec l'outil qui l'a posée.
        assertEquals(Pointer(7, 7, Mark.FILL), Pointers.of(comb, Hint.Wrong(7, Line.row(1)), Mark.FILL))
        assertEquals(Pointer(2, 2, Mark.CROSS, switchTool = true), Pointers.of(comb, Hint.Wrong(2, Line.row(0)), Mark.FILL))
        assertNull(Pointers.of(BAR, Hint.None, Mark.FILL))
    }
}
