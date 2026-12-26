package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.expandCountryPrefixPatterns
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.SyncListEntry
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.ui.components.formatExpiry
import fr.chatondearu.nmcc.ui.components.formatPhone
import java.time.Instant

/*
 * A French rule is stored twice, as "07…" and "337…", and both match the same calls. A row is
 * the group: switching off or deleting only one of the two would change nothing.
 */

data class RuleRowModel(val rules: List<SyncRule>, val expiresAt: String?, val expired: Boolean) {
    private val first get() = rules.first()
    val ids: List<String> get() = rules.map { it.id }
    val effect: RuleEffect get() = first.effect
    val ttlPreset: String get() = (rules.firstOrNull { it.expiresAt == expiresAt } ?: first).ttlPreset
    val permanent: Boolean get() = expiresAt == null
    val active: Boolean get() = !expired && rules.any { it.active }
    val title: String get() = formatPattern(first.pattern, first.matchType)

    fun support(now: Instant = Instant.now()): String = listOfNotNull(
        effectWord(effect),
        formatExpiry(expiresAt, now),
        // The server marks an expired rule inactive: that is not the member's switch.
        "désactivée".takeIf { !expired && !active },
    ).joinToString(" · ")
}

fun effectWord(effect: RuleEffect): String = if (effect == RuleEffect.ALLOW) "Autoriser" else "Bloquer"

/** The tabs of the rules screen: a personal rule sits in the tab of its effect. */
enum class RulesTab { BLOCKED, ALLOWED, SHARED }

fun rulesTab(effect: RuleEffect): RulesTab = if (effect == RuleEffect.ALLOW) RulesTab.ALLOWED else RulesTab.BLOCKED

/** Where "see the rule" leads for a decision taken on a call or on a tested number. */
fun rulesTab(source: MatchSource?, blocked: Boolean): RulesTab =
    if (source == MatchSource.LIST_ARCEP || source == MatchSource.LIST_SHARED) {
        RulesTab.SHARED
    } else {
        rulesTab(if (blocked) RuleEffect.BLOCK else RuleEffect.ALLOW)
    }

/** The rule form behind the button of a tab: its defaults follow the tab. */
fun newRuleRoute(tab: RulesTab): String =
    if (tab == RulesTab.ALLOWED) "rule-form?effect=allow&match=exact&ttl=permanent" else "rule-form"

/** A prefix ends with an ellipsis, an exact number is printed in full. */
fun formatPattern(pattern: String, matchType: MatchType): String =
    formatPhone(normalizeNumber(pattern) ?: pattern) + if (matchType == MatchType.PREFIX) "…" else ""

private fun instantOf(iso: String?): Instant? = iso?.let { runCatching { Instant.parse(it) }.getOrNull() }

/** Soonest expiry first, permanent rules last (a missing or unreadable expiry is permanent). */
fun ruleRows(rules: List<SyncRule>, now: Instant = Instant.now()): List<RuleRowModel> = rules
    .groupBy { Triple(normalizeNumber(it.pattern) ?: it.pattern, it.matchType, it.effect) }
    .values
    .map { group ->
        // The longest lived one is what really applies.
        val until = if (group.any { instantOf(it.expiresAt) == null }) {
            null
        } else {
            group.maxBy { instantOf(it.expiresAt)!! }.expiresAt
        }
        RuleRowModel(group, until, expired = instantOf(until)?.let { it <= now } ?: false)
    }
    .sortedBy { instantOf(it.expiresAt) ?: Instant.MAX }

/** One shared list prefix; [entries] are its national and international forms. */
data class ListRowModel(val entries: List<SyncListEntry>) {
    val ids: List<String> get() = entries.map { it.id }

    // Bundled entries carry an "npv-" id; anything else came from the instance (as in matchSource).
    val arcep: Boolean get() = entries.all { it.id.startsWith("npv-") }
    val active: Boolean get() = entries.any { it.active }
    val title: String get() = formatPattern(entries.first().pattern, MatchType.PREFIX)
    val support: String
        get() = listOfNotNull("Bloquer", "démarchage".takeIf { arcep }, "désactivée".takeIf { !active })
            .joinToString(" · ")
}

fun listRows(entries: List<SyncListEntry>): List<ListRowModel> = entries
    .groupBy { normalizeNumber(it.pattern) ?: it.pattern }
    .toSortedMap()
    .values
    .map(::ListRowModel)

private val ttlDurations = mapOf("1h" to "1 heure", "24h" to "24 heures", "7d" to "7 jours", "30d" to "30 jours")

/** "Prolonger de 7 jours": renewing restarts the preset of the rule. */
fun renewLabel(preset: String): String = ttlDurations[preset]?.let { "Prolonger de $it" } ?: "Prolonger"

private const val FRENCH_NUMBER_DIGITS = 11

/**
 * What the form will store, as one international pattern. [countryCode] is null for a prefilled
 * number of a country the menu does not list: it is kept as is.
 */
fun rulePreview(countryCode: String?, typed: String): String? {
    val patterns = if (countryCode == null) {
        listOf(typed.filter { it.isDigit() }).filter { it.length >= 2 }
    } else {
        runCatching { expandCountryPrefixPatterns(countryCode, typed) }.getOrDefault(emptyList())
    }
    // The international form is the last one.
    return patterns.lastOrNull()
}

/** The sentence under the number field: what the rule will do. */
fun ruleSentence(matchType: MatchType, effect: RuleEffect, preset: String): String {
    val verb = if (effect == RuleEffect.ALLOW) "Autorise" else "Bloque"
    val duration = ttlDurations[preset]?.let { "pendant $it" } ?: "en permanence"
    val scope = if (matchType == MatchType.EXACT) "ce numéro" else "tous les numéros qui commencent ainsi"
    return "$verb $duration $scope."
}

/** An exact rule on part of a French number would never match: null when the number is fine. */
fun exactNumberError(countryCode: String?, typed: String, matchType: MatchType): String? {
    if (matchType != MatchType.EXACT || countryCode != "33") return null
    val missing = FRENCH_NUMBER_DIGITS - (rulePreview(countryCode, typed)?.length ?: return null)
    return when {
        missing > 0 -> "Numéro incomplet : il manque $missing chiffre${if (missing > 1) "s" else ""}. " +
            "Complétez-le, ou choisissez « Début de numéro »."
        missing < 0 -> "Numéro trop long. Vérifiez-le, ou choisissez « Début de numéro »."
        else -> null
    }
}
