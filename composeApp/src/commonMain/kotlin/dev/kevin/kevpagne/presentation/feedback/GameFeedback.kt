package dev.kevin.kevpagne.presentation.feedback

import dev.kevin.kevpagne.domain.model.GameSettings
import dev.kevin.kevpagne.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    const val LINE_STEPS = 6
    const val MUSIC = "musique"
    const val FILL = "teinte"
    const val CROSS = "croix"
    const val ERASE = "efface"
    const val FAULT = "faute"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val CHEST = "coffre"

    fun line(step: Int) = "ligne_$step"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        listOf(FILL, CROSS, ERASE) +
            (0 until LINE_STEPS).map(::line) +
            listOf(MUSIC, FAULT, UNDO, HINT, UI, VICTORY, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    /** Un trait de teinture : le son du battant, et une vibration plus franche pour un long trait. */
    override fun fill(step: Int) {
        sounds.play(Sounds.FILL, sfx)
        when {
            !hapticsOn -> Unit
            step >= LONG_STROKE -> haptics.thud(FILL_THUD)
            else -> haptics.click()
        }
    }

    override fun cross() {
        sounds.play(Sounds.CROSS, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun erase() {
        sounds.play(Sounds.ERASE, sfx)
        if (hapticsOn) haptics.tick()
    }

    /** Chaque ligne juste joue une note plus haute que la précédente (la gamme recommence après six). */
    override fun line(step: Int) {
        sounds.play(Sounds.line((step - 1).coerceAtLeast(0) % Sounds.LINE_STEPS), sfx)
        if (hapticsOn) haptics.thud(LINE_THUD)
    }

    override fun fault() {
        sounds.play(Sounds.FAULT, sfx)
        if (hapticsOn) haptics.thud(FAULT_THUD)
    }

    override fun tool() = ui()

    override fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val LONG_STROKE = 3
        const val FILL_THUD = 0.3f
        const val LINE_THUD = 0.4f
        const val FAULT_THUD = 0.8f
    }
}
