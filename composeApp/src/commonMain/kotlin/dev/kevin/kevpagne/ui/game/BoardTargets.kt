package dev.kevin.kevpagne.ui.game

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.rules.Rules
import dev.kevin.kevpagne.game.GameEvent
import dev.kevin.kevpagne.game.GameUiState
import dev.kevin.kevpagne.game.Pointer
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.cell_action_cross
import dev.kevin.kevpagne.resources.cell_action_fill
import dev.kevin.kevpagne.resources.cell_crossed
import dev.kevin.kevpagne.resources.cell_empty
import dev.kevin.kevpagne.resources.cell_filled
import dev.kevin.kevpagne.resources.cell_label
import dev.kevin.kevpagne.resources.clue_column
import dev.kevin.kevpagne.resources.clue_done
import dev.kevin.kevpagne.resources.clue_row
import dev.kevin.kevpagne.scene.BoardGeometry
import dev.kevin.kevpagne.ui.components.PagneIcons
import dev.kevin.kevpagne.ui.theme.Dimens
import dev.kevin.kevpagne.ui.theme.PagneColors
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * Les éléments que lisent les lecteurs d'écran (et les parcours automatisés) : chaque indice, et
 * chaque case avec sa marque, dont l'action d'accessibilité joue l'outil en main sans avoir à toucher
 * juste. Aucun n'arrête le doigt : le geste reste au plateau.
 */
@Composable
fun BoardTargets(
    state: GameUiState,
    g: BoardGeometry,
    onEvent: (GameEvent) -> Unit,
) {
    val level = state.game.level
    val density = LocalDensity.current
    val side = with(density) { g.cell.toDp() }
    val action = stringResource(if (state.tool == Mark.CROSS) Res.string.cell_action_cross else Res.string.cell_action_fill)
    val marks =
        mapOf(
            Mark.EMPTY to stringResource(Res.string.cell_empty),
            Mark.FILL to stringResource(Res.string.cell_filled),
            Mark.CROSS to stringResource(Res.string.cell_crossed),
        )
    val done = stringResource(Res.string.clue_done)
    for (line in level.lines) {
        val clue = level.clue(line).ifEmpty { listOf(0) }.joinToString(" ")
        val label =
            stringResource(if (line.vertical) Res.string.clue_column else Res.string.clue_row, line.index + 1, clue)
        val r = lineRect(g, line)
        val solved = Rules.isDone(state.game, line)
        Box(
            Modifier
                .offset { IntOffset((r.left).roundToInt(), r.top.roundToInt()) }
                .size(with(density) { r.width.toDp() }, with(density) { r.height.toDp() })
                .testTag(if (line.vertical) "colonne-${line.index}" else "rangee-${line.index}")
                .semantics {
                    contentDescription = label
                    if (solved) stateDescription = done
                },
        )
    }
    for (cell in 0 until level.size) {
        val corner = g.corner(cell)
        val label = stringResource(Res.string.cell_label, level.x(cell) + 1, level.y(cell) + 1)
        val status = marks.getValue(state.game.mark(cell))
        Box(
            Modifier
                .offset { IntOffset(corner.x.roundToInt(), corner.y.roundToInt()) }
                .size(side)
                .testTag("case-$cell")
                .semantics {
                    contentDescription = label
                    stateDescription = status
                    customActions =
                        listOf(
                            CustomAccessibilityAction(action) {
                                onEvent(GameEvent.Stroke(cell, cell))
                                true
                            },
                        )
                },
        )
    }
}

/** La main du tutoriel glisse le long du trait à faire, encore et encore, pour montrer le geste. */
@Composable
fun TutorialHand(
    g: BoardGeometry,
    pointer: Pointer,
    frame: Long,
    animated: Boolean,
) {
    val from = g.center(pointer.from)
    val to = g.center(pointer.to)
    val phase = if (animated) (frame % HAND_MS) / HAND_MS.toFloat() else HAND_REST
    val travel = BoardGeometry.easeOut(((phase - HAND_START) / HAND_TRAVEL).coerceIn(0f, 1f))
    val x = from.x + (to.x - from.x) * travel
    val y = from.y + (to.y - from.y) * travel
    val fade = if (animated) (1f - ((phase - HAND_FADE) / (1f - HAND_FADE)).coerceIn(0f, 1f)) else 1f
    val hand = with(LocalDensity.current) { Dimens.hand.toPx() }
    Icon(
        PagneIcons.Hand,
        contentDescription = null,
        tint = PagneColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((x - hand * HAND_TIP_X).roundToInt(), (y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand)
                .testTag("main")
                .graphicsLayer { alpha = fade },
    )
}

private const val HAND_MS = 1600L
private const val HAND_START = 0.15f
private const val HAND_TRAVEL = 0.55f
private const val HAND_FADE = 0.8f
private const val HAND_REST = 0.5f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
