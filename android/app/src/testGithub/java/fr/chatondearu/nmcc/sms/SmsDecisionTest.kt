package fr.chatondearu.nmcc.sms

import fr.chatondearu.nmcc.matcher.ListEntry
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.PersonalRule
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.matcher.ScreenReason
import org.junit.Assert.assertEquals
import org.junit.Test

class SmsDecisionTest {

    private val listed = listOf(ListEntry("33162"))
    private val sender = "+33162000000"

    private fun rule(effect: RuleEffect) = PersonalRule("33162000000", MatchType.EXACT, effect = effect)

    @Test
    fun aContactInAListedRangeIsDelivered() {
        val decision = decideSms(sender, listed, emptyList()) { true }
        assertEquals(ScreenReason.CONTACT, decision.reason)
        assertEquals(ScreenAction.ALLOW, decision.action)
    }

    @Test
    fun personalRulesComeBeforeTheContact() {
        val blocked = decideSms(sender, listed, listOf(rule(RuleEffect.BLOCK))) { true }
        assertEquals(ScreenReason.USER_BLOCK, blocked.reason)
        val allowed = decideSms(sender, listed, listOf(rule(RuleEffect.ALLOW))) { false }
        assertEquals(ScreenReason.USER_ALLOW, allowed.reason)
    }

    /** No contacts access: the lookup answers false. */
    @Test
    fun otherSendersAreFilteredAsBefore() {
        assertEquals(ScreenAction.BLOCK, decideSms(sender, listed, emptyList()) { false }.action)
        assertEquals(ScreenAction.ALLOW, decideSms("+33612345678", listed, emptyList()) { false }.action)
    }

    @Test
    fun alphanumericSendersAreNotLookedUp() {
        val looked = mutableListOf<String>()
        val decision = decideSms("Info36", listOf(ListEntry("36")), emptyList()) { looked.add(it) }
        assertEquals(ScreenAction.BLOCK, decision.action)
        assertEquals(emptyList<String>(), looked)
    }
}
