package fr.chatondearu.nmcc.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.store.HIDDEN_NUMBER
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.OfflineBootstrap
import fr.chatondearu.nmcc.store.matchSource
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.time.Instant

/**
 * Native CallScreeningService (ADR-003). Silent reject on match (ADR-001).
 * Loads cached list + personal rules; responds quickly within the platform budget.
 */
class NmccCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        // Android also sends outgoing calls here. They are not screened calls: nothing is
        // matched, stored or reported for a dialled number.
        if (callDetails.callDirection == Call.Details.DIRECTION_OUTGOING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }
        val app = NmccApp.instance
        val raw = callDetails.handle?.schemeSpecificPart
        val decision = runBlocking {
            OfflineBootstrap.ensureBundledList(app, app.prefs)
            decideIncoming(this@NmccCallScreeningService, app.prefs, app.store, raw)
        }
        val block = decision.action == ScreenAction.BLOCK
        val response = CallResponse.Builder()
            .setDisallowCall(block)
            .setRejectCall(block)
            .setSkipCallLog(block)
            .setSkipNotification(block)
            .build()
        respondToCall(callDetails, response)

        val at = Instant.now().toString()
        runBlocking {
            app.prefs.setLastScreenJson(
                JSONObject()
                    .put("action", if (block) "blocked" else "allowed")
                    .put("raw", raw ?: "")
                    .put("normalized", decision.normalizedNumber ?: "")
                    .put("matched", decision.matchedPattern ?: "")
                    .put("at", at)
                    .toString(),
            )
            val contactsOnly =
                app.prefs.getContactsOnly() && hasContactsPermission(this@NmccCallScreeningService)
            val entry = JournalEntry(
                number = decision.normalizedNumber ?: HIDDEN_NUMBER,
                pattern = decision.matchedPattern.orEmpty(),
                at = at,
                blocked = block,
                source = matchSource(decision, app.store.loadAllListEntries(), contactsOnly),
            )
            app.prefs.appendJournal(entry)
            if (block && app.prefs.getNotifyBlocked()) {
                postBlockedCallNotification(
                    this@NmccCallScreeningService,
                    entry.number,
                    decision.matchedPattern,
                    entry.key,
                )
            }
        }
        app.events.enqueueAfterScreen(decision)
    }
}
