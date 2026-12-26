package fr.chatondearu.nmcc.matcher

/**
 * Pure call-rule matcher (prefix/exact + TTL). No Android deps — unit-testable on JVM.
 * Mirrors server semantics from @nmcc/db ttl helpers (ADR-007).
 *
 * FR national numbers starting with 0 are canonicalized to E.164 without '+'
 * (0612345678 → 33612345678) so rules and inbound handles match either form.
 */

enum class MatchType {
    EXACT,
    PREFIX,
}

enum class RuleEffect {
    ALLOW,
    BLOCK,
}

enum class ScreenAction {
    /** Silent reject: disallow, reject, skip call log, skip system notification. */
    BLOCK,
    /** Let the call through. */
    ALLOW,
}

data class ListEntry(
    val pattern: String,
    val active: Boolean = true,
)

data class PersonalRule(
    val pattern: String,
    val matchType: MatchType,
    /** Null means permanent (ADR-007). */
    val expiresAtEpochMs: Long? = null,
    val effect: RuleEffect = RuleEffect.BLOCK,
)

/** The screening step that decided the call. */
enum class ScreenReason {
    HIDDEN,
    USER_ALLOW,
    USER_BLOCK,
    CONTACT,
    NOT_IN_CONTACTS,
    LIST,
    NO_MATCH,
}

data class ScreenDecision(
    val action: ScreenAction,
    /** Digits-only caller number used for matching, or null if unavailable. */
    val normalizedNumber: String?,
    val reason: ScreenReason,
    /** Pattern of the rule or list entry that matched, else null. */
    val matchedPattern: String? = null,
)

/**
 * Digits-only, FR-aware canonical form (2–15 chars).
 * - strips non-digits
 * - drops leading international `00`
 * - maps national `0…` → `33…` (France-first product)
 */
fun normalizeNumber(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    var digits = raw.filter { it.isDigit() }
    if (digits.startsWith("00")) digits = digits.drop(2)
    if (digits.startsWith("0")) digits = "33" + digits.drop(1)
    if (digits.length < 2 || digits.length > 15) return null
    return digits
}

fun isRuleActive(expiresAtEpochMs: Long?, nowEpochMs: Long): Boolean {
    return expiresAtEpochMs == null || expiresAtEpochMs > nowEpochMs
}

fun matchesPattern(number: String, pattern: String, matchType: MatchType): Boolean {
    return when (matchType) {
        MatchType.EXACT -> number == pattern
        MatchType.PREFIX -> number.startsWith(pattern)
    }
}

/**
 * Expand a user-entered local pattern into national + international digit forms.
 *
 * For France ([countryCallingCode] `33`): entering `783`, `0783`, or `33783` yields
 * both `0783…` and `33783…` so rules cover either presentation without duplicate work.
 * Other countries: international form only (`[cc]` + national-significant digits).
 */
fun expandCountryPrefixPatterns(countryCallingCode: String, rawLocal: String): List<String> {
    val cc = countryCallingCode.filter { it.isDigit() }
    require(cc.isNotEmpty() && cc.length <= 3) { "Invalid country calling code" }

    var local = rawLocal.filter { it.isDigit() }
    require(local.length >= 2) { "Le motif doit contenir au moins 2 chiffres" }

    if (local.startsWith("00")) local = local.drop(2)
    if (local.startsWith(cc)) local = local.drop(cc.length)

    return when (cc) {
        "33" -> {
            val national = if (local.startsWith("0")) local else "0$local"
            val international = cc + national.drop(1)
            listOf(national, international)
                .map { it.take(15) }
                .filter { it.length in 2..15 }
                .distinct()
        }
        else -> {
            val significant = if (local.startsWith("0")) local.drop(1) else local
            val international = (cc + significant).take(15)
            require(international.length in 2..15) { "Le motif doit contenir 2 à 15 chiffres" }
            listOf(international)
        }
    }
}

/**
 * Screening order (PRD-172), first match wins:
 * 1. No caller number → block only if hidden-number blocking or contacts-only is on.
 * 2. Active personal allow → allow.
 * 3. Active personal block → block, contact or not.
 * 4. Device contact → allow, even if listed.
 * 5. Contacts-only → block.
 * 6. Block list entry → block.
 * 7. Otherwise allow.
 * List entries are prefix matches. Contacts are not uploaded; [isDeviceContact] is local.
 */
fun decideScreen(
    rawNumber: String?,
    listEntries: Iterable<ListEntry>,
    personalRules: Iterable<PersonalRule>,
    nowEpochMs: Long = System.currentTimeMillis(),
    blockHiddenNumbers: Boolean = false,
    contactsOnly: Boolean = false,
    isDeviceContact: Boolean = false,
): ScreenDecision {
    val number = normalizeNumber(rawNumber)
    if (number == null) {
        val block = blockHiddenNumbers || contactsOnly
        val action = if (block) ScreenAction.BLOCK else ScreenAction.ALLOW
        return ScreenDecision(action, null, ScreenReason.HIDDEN)
    }

    fun matchingRule(effect: RuleEffect): String? = personalRules.firstNotNullOfOrNull { rule ->
        if (rule.effect != effect || !isRuleActive(rule.expiresAtEpochMs, nowEpochMs)) return@firstNotNullOfOrNull null
        normalizeNumber(rule.pattern)?.takeIf { matchesPattern(number, it, rule.matchType) }
    }

    matchingRule(RuleEffect.ALLOW)?.let {
        return ScreenDecision(ScreenAction.ALLOW, number, ScreenReason.USER_ALLOW, it)
    }
    matchingRule(RuleEffect.BLOCK)?.let {
        return ScreenDecision(ScreenAction.BLOCK, number, ScreenReason.USER_BLOCK, it)
    }

    if (isDeviceContact) {
        return ScreenDecision(ScreenAction.ALLOW, number, ScreenReason.CONTACT)
    }
    if (contactsOnly) {
        return ScreenDecision(ScreenAction.BLOCK, number, ScreenReason.NOT_IN_CONTACTS)
    }

    for (entry in listEntries) {
        if (!entry.active) continue
        val pattern = normalizeNumber(entry.pattern) ?: continue
        if (matchesPattern(number, pattern, MatchType.PREFIX)) {
            return ScreenDecision(ScreenAction.BLOCK, number, ScreenReason.LIST, pattern)
        }
    }

    return ScreenDecision(ScreenAction.ALLOW, number, ScreenReason.NO_MATCH)
}
