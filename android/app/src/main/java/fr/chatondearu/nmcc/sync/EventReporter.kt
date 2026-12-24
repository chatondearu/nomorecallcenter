package fr.chatondearu.nmcc.sync

import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.matcher.ScreenDecision
import fr.chatondearu.nmcc.matcher.normalizeNumber
import fr.chatondearu.nmcc.network.ApiClient
import fr.chatondearu.nmcc.prefs.AppPrefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Best-effort ingest of incoming calls and blocked SMS, with a small offline queue.
 * Sends the number (ADR-010) and its prefix; the instance computes the keyed hash.
 */
class EventReporter(
    private val api: ApiClient,
    private val prefs: AppPrefs,
    private val scope: CoroutineScope,
) {
    fun enqueueAfterScreen(decision: ScreenDecision) {
        scope.launch(Dispatchers.IO) {
            record(decision)
            flush()
        }
    }

    /** Queued only when signed in to a server the user consented to: nothing is kept otherwise. */
    suspend fun record(decision: ScreenDecision) {
        val base = prefs.getBaseUrl()
        if (!api.hasSessionCookie(base)) return
        val action = when (decision.action) {
            ScreenAction.BLOCK -> "blocked"
            ScreenAction.ALLOW -> "allowed"
        }
        val number = decision.normalizedNumber
        val item = JSONObject()
            .put("prefix", number?.take(8)?.takeIf { it.length >= 2 })
            .put("action", action)
            .put("occurredAt", Instant.now().toString())
            .put("number", number)
        prefs.updateEventQueue(base) { json ->
            val arr = JSONArray(json).put(item)
            // Cap queue to avoid unbounded growth offline
            while (arr.length() > 200) {
                arr.remove(0)
            }
            arr.toString()
        }
    }

    suspend fun flush() {
        val base = prefs.getBaseUrl()
        if (!api.hasSessionCookie(base)) return

        val sent = mutableSetOf<String>()
        val queue = JSONArray(prefs.eventQueueFor(base) ?: return)
        for (i in 0 until queue.length()) {
            val item = queue.getJSONObject(i)
            try {
                api.postEvent(
                    baseUrl = base,
                    prefix = if (item.isNull("prefix")) null else item.optString("prefix"),
                    action = item.getString("action"),
                    occurredAt = if (item.isNull("occurredAt")) null else item.optString("occurredAt"),
                    number = if (item.isNull("number")) null else item.optString("number"),
                )
                sent += item.toString()
            } catch (_: Exception) {
                // Stays queued.
            }
        }
        // Removes what was sent rather than rewriting: a queue cleared meanwhile stays cleared.
        prefs.updateEventQueue(base) { json ->
            val now = JSONArray(json)
            JSONArray((0 until now.length()).map { now.getJSONObject(it) }.filterNot { it.toString() in sent }).toString()
        }
    }
}

/** Normalize for event prefix helper (re-export style). */
fun eventPrefixFromRaw(raw: String?): String? = normalizeNumber(raw)?.take(8)
