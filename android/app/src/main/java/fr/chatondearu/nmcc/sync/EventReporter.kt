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
            val action = when (decision.action) {
                ScreenAction.BLOCK -> "blocked"
                ScreenAction.ALLOW -> "allowed"
            }
            val number = decision.normalizedNumber
            val prefix = number?.take(8)?.takeIf { it.length >= 2 }
            appendQueue(prefix, action, Instant.now().toString(), number)
            flush()
        }
    }

    suspend fun flush() {
        val base = prefs.getBaseUrl()
        if (base.isBlank() || !api.hasSessionCookie(base)) return

        val remaining = JSONArray()
        val queue = JSONArray(prefs.getEventQueueJson())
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
            } catch (_: Exception) {
                remaining.put(item)
            }
        }
        prefs.setEventQueueJson(remaining.toString())
    }

    private suspend fun appendQueue(
        prefix: String?,
        action: String,
        occurredAt: String,
        number: String?,
    ) {
        val arr = JSONArray(prefs.getEventQueueJson())
        arr.put(
            JSONObject()
                .put("prefix", prefix)
                .put("action", action)
                .put("occurredAt", occurredAt)
                .put("number", number),
        )
        // Cap queue to avoid unbounded growth offline
        while (arr.length() > 200) {
            arr.remove(0)
        }
        prefs.setEventQueueJson(arr.toString())
    }
}

/** Normalize for event prefix helper (re-export style). */
fun eventPrefixFromRaw(raw: String?): String? = normalizeNumber(raw)?.take(8)
