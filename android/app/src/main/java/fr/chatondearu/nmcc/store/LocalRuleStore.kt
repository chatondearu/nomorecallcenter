package fr.chatondearu.nmcc.store

import fr.chatondearu.nmcc.matcher.ListEntry
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.PersonalRule
import fr.chatondearu.nmcc.matcher.RuleEffect
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.SyncListEntry
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.prefs.AppPrefs
import fr.chatondearu.nmcc.prefs.ListSnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Persists synced list entries + personal rules for CallScreeningService (offline).
 */
class LocalRuleStore(private val prefs: AppPrefs) {

    suspend fun loadListEntries(): List<ListEntry> {
        return loadAllListEntries()
            .filter { it.active }
            .map { ListEntry(pattern = it.pattern, active = true) }
    }

    /**
     * The bundled and the server list together (ADR-016). The server's replaces the bundled entries
     * of the lists it manages, on or off.
     */
    suspend fun loadAllListEntries(): List<SyncListEntry> {
        val server = prefs.getServerList()
        val bundled = decodeList(prefs.getBundleList().json).filterNot { it.list in server.managedLists }
        return bundled + decodeList(server.json)
    }

    /** The switch is per prefix: the bundled twin of a server entry follows, even while hidden. */
    suspend fun setListEntryActive(id: String, active: Boolean) {
        val all = decodeList(prefs.getBundleList().json) + decodeList(prefs.getServerList().json)
        val key = all.firstOrNull { it.id == id }?.let(::patternKey) ?: return
        val toggle = { list: ListSnapshot ->
            val entries = decodeList(list.json).map { if (patternKey(it) == key) it.copy(active = active) else it }
            list.copy(json = encodeList(entries))
        }
        prefs.updateBundleList(toggle)
        prefs.updateServerList(transform = toggle)
    }

    suspend fun loadPersonalRules(nowEpochMs: Long = System.currentTimeMillis()): List<PersonalRule> {
        return loadSyncRules()
            .filter { it.active }
            .map { rule ->
                PersonalRule(
                    pattern = rule.pattern,
                    matchType = rule.matchType,
                    expiresAtEpochMs = rule.expiresAt?.let { parseIso(it) },
                    effect = rule.effect,
                )
            }
            .filter { rule ->
                val expires = rule.expiresAtEpochMs
                expires == null || expires > nowEpochMs
            }
    }

    suspend fun setPersonalRuleActive(id: String, active: Boolean) {
        saveRules(loadSyncRules().map { if (it.id == id) it.copy(active = active) else it })
    }

    /** Offline rules only: restarts the duration of [id], or ends it for good (ADR-007). */
    suspend fun restartLocalRule(id: String, permanent: Boolean) {
        saveRules(
            loadSyncRules().map {
                if (it.id != id) return@map it
                val preset = if (permanent) "permanent" else it.ttlPreset
                it.copy(ttlPreset = preset, expiresAt = expiresIsoFor(preset), active = true)
            },
        )
    }

    suspend fun removePersonalRule(id: String) {
        saveRules(loadSyncRules().filter { it.id != id })
    }

    /** Replaces the bundled list when the asset is newer than the stored one. */
    suspend fun applyBundle(revision: Long, entriesJson: String) {
        prefs.updateBundleList { stored ->
            if (stored.revision >= revision) return@updateBundleList stored
            val entries = keepSwitchedOff(decodeList(entriesJson), decodeList(stored.json))
            ListSnapshot(revision, encodeList(entries))
        }
    }

    suspend fun applyListSync(
        baseUrl: String,
        revision: Long,
        since: Long,
        incoming: List<SyncListEntry>,
        managedLists: Set<String> = emptySet(),
    ) {
        val bundled = decodeList(prefs.getBundleList().json)
        prefs.updateServerList(from = baseUrl) { stored ->
            val old = decodeList(stored.json)
            val entries = if (since == 0L) {
                incoming.filter { it.active }
            } else {
                val current = old.associateBy { it.id }.toMutableMap()
                for (e in incoming) {
                    if (!e.active) current.remove(e.id) else current[e.id] = e
                }
                current.values.toList()
            }
            // A seed sends every entry again, and a new server entry hides its bundled twin.
            ListSnapshot(revision, encodeList(keepSwitchedOff(entries, old + bundled)), managedLists)
        }
    }

    /** A replacement must not switch back on what the member switched off on this phone. */
    private fun keepSwitchedOff(next: List<SyncListEntry>, old: List<SyncListEntry>): List<SyncListEntry> {
        val off = old.filterNot { it.active }.map(::patternKey).toSet()
        return next.map { if (patternKey(it) in off) it.copy(active = false) else it }
    }

    private fun patternKey(entry: SyncListEntry): String = normalizeNumber(entry.pattern) ?: entry.pattern

    suspend fun saveRules(rules: List<SyncRule>) {
        val arr = JSONArray()
        for (r in rules) {
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("pattern", r.pattern)
                    .put("matchType", if (r.matchType == MatchType.EXACT) "exact" else "prefix")
                    .put("ttlPreset", r.ttlPreset)
                    .put("expiresAt", r.expiresAt)
                    .put("active", r.active)
                    .put("effect", if (r.effect == RuleEffect.ALLOW) "allow" else "block"),
            )
        }
        prefs.setRulesJson(arr.toString())
    }

    /** Offline personal rule(s) — no API. TTL presets match server ADR-007. */
    suspend fun addLocalRule(pattern: String, matchType: String, ttlPreset: String, effect: String = "block") {
        addLocalRules(listOf(pattern), matchType, ttlPreset, effect)
    }

    suspend fun addLocalRules(
        patterns: List<String>,
        matchType: String,
        ttlPreset: String,
        effect: String = "block",
    ): List<String> {
        require(patterns.isNotEmpty()) { "Aucun motif" }
        val expiresAt = expiresIsoFor(ttlPreset)
        val type = if (matchType.equals("exact", true)) MatchType.EXACT else MatchType.PREFIX
        val ruleEffect = if (effect.equals("allow", true)) RuleEffect.ALLOW else RuleEffect.BLOCK
        val existing = loadSyncRules().toMutableList()
        val now = System.currentTimeMillis()
        // Only a rule that still does the job makes the new one a duplicate: one that is off,
        // expired, or temporary when a permanent one is asked, does not.
        val existingKeys = existing
            .filter { rule ->
                val until = rule.expiresAt?.let { parseIso(it) }
                rule.active && (until == null || (expiresAt != null && until > now))
            }
            .map { ruleKey(it.pattern, it.matchType, it.effect) }
            .toHashSet()
        val created = mutableListOf<String>()
        patterns.forEachIndexed { index, pattern ->
            val digits = pattern.filter { it.isDigit() }
            require(digits.length in 2..15) { "Le motif doit contenir 2 à 15 chiffres" }
            val key = ruleKey(digits, type, ruleEffect)
            if (key in existingKeys) return@forEachIndexed
            existing += SyncRule(
                id = "local-${now + index}",
                pattern = digits,
                matchType = type,
                ttlPreset = ttlPreset,
                expiresAt = expiresAt,
                active = true,
                effect = ruleEffect,
            )
            existingKeys += key
            created += "local-${now + index}"
        }
        saveRules(existing)
        return created
    }

    private fun expiresIsoFor(ttlPreset: String): String? {
        val now = Instant.now()
        val until = when (ttlPreset) {
            "1h" -> now.plusSeconds(3600)
            "24h" -> now.plusSeconds(86_400)
            "7d" -> now.plusSeconds(7 * 86_400L)
            "30d" -> now.plusSeconds(30 * 86_400L)
            else -> return null
        }
        return until.toString()
    }

    suspend fun loadSyncRules(): List<SyncRule> {
        val arr = JSONArray(prefs.getRulesJson())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SyncRule(
                        id = o.getString("id"),
                        pattern = o.getString("pattern"),
                        matchType = if (o.getString("matchType").equals("exact", true)) {
                            MatchType.EXACT
                        } else {
                            MatchType.PREFIX
                        },
                        ttlPreset = o.optString("ttlPreset", "permanent"),
                        expiresAt = if (o.isNull("expiresAt")) null else o.optString("expiresAt"),
                        active = o.optBoolean("active", true),
                        effect = if (o.optString("effect", "block").equals("allow", true)) {
                            RuleEffect.ALLOW
                        } else {
                            RuleEffect.BLOCK
                        },
                    ),
                )
            }
        }
    }

    private fun encodeList(entries: List<SyncListEntry>): String {
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("pattern", e.pattern)
                    .put("active", e.active)
                    .put("revision", e.revision)
                    // A null value is not written.
                    .put("list", e.list),
            )
        }
        return arr.toString()
    }

    private fun decodeList(json: String): List<SyncListEntry> {
        val arr = JSONArray(json)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SyncListEntry(
                        id = o.getString("id"),
                        pattern = o.getString("pattern"),
                        active = o.optBoolean("active", true),
                        revision = o.optLong("revision", 0),
                        list = o.optString("list").ifEmpty { null },
                    ),
                )
            }
        }
    }

    private fun ruleKey(pattern: String, matchType: MatchType, effect: RuleEffect): String =
        "$pattern|$matchType|$effect"

    private fun parseIso(iso: String): Long? = runCatching {
        Instant.parse(iso).toEpochMilli()
    }.getOrNull()
}
