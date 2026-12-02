package dev.kevin.kevpagne.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpagne.domain.campaign.Campaign
import dev.kevin.kevpagne.palette.Dyes
import dev.kevin.kevpagne.presentation.album.AlbumUiState
import dev.kevin.kevpagne.presentation.album.AlbumViewModel
import dev.kevin.kevpagne.presentation.album.PagneCard
import dev.kevin.kevpagne.presentation.album.StageCard
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.album_best_streak
import dev.kevin.kevpagne.resources.album_beyond
import dev.kevin.kevpagne.resources.album_locked
import dev.kevin.kevpagne.resources.album_pagne_todo
import dev.kevin.kevpagne.resources.album_progress
import dev.kevin.kevpagne.resources.album_title
import dev.kevin.kevpagne.resources.back
import dev.kevin.kevpagne.resources.stars
import dev.kevin.kevpagne.ui.components.MenuScaffold
import dev.kevin.kevpagne.ui.components.PagneIcons
import dev.kevin.kevpagne.ui.components.ProgressPill
import dev.kevin.kevpagne.ui.text.pagneName
import dev.kevin.kevpagne.ui.text.stageName
import dev.kevin.kevpagne.ui.theme.Dimens
import dev.kevin.kevpagne.ui.theme.PagneColors
import dev.kevin.kevpagne.ui.theme.PagneTheme
import dev.kevin.kevpagne.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/**
 * La collection de pagnes : un panneau par atelier, ses dix pagnes en vignettes. Un pagne tissé montre
 * son motif teint et son nom ; un pagne à venir reste une toile écrue marquée d'un cadenas.
 */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-collection") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = PagneTheme.type.bodyStrong,
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond), style = PagneTheme.type.body)
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (reached) PagneColors.Paper else PagneColors.SandDeep)
            .border(Dimens.border, if (card.current) PagneColors.Action else PagneColors.SandLine, shape)
            .padding(Spacing.m)
            .testTag("atelier-${card.index}"),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(stringResource(stageName(card.index)), style = PagneTheme.type.heading)
        if (reached) {
            ProgressPill(card.won / Campaign.STAGE.toFloat(), Modifier.fillMaxWidth())
            Text(
                stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                    pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                style = PagneTheme.type.label,
            )
            card.pagnes.chunked(PER_ROW).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    row.forEach { Thumbnail(it, Modifier.weight(1f)) }
                }
            }
        } else {
            Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = PagneTheme.type.label)
        }
    }
}

/** Vignette d'un pagne : le motif teint s'il est tissé (son nom est lu), sinon la toile écrue et un cadenas. */
@Composable
private fun Thumbnail(
    card: PagneCard,
    modifier: Modifier,
) {
    val level = card.level
    val label =
        if (card.woven) level.name?.let { pagneName(it) }.orEmpty() else stringResource(Res.string.album_pagne_todo, card.number)
    val shape = RoundedCornerShape(Spacing.xs)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(PagneColors.Loom)
            .border(Dimens.border, if (card.woven) PagneColors.LoomDark else PagneColors.SandLine, shape)
            .testTag("pagne-${card.number}")
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (card.woven) {
            Canvas(Modifier.fillMaxSize().padding(Spacing.xxs).clearAndSetSemantics {}) {
                val side = minOf(size.width / level.width, size.height / level.height)
                val left = (size.width - side * level.width) / 2
                val top = (size.height - side * level.height) / 2
                for (cell in 0 until level.size) {
                    drawRect(
                        Color(Dyes.colorOf(level, cell)),
                        Offset(left + level.x(cell) * side, top + level.y(cell) * side),
                        Size(side + SEAM, side + SEAM),
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize().padding(Spacing.xxs).background(PagneColors.Thread))
            Icon(PagneIcons.Lock, contentDescription = null, tint = PagneColors.InkSoft, modifier = Modifier.size(Dimens.icon))
        }
    }
}

private const val PER_ROW = 5
private const val SEAM = 0.5f
