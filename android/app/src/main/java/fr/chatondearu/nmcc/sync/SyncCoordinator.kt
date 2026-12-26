package fr.chatondearu.nmcc.sync

import fr.chatondearu.nmcc.matcher.expandCountryPrefixPatterns
import fr.chatondearu.nmcc.store.LocalRuleStore
import fr.chatondearu.nmcc.network.ApiClient
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.prefs.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncCoordinator(
    private val api: ApiClient,
    private val prefs: AppPrefs,
    private val store: LocalRuleStore,
) {
    suspend fun syncAll(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = prefs.getBaseUrl()
            require(base.isNotBlank()) { "Adresse de l’instance absente" }

            val since = prefs.getServerList().revision
            val (revision, entries, managed) = api.syncLists(base, since)
            store.applyListSync(base, revision, since, entries, managed)

            val rules = api.syncRules(base)
            store.saveRules(rules)
        }
    }

    /**
     * @param countryCallingCode dial code without '+' (e.g. `33`); expands FR to national + intl forms.
     * Null when [pattern] is already a full international number: it is kept as is.
     * @return the ids of the rules this call created, and only those (what an undo may delete).
     */
    suspend fun createPersonalRule(
        pattern: String,
        matchType: String,
        ttlPreset: String,
        countryCallingCode: String? = "33",
        effect: String = "block",
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val patterns = if (countryCallingCode == null) {
                    listOf(pattern.filter { it.isDigit() })
                } else {
                    expandCountryPrefixPatterns(countryCallingCode, pattern)
                }
                val base = prefs.getBaseUrl()
                if (base.isBlank() || !api.hasSessionCookie(base)) {
                    return@runCatching store.addLocalRules(patterns, matchType, ttlPreset, effect)
                }
                val created = patterns.map { api.createRule(base, it, matchType, ttlPreset, effect).id }
                store.saveRules(api.syncRules(base))
                created
            }
        }

    suspend fun deletePersonalRule(ruleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = prefs.getBaseUrl()
            if (base.isNotBlank() && api.hasSessionCookie(base) && !ruleId.startsWith("local-")) {
                api.deleteRule(base, ruleId)
                val rules = api.syncRules(base)
                store.saveRules(rules)
            } else {
                store.removePersonalRule(ruleId)
            }
        }
    }

    /**
     * Undo of a delete. The switched-off ones are switched off after the last creation: each
     * creation syncs, and the server marks every unexpired rule active.
     */
    suspend fun restorePersonalRules(rules: List<SyncRule>, switchedOff: List<SyncRule>): Result<Unit> {
        val off = mutableListOf<String>()
        val results = rules.map { rule ->
            createPersonalRule(
                pattern = rule.pattern,
                matchType = rule.matchType.name.lowercase(),
                ttlPreset = rule.ttlPreset,
                countryCallingCode = null,
                effect = rule.effect.name.lowercase(),
            ).onSuccess { if (rule in switchedOff) off += it }
        }
        off.forEach { store.setPersonalRuleActive(it, false) }
        return runCatching { results.forEach { it.getOrThrow() } }
    }

    /**
     * One-tap permanent allow of a full international [number]. An exact allow already there
     * (temporary, expired or switched off) is made permanent instead of getting a twin.
     * @return the undo, back to the rules as they were.
     */
    suspend fun allowNumber(number: String): Result<suspend () -> Result<Unit>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = prefs.getBaseUrl()
            val signedIn = base.isNotBlank() && api.hasSessionCookie(base)
            // Signed out, a server rule cannot be changed: an offline one is added next to it.
            val previous = store.loadSyncRules().filter {
                it.isExactAllowOf(number) && (signedIn || it.id.startsWith("local-"))
            }
            val undo: suspend () -> Result<Unit> = if (previous.isEmpty()) {
                val created = createPersonalRule(number, "exact", "permanent", null, "allow").getOrThrow()
                val delete: suspend () -> Result<Unit> = {
                    val results = created.map { deletePersonalRule(it) }
                    runCatching { results.forEach { it.getOrThrow() } }
                }
                delete
            } else {
                previous.forEach { makeRulePermanent(it.id).getOrThrow() }
                val restore: suspend () -> Result<Unit> = { restoreAllows(previous) }
                restore
            }
            undo
        }
    }

    /**
     * Removes the exact allows of [number]; a prefix that covers it stays.
     * @return the undo.
     */
    suspend fun removeAllow(number: String): Result<suspend () -> Result<Unit>> = withContext(Dispatchers.IO) {
        runCatching {
            val removed = store.loadSyncRules().filter { it.isExactAllowOf(number) && it.isInForce() }
            removed.forEach { deletePersonalRule(it.id).getOrThrow() }
            val undo: suspend () -> Result<Unit> = { restoreAllows(removed) }
            undo
        }
    }

    /**
     * Puts [previous] back. An offline rule comes back as it was; the server cannot set an end
     * date, so a temporary rule of the instance restarts its duration, and an expired one is dropped.
     */
    private suspend fun restoreAllows(previous: List<SyncRule>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val (offline, server) = previous.partition { it.id.startsWith("local-") }
            val present = store.loadSyncRules().map { it.id }.toSet()
            val (kept, lost) = server.partition { it.expiresAt == null && it.id in present }
            lost.filter { it.id in present }.forEach { deletePersonalRule(it.id).getOrThrow() }
            val alive = lost.filter { it.expiresAt == null || isAhead(it.expiresAt) }
            restorePersonalRules(alive, alive.filterNot { it.active }).getOrThrow()
            // Last: every call to the instance replaces the stored rules.
            kept.forEach { store.setPersonalRuleActive(it.id, it.active) }
            val ids = offline.map { it.id }.toSet()
            store.saveRules(store.loadSyncRules().filterNot { it.id in ids } + offline)
        }
    }

    suspend fun renewRule(ruleId: String): Result<Unit> = changeLifetime(ruleId, permanent = false)

    suspend fun makeRulePermanent(ruleId: String): Result<Unit> = changeLifetime(ruleId, permanent = true)

    /** The server is the source of truth (ADR-007): only an offline rule is changed here. */
    private suspend fun changeLifetime(ruleId: String, permanent: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (ruleId.startsWith("local-")) {
                    store.restartLocalRule(ruleId, permanent)
                    return@runCatching
                }
                val base = prefs.getBaseUrl()
                require(base.isNotBlank() && api.hasSessionCookie(base)) { "Session absente" }
                if (permanent) api.makeRulePermanent(base, ruleId) else api.renewRule(base, ruleId)
                store.saveRules(api.syncRules(base))
            }
        }

    /** A rule the server does not know (made offline) is sent by its pattern. */
    suspend fun proposeToGlobal(rule: SyncRule): Result<Unit> = propose { base ->
        if (rule.id.startsWith("local-")) {
            api.propose(base, rule.pattern, rule.matchType.name.lowercase())
        } else {
            api.propose(base, rule.id)
        }
    }

    suspend fun proposeNumber(number: String): Result<Unit> = propose { api.propose(it, number, "exact") }

    private suspend fun propose(send: (baseUrl: String) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = prefs.getBaseUrl()
            require(base.isNotBlank() && api.hasSessionCookie(base)) { "Session absente" }
            send(base)
        }
    }
}
