package fr.chatondearu.nmcc.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Roles Material 3 has no slot for: status and accent follow the theme, brand colours are fixed. */
@Immutable
data class NmccExtendedColors(
    val statusBlocked: Color,
    val onStatusBlocked: Color,
    val statusBlockedContainer: Color,
    val onStatusBlockedContainer: Color,
    val statusAllowed: Color,
    val onStatusAllowed: Color,
    val statusAllowedContainer: Color,
    val onStatusAllowedContainer: Color,
    val statusWatch: Color,
    val onStatusWatch: Color,
    val statusWatchContainer: Color,
    val onStatusWatchContainer: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val brandPine: Color,
    val brandTilleul: Color,
    val brandPaper: Color,
)

// The base scheme only supplies the roles the generator does not write.
private fun NmccRoles.toColorScheme(base: ColorScheme) = base.copy(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    inversePrimary = inversePrimary,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    surfaceTint = surfaceTint,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    error = error,
    onError = onError,
    errorContainer = errorContainer,
    onErrorContainer = onErrorContainer,
    outline = outline,
    outlineVariant = outlineVariant,
    scrim = scrim,
    surfaceBright = surfaceBright,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainerHigh,
    surfaceContainerHighest = surfaceContainerHighest,
    surfaceContainerLow = surfaceContainerLow,
    surfaceContainerLowest = surfaceContainerLowest,
    surfaceDim = surfaceDim,
)

private fun NmccRoles.toExtendedColors() = NmccExtendedColors(
    statusBlocked = statusBlocked,
    onStatusBlocked = onStatusBlocked,
    statusBlockedContainer = statusBlockedContainer,
    onStatusBlockedContainer = onStatusBlockedContainer,
    statusAllowed = statusAllowed,
    onStatusAllowed = onStatusAllowed,
    statusAllowedContainer = statusAllowedContainer,
    onStatusAllowedContainer = onStatusAllowedContainer,
    statusWatch = statusWatch,
    onStatusWatch = onStatusWatch,
    statusWatchContainer = statusWatchContainer,
    onStatusWatchContainer = onStatusWatchContainer,
    accent = accent,
    onAccent = onAccent,
    accentContainer = accentContainer,
    onAccentContainer = onAccentContainer,
    brandPine = NmccBrand.pine,
    brandTilleul = NmccBrand.tilleul,
    brandPaper = NmccBrand.paper,
)

internal val LightScheme = NmccLightRoles.toColorScheme(lightColorScheme())
internal val DarkScheme = NmccDarkRoles.toColorScheme(darkColorScheme())
internal val LightExtendedColors = NmccLightRoles.toExtendedColors()
internal val DarkExtendedColors = NmccDarkRoles.toExtendedColors()

/** Read with `LocalNmccExtendedColors.current` inside [NmccTheme]. */
val LocalNmccExtendedColors = staticCompositionLocalOf { LightExtendedColors }

@Composable
fun NmccTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalNmccExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            content = content,
        )
    }
}
