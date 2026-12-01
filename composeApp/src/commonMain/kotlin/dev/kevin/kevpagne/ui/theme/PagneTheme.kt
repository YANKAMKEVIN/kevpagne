package dev.kevin.kevpagne.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : crème, encre brune, orange latérite pour agir ; Material 3 pour les composants système. */
@Composable
fun PagneTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = PagneColors.Action,
            onPrimary = PagneColors.White,
            secondary = PagneColors.Sun,
            onSecondary = PagneColors.Ink,
            background = PagneColors.Sand,
            onBackground = PagneColors.Ink,
            surface = PagneColors.Paper,
            onSurface = PagneColors.Ink,
            surfaceVariant = PagneColors.SandDeep,
            onSurfaceVariant = PagneColors.InkSoft,
            outline = PagneColors.SandLine,
            error = PagneColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalPagneTypography provides pagneTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `PagneTheme.type.title`. */
object PagneTheme {
    val type: PagneTypography
        @Composable @ReadOnlyComposable
        get() = LocalPagneTypography.current
}
