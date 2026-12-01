package dev.kevin.kevpagne.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kevin.kevpagne.domain.model.Mark
import dev.kevin.kevpagne.resources.Res
import dev.kevin.kevpagne.resources.tool_cross
import dev.kevin.kevpagne.resources.tool_fill
import dev.kevin.kevpagne.resources.tool_switch
import dev.kevin.kevpagne.ui.components.LocalUiFeedback
import dev.kevin.kevpagne.ui.components.PagneIcons
import dev.kevin.kevpagne.ui.components.pulse
import dev.kevin.kevpagne.ui.theme.Dimens
import dev.kevin.kevpagne.ui.theme.PagneColors
import dev.kevin.kevpagne.ui.theme.PagneTheme
import dev.kevin.kevpagne.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Le sélecteur d'outil : teindre (case bleu nuit) ou croiser (une croix). L'outil choisi est plein
 * d'encre, l'autre reste clair : la forme dit l'état autant que la couleur. Quand le tutoriel demande
 * de changer d'outil, le segment attendu bat et la main le montre.
 */
@Composable
fun ToolSwitch(
    tool: Mark,
    enabled: Boolean,
    beckon: Mark?,
    onChoose: (Mark) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(SEGMENT / 2))
                .background(PagneColors.Paper)
                .border(Dimens.border, PagneColors.SandLine, RoundedCornerShape(SEGMENT / 2))
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .selectableGroup(),
        ) {
            Segment(Mark.FILL, PagneIcons.Fill, stringResource(Res.string.tool_fill), "outil-teinte", tool, enabled, beckon, onChoose)
            Segment(Mark.CROSS, PagneIcons.Cross, stringResource(Res.string.tool_cross), "outil-croix", tool, enabled, beckon, onChoose)
        }
        Text(
            stringResource(Res.string.tool_switch),
            style = PagneTheme.type.label.copy(color = if (enabled) PagneColors.Ink else PagneColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun Segment(
    mark: Mark,
    icon: ImageVector,
    label: String,
    tag: String,
    tool: Mark,
    enabled: Boolean,
    beckon: Mark?,
    onChoose: (Mark) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val chosen = tool == mark
    val calling = beckon == mark && !chosen
    val beat by pulse(calling)
    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(SEGMENT)
                .graphicsLayer {
                    scaleX = 1f + beat * BECKON_GROW
                    scaleY = 1f + beat * BECKON_GROW
                }.clip(CircleShape)
                .background(
                    when {
                        chosen -> PagneColors.Ink
                        calling -> PagneColors.Sun
                        else -> PagneColors.Paper
                    },
                ).selectable(selected = chosen, enabled = enabled, role = Role.Tab) {
                    if (!chosen) {
                        feedback()
                        onChoose(mark)
                    }
                }.testTag(tag)
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            val tint = if (chosen) PagneColors.White else PagneColors.Ink
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(Dimens.icon))
        }
        if (calling) {
            Icon(
                PagneIcons.Hand,
                contentDescription = null,
                tint = PagneColors.Ink,
                modifier = Modifier.offset(x = HAND / 2, y = HAND / 2).size(HAND),
            )
        }
    }
}

private val SEGMENT = 56.dp
private val HAND = 34.dp
private const val BECKON_GROW = 0.1f
private const val DISABLED_ALPHA = 0.4f
