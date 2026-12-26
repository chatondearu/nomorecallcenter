package fr.chatondearu.nmcc.sync

import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.matchesPattern
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.SyncRule
import java.time.Instant

internal fun isAhead(iso: String): Boolean =
    runCatching { Instant.parse(iso).isAfter(Instant.now()) }.getOrDefault(true)

internal fun SyncRule.isInForce(): Boolean = active && expiresAt.let { it == null || isAhead(it) }

internal fun SyncRule.isExactAllowOf(number: String): Boolean =
    effect == RuleEffect.ALLOW && matchType == MatchType.EXACT && normalizeNumber(pattern) == number

/** How the personal rules allow one number, as the call sheet offers it. */
data class AllowState(
    /** An exact allow is in force: it can be removed. */
    val exact: Boolean,
    /** The prefix that allows the number, when no exact rule does. */
    val prefix: String?,
    /** Allowed with no end date: nothing left to add. */
    val permanent: Boolean,
) {
    val allowed: Boolean get() = exact || prefix != null

    fun offersAllow(blockedCall: Boolean): Boolean = !permanent && (blockedCall || exact)
}

fun allowStateOf(rules: List<SyncRule>, number: String): AllowState {
    val allows = rules.filter { rule ->
        val pattern = normalizeNumber(rule.pattern)
        rule.effect == RuleEffect.ALLOW && rule.isInForce() && pattern != null &&
            matchesPattern(number, pattern, rule.matchType)
    }
    val exact = allows.any { it.matchType == MatchType.EXACT }
    return AllowState(
        exact = exact,
        prefix = if (exact) null else allows.firstOrNull()?.let { normalizeNumber(it.pattern) },
        permanent = allows.any { it.expiresAt == null },
    )
}
