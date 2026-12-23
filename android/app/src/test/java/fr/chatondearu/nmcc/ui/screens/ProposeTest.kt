package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.HIDDEN_NUMBER
import fr.chatondearu.nmcc.store.JournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProposeTest {

    private fun call(number: String, blocked: Boolean) =
        JournalEntry(number = number, pattern = "", at = "2026-12-23T09:00:00Z", blocked = blocked)

    private fun row(effect: RuleEffect) = RuleRowModel(
        listOf("0783", "33783").map {
            SyncRule(it, it, MatchType.PREFIX, "permanent", null, true, effect)
        },
        expiresAt = null,
        expired = false,
    )

    @Test
    fun onlyABlockedCallAndABlockRuleCanBeProposed() {
        assertEquals("33465710023", proposableNumber(call("33465710023", blocked = true)))
        assertNull(proposableNumber(call("33465710023", blocked = false)))
        assertNull(proposableNumber(call(HIDDEN_NUMBER, blocked = true)))

        assertEquals("33783", proposableRule(row(RuleEffect.BLOCK))?.pattern)
        assertNull(proposableRule(row(RuleEffect.ALLOW)))
    }
}
