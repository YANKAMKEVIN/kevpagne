package dev.kevin.kevpagne.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.game.GameEvent
import dev.kevin.kevpagne.game.GameUiState
import dev.kevin.kevpagne.scene.BoardGeometry
import dev.kevin.kevpagne.scene.BoardScene
import dev.kevin.kevpagne.ui.components.LocalAnimated
import dev.kevin.kevpagne.ui.theme.PagneTheme
import kotlin.math.PI
import kotlin.math.sin

/**
 * Le plateau : le métier à tisser, ses indices et la toile, dessinés d'après la scène à l'instant
 * présent. On touche une case ou on glisse le long d'une ligne pour teindre (ou croiser) ; pendant le
 * geste, le trait à venir s'affiche en transparence et la rangée et la colonne sous le doigt
 * s'éclairent. Le plateau ne redessine en continu que pendant une animation ou un geste ; au repos, il
 * ne coûte rien. Chaque case est aussi un élément lisible par un lecteur d'écran.
 */
@Composable
fun BoardView(
    state: GameUiState,
    scene: BoardScene,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = state.game.level
    val animated = LocalAnimated.current
    val focus = focusOf(state)
    var frame by remember { mutableLongStateOf(now()) }
    var drag by remember { mutableStateOf<Drag?>(null) }
    val send by rememberUpdatedState(onEvent)
    val pulsing = animated && focus != null
    LaunchedEffect(state.game, state.faults, pulsing) {
        do {
            withFrameNanos { }
            frame = now()
        } while (scene.isAnimating(frame) || pulsing)
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val digitStyle = PagneTheme.type.number
    BoxWithConstraints(modifier.fillMaxSize()) {
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                BoardGeometry(level, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            }
        val digits =
            remember(g, digitStyle) {
                val size = with(density) { (g.slot * DIGIT_SIZE).toSp() }
                ClueDigits((0..Level.MAX_SIDE).map { measurer.measure("$it", digitStyle.copy(fontSize = size)) })
            }
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .pointerInput(g) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val from = g.cellAt(down.position.x, down.position.y) ?: return@awaitEachGesture
                        down.consume()
                        drag = Drag(from, from)
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                val to = g.nearestCell(change.position.x, change.position.y)
                                if (!change.pressed) {
                                    send(GameEvent.Stroke(from, to))
                                    break
                                }
                                drag = Drag(from, to)
                            }
                        } finally {
                            drag = null
                        }
                    }
                },
        ) {
            val beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f
            drawBoard(g, state, scene, frame, BoardMarks(focus, beat, drag), digits)
        }
        BoardTargets(state, g, onEvent)
        state.pointAt?.takeIf { !it.switchTool && state.hint == null }?.let { TutorialHand(g, it, frame, animated) }
    }
}

private const val GLOW_MS = 1100L
private const val DIGIT_SIZE = 0.78f
