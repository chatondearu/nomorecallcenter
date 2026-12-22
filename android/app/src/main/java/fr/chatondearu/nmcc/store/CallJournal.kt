package fr.chatondearu.nmcc.store

import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.matcher.ScreenDecision
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.SyncListEntry
import org.json.JSONArray

const val HIDDEN_NUMBER = "Numéro masqué"

/** Why a call got its result, as the journal words it. Stored by name. */
enum class MatchSource(val label: String) {
    LIST_ARCEP("Liste ARCEP"),
    LIST_SHARED("Liste partagée"),
    RULE("règle personnelle"),
    NOT_IN_CONTACTS("hors contacts"),
    CONTACT("contact"),
    HIDDEN("numéros masqués"),
}

/** One screened call. [pattern] is what matched, blank when nothing did. */
data class JournalEntry(
    val number: String,
    val pattern: String,
    val at: String,
    val blocked: Boolean,
    val source: MatchSource? = null,
) {
    /** Deep-link key: the time and number the journal already holds. */
    val key: String get() = "$at|$number"

    /** Digits to build a rule from, null for a hidden number. */
    val digits: String? get() = number.takeIf { it != HIDDEN_NUMBER }

    val summary: String
        get() = listOfNotNull(if (blocked) "Bloqué" else "Autorisé", source?.label).joinToString(" · ")
}

/**
 * Names the source of [decision], following the order of `decideScreen`: allow rule,
 * contacts-only, list, block rule.
 */
fun matchSource(
    decision: ScreenDecision,
    listEntries: List<SyncListEntry>,
    contactsOnly: Boolean,
): MatchSource? {
    val matched = decision.matchedPattern
    if (decision.action == ScreenAction.ALLOW) {
        return when {
            matched != null -> MatchSource.RULE
            contactsOnly && decision.normalizedNumber != null -> MatchSource.CONTACT
            else -> null
        }
    }
    if (decision.normalizedNumber == null) return MatchSource.HIDDEN
    if (matched == null) return MatchSource.NOT_IN_CONTACTS
    val entry = listEntries.firstOrNull { it.active && normalizeNumber(it.pattern) == matched }
        ?: return MatchSource.RULE
    // Bundled entries carry an "npv-" id; anything else came from the instance.
    return if (entry.id.startsWith("npv-")) MatchSource.LIST_ARCEP else MatchSource.LIST_SHARED
}

/** Newest first. Entries written before allowed calls were journaled have no action: blocked. */
fun parseJournal(raw: String): List<JournalEntry> {
    val arr = runCatching { JSONArray(raw) }.getOrDefault(JSONArray())
    return (arr.length() - 1 downTo 0).mapNotNull { i ->
        val o = arr.optJSONObject(i) ?: return@mapNotNull null
        JournalEntry(
            number = o.optString("number").ifBlank { HIDDEN_NUMBER },
            pattern = o.optString("pattern"),
            at = o.optString("at"),
            blocked = o.optString("action") != "allowed",
            source = MatchSource.entries.firstOrNull { it.name == o.optString("source") },
        )
    }
}
