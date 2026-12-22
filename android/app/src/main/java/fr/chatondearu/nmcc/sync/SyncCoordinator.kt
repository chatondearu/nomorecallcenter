package fr.chatondearu.nmcc.sync

import fr.chatondearu.nmcc.matcher.expandCountryPrefixPatterns
import fr.chatondearu.nmcc.store.LocalRuleStore
import fr.chatondearu.nmcc.network.ApiClient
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
            require(base.isNotBlank()) { "URL de l’instance absente" }

            val since = prefs.getListRevision()
            val (revision, entries) = api.syncLists(base, since)
            store.applyListSync(revision, since, entries)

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

    suspend fun proposeToGlobal(personalRuleId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = prefs.getBaseUrl()
            require(base.isNotBlank() && api.hasSessionCookie(base)) {
                "Connectez-vous à une instance pour proposer une règle"
            }
            api.propose(base, personalRuleId)
        }
    }
}
