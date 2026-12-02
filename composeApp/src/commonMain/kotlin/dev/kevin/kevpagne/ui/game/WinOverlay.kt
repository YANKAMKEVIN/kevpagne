package dev.kevin.kevpagne.ui.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.game.GameEvent
import dev.kevin.kevpagne.game.GameMode
import dev.kevin.kevpagne.game.Overlay
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.chest_in
import dev.kevin.kevpagne.resources.game_level
import dev.kevin.kevpagne.resources.pause_home
import dev.kevin.kevpagne.resources.stars
import dev.kevin.kevpagne.resources.streak
import dev.kevin.kevpagne.resources.win_chest_open
import dev.kevin.kevpagne.resources.win_collection
import dev.kevin.kevpagne.resources.win_continue
import dev.kevin.kevpagne.resources.win_no_hint
import dev.kevin.kevpagne.resources.win_perfect
import dev.kevin.kevpagne.resources.win_unlock
import dev.kevin.kevpagne.resources.win_with_hints
import dev.kevin.kevpagne.ui.components.AppButton
import dev.kevin.kevpagne.ui.components.ButtonStyle
import dev.kevin.kevpagne.ui.components.LocalAnimated
import dev.kevin.kevpagne.ui.components.MAX_STARS
import dev.kevin.kevpagne.ui.components.Mascot
import dev.kevin.kevpagne.ui.components.Mood
import dev.kevin.kevpagne.ui.components.OutlinedText
import dev.kevin.kevpagne.ui.components.PagneIcons
import dev.kevin.kevpagne.ui.components.Panel
import dev.kevin.kevpagne.ui.components.ProgressPill
import dev.kevin.kevpagne.ui.text.label
import dev.kevin.kevpagne.ui.text.pagneName
import dev.kevin.kevpagne.ui.text.stageName
import dev.kevin.kevpagne.ui.text.victoryTitle
import dev.kevin.kevpagne.ui.theme.Dimens
import dev.kevin.kevpagne.ui.theme.PagneColors
import dev.kevin.kevpagne.ui.theme.PagneTheme
import dev.kevin.kevpagne.ui.theme.Spacing
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Victoire. Le bouton « niveau suivant » est là tout de suite, sous le pouce : la fête (titre, Tiko
 * le tisserin dans une pose qui change, étoiles qui tombent une à une, confettis) se joue autour sans
 * jamais faire attendre, pendant que le motif se teint sous le voile. La phrase nomme la performance,
 * puis le pagne rejoint la collection ; la prochaine récompense vient en dernier.
 */
@Composable
fun WinOverlay(
    overlay: Overlay.Won,
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit,
    onChest: () -> Unit,
) {
    val animated = LocalAnimated.current
    var shown by remember { mutableIntStateOf(if (animated) 0 else overlay.stars) }
    var lines by remember { mutableIntStateOf(if (animated) 0 else REWARD_LINES) }
    LaunchedEffect(Unit) {
        if (animated) {
            repeat(overlay.stars) { i ->
                delay(STAGGER_MS)
                shown = i + 1
                onStar(i)
            }
            // Puis les lignes de récompense, une toutes les 300 ms : la prochaine récompense en dernier.
            repeat(REWARD_LINES) {
                delay(STAGGER_MS)
                lines = it + 1
            }
        }
        if (overlay.chest >= 0) onChest()
    }
    Scrim(Modifier.testTag("victoire")) {
        if (animated) Confetti(Modifier.fillMaxSize())
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val screen = maxHeight
            val buttonTop = screen * BUTTON_AT
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(buttonTop)
                    .padding(horizontal = Spacing.l)
                    .padding(top = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterVertically),
            ) {
                OutlinedText(
                    stringResource(victoryTitle(overlay.title)),
                    PagneTheme.type.display,
                    PagneColors.Ink,
                    Modifier.semantics { heading() },
                    fill = Brush.verticalGradient(listOf(PagneColors.White, PagneColors.Sun)),
                    outlineWidth = Dimens.titleOutline,
                )
                Mascot(victoryPose(overlay.title), Modifier.size(min(Dimens.mascot, screen * MASCOT_SHARE)))
                Stars(overlay.stars, shown)
                Panel(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth()) { Rewards(overlay, lines) }
            }
            NextButtons(mode, onEvent, Modifier.align(Alignment.TopCenter).offset(y = buttonTop))
        }
    }
}

/** Niveau suivant sous le pouce, et l'accueil en discret. */
@Composable
private fun NextButtons(
    mode: GameMode,
    onEvent: (GameEvent) -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        AppButton(
            when (mode) {
                is GameMode.Route -> stringResource(Res.string.game_level, mode.number + 1)
                is GameMode.Daily -> stringResource(Res.string.win_continue)
            },
            { onEvent(GameEvent.NextClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("suivant"),
            ButtonStyle.PRIMARY,
        )
        if (mode is GameMode.Route) {
            AppButton(
                stringResource(Res.string.pause_home),
                { onEvent(GameEvent.HomeClicked) },
                Modifier.testTag("victoire-accueil"),
                ButtonStyle.GHOST,
                small = true,
            )
        }
    }
}

/** Les étoiles gagnées tombent une à une, avec un rebond ; les autres restent creuses. */
@Composable
private fun Stars(
    earned: Int,
    shown: Int,
) {
    val label = pluralStringResource(Res.plurals.stars, earned, earned)
    Row(Modifier.semantics { contentDescription = label }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(MAX_STARS) { i ->
            val lit = i < shown
            val scale = remember { Animatable(1f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.snapTo(POP_FROM)
                    scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
                }
            }
            Icon(
                PagneIcons.Star,
                contentDescription = null,
                tint = if (lit) PagneColors.Sun else PagneColors.White.copy(alpha = EMPTY_STAR),
                modifier =
                    Modifier.size(starSize(i)).graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
            )
        }
    }
}

/** Tiko change de pose d'une victoire à l'autre : ailes levées, fier avec sa paille, ou ravi. */
private fun victoryPose(title: Int): Mood =
    when (title % POSES) {
        0 -> Mood.CHEER
        1 -> Mood.PROUD
        else -> Mood.HAPPY
    }

private fun starSize(index: Int): Dp = if (index == 1) Dimens.starBig else Dimens.starBig * SIDE_STAR

/**
 * Ce que la victoire rapporte, ligne par ligne ([lines] déjà montrées) : la phrase sur la performance,
 * le pagne qui rejoint la collection, la série du jour ou la nouveauté, puis la prochaine récompense.
 * Les lignes cachées gardent leur place.
 */
@Composable
private fun Rewards(
    overlay: Overlay.Won,
    lines: Int,
) {
    fun Modifier.reveal(index: Int) = graphicsLayer { alpha = if (index < lines) 1f else 0f }
    Text(
        when {
            overlay.hints > 0 -> pluralStringResource(Res.plurals.win_with_hints, overlay.hints, overlay.hints, overlay.cells)
            overlay.clean -> stringResource(Res.string.win_perfect, overlay.cells)
            else -> stringResource(Res.string.win_no_hint, overlay.cells)
        },
        style = PagneTheme.type.bodyStrong,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().reveal(0).testTag("performance"),
    )
    overlay.name?.let { name ->
        Text(
            stringResource(Res.string.win_collection, pagneName(name)),
            style = PagneTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().reveal(1).testTag("collection-gain"),
        )
    }
    if (overlay.streak > 0) {
        Text(
            pluralStringResource(Res.plurals.streak, overlay.streak, overlay.streak),
            style = PagneTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().reveal(2),
        )
    }
    overlay.unlocks?.let {
        Text(
            stringResource(Res.string.win_unlock, stringResource(it.label)),
            style = PagneTheme.type.body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().reveal(2),
        )
    }
    when {
        overlay.chest >= 0 ->
            Text(
                stringResource(Res.string.win_chest_open, stringResource(stageName(overlay.chest))),
                style = PagneTheme.type.body,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().reveal(3).testTag("coffre"),
            )
        overlay.toChest > 0 -> {
            ProgressPill((Campaign.STAGE - overlay.toChest) / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth().reveal(3))
            Text(
                pluralStringResource(Res.plurals.chest_in, overlay.toChest, overlay.toChest),
                style = PagneTheme.type.label,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().reveal(3),
            )
        }
    }
}

private const val STAGGER_MS = 300L
private const val REWARD_LINES = 4
private const val BUTTON_AT = 0.72f
private const val MASCOT_SHARE = 0.2f
private const val POP_FROM = 0.2f
private const val EMPTY_STAR = 0.35f
private const val SIDE_STAR = 0.8f
private const val POSES = 3
