package fr.chatondearu.nmcc.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** UI parity, layer 1, Android side (ADR-013): what `Theme.kt` builds against the generated JSON. */
@RunWith(RobolectricTestRunner::class) // For org.json, which android.jar only stubs.
@Config(sdk = [35])
class ThemeParityTest {

    /** Roles of the JSON that Android has no place for, with the reason. */
    private val allowlist = mapOf(
        "shadow" to "Compose ColorScheme has no shadow slot",
    )

    private fun schemeRoles(s: ColorScheme) = mapOf(
        "primary" to s.primary,
        "onPrimary" to s.onPrimary,
        "primaryContainer" to s.primaryContainer,
        "onPrimaryContainer" to s.onPrimaryContainer,
        "inversePrimary" to s.inversePrimary,
        "secondary" to s.secondary,
        "onSecondary" to s.onSecondary,
        "secondaryContainer" to s.secondaryContainer,
        "onSecondaryContainer" to s.onSecondaryContainer,
        "tertiary" to s.tertiary,
        "onTertiary" to s.onTertiary,
        "tertiaryContainer" to s.tertiaryContainer,
        "onTertiaryContainer" to s.onTertiaryContainer,
        "background" to s.background,
        "onBackground" to s.onBackground,
        "surface" to s.surface,
        "onSurface" to s.onSurface,
        "surfaceVariant" to s.surfaceVariant,
        "onSurfaceVariant" to s.onSurfaceVariant,
        "surfaceTint" to s.surfaceTint,
        "inverseSurface" to s.inverseSurface,
        "inverseOnSurface" to s.inverseOnSurface,
        "error" to s.error,
        "onError" to s.onError,
        "errorContainer" to s.errorContainer,
        "onErrorContainer" to s.onErrorContainer,
        "outline" to s.outline,
        "outlineVariant" to s.outlineVariant,
        "scrim" to s.scrim,
        "surfaceBright" to s.surfaceBright,
        "surfaceContainer" to s.surfaceContainer,
        "surfaceContainerHigh" to s.surfaceContainerHigh,
        "surfaceContainerHighest" to s.surfaceContainerHighest,
        "surfaceContainerLow" to s.surfaceContainerLow,
        "surfaceContainerLowest" to s.surfaceContainerLowest,
        "surfaceDim" to s.surfaceDim,
    )

    private fun extendedRoles(c: NmccExtendedColors) = mapOf(
        "statusBlocked" to c.statusBlocked,
        "onStatusBlocked" to c.onStatusBlocked,
        "statusBlockedContainer" to c.statusBlockedContainer,
        "onStatusBlockedContainer" to c.onStatusBlockedContainer,
        "statusAllowed" to c.statusAllowed,
        "onStatusAllowed" to c.onStatusAllowed,
        "statusAllowedContainer" to c.statusAllowedContainer,
        "onStatusAllowedContainer" to c.onStatusAllowedContainer,
        "statusWatch" to c.statusWatch,
        "onStatusWatch" to c.onStatusWatch,
        "statusWatchContainer" to c.statusWatchContainer,
        "onStatusWatchContainer" to c.onStatusWatchContainer,
        "accent" to c.accent,
        "onAccent" to c.onAccent,
        "accentContainer" to c.accentContainer,
        "onAccentContainer" to c.onAccentContainer,
    )

    private fun differences(theme: String, block: String, found: Map<String, Color>): List<String> {
        val roles = tokensJson().getJSONObject(block)
        return roles.keys().asSequence().filterNot { it in allowlist }.mapNotNull { role ->
            val expected = roles.getString(role)
            val got = found[role]?.let(::hex)
            if (got == expected) null else "android $theme $role: expected $expected, found ${got ?: "nothing"}"
        }.toList()
    }

    @Test
    fun themeUsesEveryTokenOfTheJson() {
        val brand = { c: NmccExtendedColors ->
            mapOf("pine" to c.brandPine, "tilleul" to c.brandTilleul, "paper" to c.brandPaper)
        }
        val found = differences("light", "light", schemeRoles(LightScheme) + extendedRoles(LightExtendedColors)) +
            differences("dark", "dark", schemeRoles(DarkScheme) + extendedRoles(DarkExtendedColors)) +
            differences("light brand", "brand", brand(LightExtendedColors)) +
            differences("dark brand", "brand", brand(DarkExtendedColors))

        assertEquals("", found.joinToString("\n"))
    }
}
