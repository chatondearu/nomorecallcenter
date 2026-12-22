package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.ui.components.formatExpiry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class RulesTest {
    private val now = Instant.parse("2026-12-22T09:00:00Z")

    private fun rule(id: String, pattern: String, expiresAt: String?, type: MatchType = MatchType.PREFIX) =
        SyncRule(id, pattern, type, if (expiresAt == null) "permanent" else "7d", expiresAt, true, RuleEffect.BLOCK)

    @Test
    fun rowsExpireSoonestFirstPermanentLastAndTwinsAreOne() {
        val rows = ruleRows(
            listOf(
                rule("forever", "33261", null),
                rule("late", "33199", "2026-12-29T09:00:00Z"),
                rule("national", "0783", "2026-12-23T09:00:00Z"),
                rule("international", "33783", "2026-12-23T09:00:00Z"),
            ),
            now,
        )

        assertEquals(listOf(listOf("national", "international"), listOf("late"), listOf("forever")), rows.map { it.ids })
    }

    @Test
    fun aPrefixEndsWithAnEllipsis() {
        assertEquals("+33 7 83…", formatPattern("0783", MatchType.PREFIX))
        assertEquals("+33 3 53 01 00 12", formatPattern("33353010012", MatchType.EXACT))
    }

    @Test
    fun durationsAreSaidInWords() {
        assertEquals("expire demain", formatExpiry("2026-12-23T10:00:00Z", now))
        assertEquals("expire dans 7 jours", formatExpiry("2026-12-29T08:59:00Z", now))
    }

    @Test
    fun anExactRuleNeedsAWholeFrenchNumber() {
        assertEquals(
            "Numéro incomplet : il manque 2 chiffres. Complétez-le, ou choisissez « Début de numéro ».",
            exactNumberError("33", "01 99 00 01", MatchType.EXACT),
        )
        assertNull(exactNumberError("33", "01 99 00 01 02", MatchType.EXACT))
        assertNull(exactNumberError("33", "0199", MatchType.PREFIX))
    }
}
