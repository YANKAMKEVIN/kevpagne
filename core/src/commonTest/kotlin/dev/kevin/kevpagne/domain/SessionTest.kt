package dev.kevin.kevpagne.domain

import dev.kevin.kevpagne.BAR
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.model.MoveResult
import dev.kevin.kevpagne.domain.model.Status
import dev.kevin.kevpagne.domain.model.Stroke
import dev.kevin.kevpagne.domain.session.GameSession
import dev.kevin.kevpagne.domain.session.SavedRun
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionTest {
    private val fill = Stroke(Mark.FILL, listOf(10, 11, 12))
    private val cross = Stroke(Mark.CROSS, listOf(0, 1))

    @Test
    fun `une partie sauvegardee se rejoue a l'identique`() {
        val first = GameSession(BAR)
        first.paint(fill)
        first.paint(cross)
        first.useHint()
        val saved = first.snapshot()
        assertEquals(SavedRun(listOf(fill, cross), 0, 1), saved)
        val again = GameSession(BAR, saved)
        assertEquals(first.state, again.state)
        assertEquals(1, again.hints)
    }

    @Test
    fun `une sauvegarde abimee s'arrete au premier trait sans effet`() {
        val broken = SavedRun(listOf(fill, Stroke(Mark.FILL, listOf(10)), cross))
        val session = GameSession(BAR, broken)
        assertEquals(listOf(fill), session.moves)
        assertEquals(Mark.EMPTY, session.state.mark(0))
    }

    @Test
    fun `annuler et recommencer sont gratuits`() {
        val session = GameSession(BAR)
        assertFalse(session.canUndo)
        assertNull(session.undo())
        session.paint(fill)
        session.paint(cross)
        val before = session.undo()
        assertEquals(Mark.CROSS, before?.mark(0))
        assertEquals(Mark.EMPTY, session.state.mark(0))
        assertEquals(1, session.undos)
        session.restart()
        assertEquals(0, session.state.fills)
        assertEquals(0, session.undos)
        assertTrue(session.moves.isEmpty())
    }

    @Test
    fun `on ne revient pas sur une victoire`() {
        val session = GameSession(BAR)
        assertIs<MoveResult.Moved>(session.paint(Stroke(Mark.FILL, listOf(10, 11, 12, 13, 14))))
        assertEquals(Status.WON, session.state.status)
        assertFalse(session.canUndo)
        assertEquals(MoveResult.Ignored, session.paint(cross))
    }

    @Test
    fun `les etoiles comptent les indices`() {
        val session = GameSession(BAR)
        assertEquals(3, session.stars())
        session.useHint()
        assertEquals(2, session.stars())
        session.useHint()
        session.useHint()
        assertEquals(1, session.stars())
    }

    @Test
    fun `une partie propre n'a rien efface ni annule`() {
        val session = GameSession(BAR)
        session.paint(fill)
        assertTrue(session.isClean())
        session.paint(Stroke(Mark.EMPTY, listOf(10)))
        assertFalse(session.isClean())
        session.restart()
        assertTrue(session.isClean())
        session.paint(fill)
        session.undo()
        assertFalse(session.isClean())
    }

    @Test
    fun `une tres longue partie est compactee sans rien perdre`() {
        val session = GameSession(BAR)
        repeat(GameSession.MAX_MOVES / 2) {
            session.paint(Stroke(Mark.CROSS, listOf(0)))
            session.paint(Stroke(Mark.EMPTY, listOf(0)))
        }
        session.paint(Stroke(Mark.CROSS, listOf(3)))
        session.paint(fill)
        assertEquals(listOf(Stroke(Mark.CROSS, listOf(3)), fill), session.moves)
        assertEquals(Mark.CROSS, session.state.mark(3))
        assertEquals(3, session.state.fills)
        assertFalse(session.isClean())
        // L'annulation repart de la partie réécrite.
        session.undo()
        assertEquals(0, session.state.fills)
    }
}
