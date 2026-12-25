package fr.chatondearu.nmcc.network

import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.matcher.RuleEffect
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class MeUser(
    val id: String,
    val email: String,
    val name: String?,
    val role: String?,
)

data class SyncListEntry(
    val id: String,
    val pattern: String,
    val active: Boolean,
    val revision: Long,
    /** Slug of its named list, set on bundled entries only (ADR-016). */
    val list: String? = null,
)

/** [managedLists]: the lists the server names, on or off; an older server names none. */
data class ListSync(
    val revision: Long,
    val entries: List<SyncListEntry>,
    val managedLists: Set<String>,
)

data class SyncRule(
    val id: String,
    val pattern: String,
    val matchType: MatchType,
    val ttlPreset: String,
    val expiresAt: String?,
    val active: Boolean,
    val effect: RuleEffect = RuleEffect.BLOCK,
)

data class PrefixCount(val prefix: String, val count: Int)

data class StatsBundle(
    val scope: String,
    val screened7d: Int,
    val blocked7d: Int,
    val allowed7d: Int,
    val screened30d: Int,
    val blocked30d: Int,
    val allowed30d: Int,
    val topPrefixes: List<PrefixCount> = emptyList(),
    val recent: List<RecentEvent>,
)

data class RecentEvent(
    val id: String,
    val prefix: String?,
    val action: String,
    val occurredAt: String,
)

class ApiException(val status: Int, message: String) : Exception(message)

/** Why a sign-in did not open a session (AND-05). */
sealed class SignInFailure(cause: Throwable? = null) : Exception(cause) {
    class Unreachable(cause: Throwable? = null) : SignInFailure(cause)
    class NotAnInstance : SignInFailure()
    class BadCredentials : SignInFailure()
    /** An `http://` address in a build that only allows HTTPS. */
    class Insecure : SignInFailure()
    class Other(cause: Throwable? = null) : SignInFailure(cause)
}

/**
 * Better Auth cookie session + REST helpers (doc/api.md).
 * With a [cookieFile] the session survives a process restart: keep it out of backups.
 * [onSessionLost] runs on the calling thread when the server refuses the session: expired, or
 * gone with its account.
 */
class ApiClient(private val cookieFile: File? = null, private val onSessionLost: () -> Unit = {}) {
    private val cookies = SessionCookies(cookieFile)
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) =
                this@ApiClient.cookies.save(url.host, cookies)

            override fun loadForRequest(url: HttpUrl): List<Cookie> =
                cookies.of(url.host).filter { it.matches(url) }
        })
        // A refused cookie is an expired session: drop it, so no screen says "connected".
        .addInterceptor { chain ->
            val url = chain.request().url
            val signedIn = cookies.of(url.host).isNotEmpty()
            chain.proceed(chain.request()).also {
                if (it.code == 401) {
                    cookies.drop(url.host)
                    // A refused sign-in is not a lost session.
                    if (signedIn && !url.encodedPath.contains("/api/auth/")) onSessionLost()
                }
            }
        }
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun clearCookies() = cookies.clear()

    fun hasSessionCookie(baseUrl: String): Boolean {
        val host = baseUrl.toHttpUrlOrNull()?.host ?: return false
        return cookies.of(host).isNotEmpty()
    }

    /** Throws [SignInFailure]. The address is probed first, so a wrong one never gets the password. */
    fun signIn(baseUrl: String, email: String, password: String) {
        try {
            probeInstance(baseUrl)
            val body = JSONObject()
                .put("email", email)
                .put("password", password)
                .toString()
                .toRequestBody(jsonMedia)
            val req = Request.Builder()
                .url("$baseUrl/api/auth/sign-in/email")
                .post(body)
                .build()
            client.newCall(req).execute().use { resp ->
                when {
                    // 400 is a malformed e-mail: retrying as is cannot work either.
                    resp.code in listOf(400, 401, 403) -> throw SignInFailure.BadCredentials()
                    resp.code == 404 -> throw SignInFailure.NotAnInstance()
                    !resp.isSuccessful -> throw SignInFailure.Other()
                    jsonOrNull(resp.body?.string()) == null -> throw SignInFailure.NotAnInstance()
                }
            }
        } catch (e: IOException) {
            throw SignInFailure.Unreachable(e)
        } catch (e: IllegalArgumentException) {
            // The address is not a URL at all.
            throw SignInFailure.Unreachable(e)
        }
    }

    private fun probeInstance(baseUrl: String) {
        val req = Request.Builder().url("$baseUrl/api/health").get().build()
        client.newCall(req).execute().use { resp ->
            if (resp.code >= 500) throw SignInFailure.Other()
            val health = if (resp.isSuccessful) jsonOrNull(resp.body?.string()) else null
            if (health?.optString("service") != "nmcc-api") throw SignInFailure.NotAnInstance()
        }
    }

    private fun jsonOrNull(text: String?): JSONObject? = runCatching { JSONObject(text.orEmpty()) }.getOrNull()

    fun me(baseUrl: String): MeUser {
        val req = Request.Builder().url("$baseUrl/api/me").get().build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, text.ifBlank { "Unauthorized" })
            val user = JSONObject(text).getJSONObject("user")
            return MeUser(
                id = user.getString("id"),
                email = user.getString("email"),
                name = if (user.isNull("name")) null else user.optString("name"),
                role = if (user.isNull("role")) null else user.optString("role"),
            )
        }
    }

    fun syncLists(baseUrl: String, since: Long): ListSync {
        val req = Request.Builder()
            .url("$baseUrl/api/lists/sync?since=$since")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, text)
            val root = JSONObject(text)
            val revision = root.getLong("revision")
            val entries = root.getJSONArray("entries")
            val list = buildList {
                for (i in 0 until entries.length()) {
                    val e = entries.getJSONObject(i)
                    add(
                        SyncListEntry(
                            id = e.getString("id"),
                            pattern = e.getString("pattern"),
                            active = e.getBoolean("active"),
                            revision = e.getLong("revision"),
                        ),
                    )
                }
            }
            val lists = root.optJSONArray("lists") ?: JSONArray()
            val managed = List(lists.length()) { lists.getJSONObject(it).getString("slug") }.toSet()
            return ListSync(revision, list, managed)
        }
    }

    fun syncRules(baseUrl: String): List<SyncRule> {
        val req = Request.Builder().url("$baseUrl/api/rules/sync").get().build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, text)
            val rules = JSONObject(text).getJSONArray("rules")
            return buildList {
                for (i in 0 until rules.length()) {
                    val r = rules.getJSONObject(i)
                    add(
                        SyncRule(
                            id = r.getString("id"),
                            pattern = r.getString("pattern"),
                            matchType = parseMatchType(r.getString("matchType")),
                            ttlPreset = r.getString("ttlPreset"),
                            expiresAt = if (r.isNull("expiresAt")) null else r.getString("expiresAt"),
                            active = r.optBoolean("active", true),
                            effect = parseEffect(r.optString("effect", "block")),
                        ),
                    )
                }
            }
        }
    }

    fun deleteRule(baseUrl: String, ruleId: String) {
        val req = Request.Builder()
            .url("$baseUrl/api/rules/$ruleId")
            .delete()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code, resp.body?.string().orEmpty())
            }
        }
    }

    /** No preset sent: the server restarts the one the rule already has. */
    fun renewRule(baseUrl: String, ruleId: String) = postNoFields("$baseUrl/api/rules/$ruleId/renew")

    fun makeRulePermanent(baseUrl: String, ruleId: String) =
        postNoFields("$baseUrl/api/rules/$ruleId/make-permanent")

    /** `{}`, not an empty body: the server reads an empty one as `undefined` and answers 500. */
    private fun postNoFields(url: String) {
        val req = Request.Builder().url(url).post("{}".toRequestBody(jsonMedia)).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code, resp.body?.string().orEmpty())
            }
        }
    }

    fun createRule(
        baseUrl: String,
        pattern: String,
        matchType: String,
        ttlPreset: String,
        effect: String = "block",
    ): SyncRule {
        val body = JSONObject()
            .put("pattern", pattern)
            .put("matchType", matchType)
            .put("ttlPreset", ttlPreset)
            .put("effect", effect)
            .toString()
            .toRequestBody(jsonMedia)
        val req = Request.Builder().url("$baseUrl/api/rules").post(body).build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, text)
            val r = JSONObject(text).getJSONObject("rule")
            return SyncRule(
                id = r.getString("id"),
                pattern = r.getString("pattern"),
                matchType = parseMatchType(r.getString("matchType")),
                ttlPreset = r.getString("ttlPreset"),
                expiresAt = if (r.isNull("expiresAt")) null else r.getString("expiresAt"),
                active = r.optBoolean("active", true),
                effect = parseEffect(r.optString("effect", "block")),
            )
        }
    }

    fun propose(baseUrl: String, personalRuleId: String) =
        postProposal(baseUrl, JSONObject().put("personalRuleId", personalRuleId))

    fun propose(baseUrl: String, pattern: String, matchType: String) =
        postProposal(baseUrl, JSONObject().put("pattern", pattern).put("matchType", matchType))

    private fun postProposal(baseUrl: String, json: JSONObject) {
        val body = json.toString().toRequestBody(jsonMedia)
        val req = Request.Builder().url("$baseUrl/api/proposals").post(body).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code, resp.body?.string().orEmpty())
            }
        }
    }

    fun postEvent(
        baseUrl: String,
        prefix: String?,
        action: String,
        occurredAt: String?,
        number: String? = null,
    ) {
        val payload = JSONObject().put("action", action)
        if (!prefix.isNullOrBlank()) payload.put("prefix", prefix)
        if (!number.isNullOrBlank()) payload.put("number", number)
        if (!occurredAt.isNullOrBlank()) payload.put("occurredAt", occurredAt)
        val req = Request.Builder()
            .url("$baseUrl/api/events")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw ApiException(resp.code, resp.body?.string().orEmpty())
            }
        }
    }

    fun statsMe(baseUrl: String): StatsBundle = parseStats(getJson(baseUrl, "/api/stats/me"))

    fun statsInstance(baseUrl: String): StatsBundle = parseStats(getJson(baseUrl, "/api/stats/instance"))

    private fun getJson(baseUrl: String, path: String): JSONObject {
        val req = Request.Builder().url("$baseUrl$path").get().build()
        client.newCall(req).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw ApiException(resp.code, text)
            return JSONObject(text)
        }
    }

    private fun parseStats(root: JSONObject): StatsBundle {
        val c7 = root.getJSONObject("counters").getJSONObject("7d")
        val c30 = root.getJSONObject("counters").getJSONObject("30d")
        val recentArr = root.optJSONArray("recent") ?: JSONArray()
        val topArr = root.optJSONArray("topPrefixes") ?: JSONArray()
        val topPrefixes = buildList {
            for (i in 0 until topArr.length()) {
                val e = topArr.getJSONObject(i)
                val prefix = e.optString("prefix")
                if (prefix.isNotBlank()) add(PrefixCount(prefix, e.optInt("count")))
            }
        }
        val recent = buildList {
            for (i in 0 until recentArr.length()) {
                val e = recentArr.getJSONObject(i)
                add(
                    RecentEvent(
                        id = e.getString("id"),
                        prefix = if (e.isNull("prefix")) null else e.optString("prefix"),
                        action = e.getString("action"),
                        occurredAt = e.getString("occurredAt"),
                    ),
                )
            }
        }
        return StatsBundle(
            scope = root.getString("scope"),
            screened7d = c7.optInt("screened"),
            blocked7d = c7.optInt("blocked"),
            allowed7d = c7.optInt("allowed"),
            screened30d = c30.optInt("screened"),
            blocked30d = c30.optInt("blocked"),
            allowed30d = c30.optInt("allowed"),
            topPrefixes = topPrefixes,
            recent = recent,
        )
    }

    private fun parseMatchType(raw: String): MatchType =
        if (raw.equals("exact", ignoreCase = true)) MatchType.EXACT else MatchType.PREFIX

    private fun parseEffect(raw: String): RuleEffect =
        if (raw.equals("allow", ignoreCase = true)) RuleEffect.ALLOW else RuleEffect.BLOCK
}
