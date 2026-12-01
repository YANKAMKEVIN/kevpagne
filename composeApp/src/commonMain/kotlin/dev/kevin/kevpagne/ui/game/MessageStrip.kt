package dev.kevin.kevpagne.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevpagne.domain.model.FaultKind
import dev.kevin.kevpagne.domain.model.Level
import dev.kevin.kevpagne.domain.model.Line
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.domain.session.Hint
import dev.kevin.kevpagne.domain.session.HintReason
import dev.kevin.kevpagne.game.GameUiState
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.fault_no_room
import dev.kevin.kevpagne.resources.fault_too_long
import dev.kevin.kevpagne.resources.fault_too_many
import dev.kevin.kevpagne.resources.fault_too_many_runs
import dev.kevin.kevpagne.resources.hint_done_cross
import dev.kevin.kevpagne.resources.hint_edge_cross
import dev.kevin.kevpagne.resources.hint_edge_fill
import dev.kevin.kevpagne.resources.hint_empty_cross
import dev.kevin.kevpagne.resources.hint_full_fill
import dev.kevin.kevpagne.resources.hint_none
import dev.kevin.kevpagne.resources.hint_overlap_fill
import dev.kevin.kevpagne.resources.hint_wrong
import dev.kevin.kevpagne.resources.line_column
import dev.kevin.kevpagne.resources.line_row
import dev.kevin.kevpagne.resources.upcoming
import dev.kevin.kevpagne.ui.components.PagneIcons
import dev.kevin.kevpagne.ui.text.label
import dev.kevin.kevpagne.ui.text.text
import dev.kevin.kevpagne.ui.theme.Dimens
import dev.kevin.kevpagne.ui.theme.PagneColors
import dev.kevin.kevpagne.ui.theme.PagneTheme
import dev.kevin.kevpagne.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private enum class Tone(
    val background: Color,
    val border: Color,
) {
    INFO(PagneColors.Paper, PagneColors.SandLine),
    ADVICE(PagneColors.Paper, PagneColors.Sun),
    WARNING(PagneColors.Paper, PagneColors.Danger),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Bandeau de conseil, de hauteur fixe : une seule phrase à la fois, la plus utile sur le moment
 * (l'indice demandé, la ligne fautive, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val message = messageFor(state)
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Dimens.cardRadius))
                    .background(message.tone.background)
                    .border(Dimens.border, message.tone.border, RoundedCornerShape(Dimens.cardRadius))
                    .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = PagneColors.Ink, modifier = Modifier.size(Dimens.star))
                }
                Text(message.text, style = PagneTheme.type.bodyStrong, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun messageFor(state: GameUiState): Message? {
    val hint = state.hint
    val fault = state.faults.firstOrNull()
    val lesson = state.lesson
    val upcoming = state.upcoming
    val level = state.game.level
    return when {
        hint != null -> Message(hintText(hint, level), Tone.ADVICE, PagneIcons.Hint)
        fault != null -> {
            val text =
                when (fault.kind) {
                    FaultKind.TOO_MANY -> Res.string.fault_too_many
                    FaultKind.TOO_LONG -> Res.string.fault_too_long
                    FaultKind.TOO_MANY_RUNS -> Res.string.fault_too_many_runs
                    FaultKind.NO_ROOM -> Res.string.fault_no_room
                }
            Message(stringResource(text, lineName(level, fault.line)), Tone.WARNING, null)
        }
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, PagneIcons.Lock)
        else -> null
    }
}

/** « Rangée 3 (4 1) » : la ligne et son indice, pour qu'on la retrouve d'un coup d'œil. */
@Composable
private fun lineName(
    level: Level,
    line: Line,
): String {
    val clue = level.clue(line).ifEmpty { listOf(0) }.joinToString(" ")
    return stringResource(if (line.vertical) Res.string.line_column else Res.string.line_row, line.index + 1, clue)
}

/** L'indice dit pourquoi ces cases : il nomme la ligne et la déduction, c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    hint: Hint,
    level: Level,
): String =
    when (hint) {
        is Hint.Deduce -> {
            val text =
                when {
                    hint.reason == HintReason.EMPTY_LINE -> Res.string.hint_empty_cross
                    hint.reason == HintReason.DONE_LINE -> Res.string.hint_done_cross
                    hint.mark == Mark.CROSS -> Res.string.hint_edge_cross
                    hint.reason == HintReason.FULL_LINE -> Res.string.hint_full_fill
                    hint.reason == HintReason.OVERLAP -> Res.string.hint_overlap_fill
                    else -> Res.string.hint_edge_fill
                }
            stringResource(text, lineName(level, hint.line))
        }
        is Hint.Wrong -> stringResource(Res.string.hint_wrong, hint.line.index + 1)
        Hint.None -> stringResource(Res.string.hint_none)
    }
