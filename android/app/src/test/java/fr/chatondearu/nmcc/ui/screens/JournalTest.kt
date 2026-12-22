package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.ScreenAction
import fr.chatondearu.nmcc.store.JournalEntry
import fr.chatondearu.nmcc.store.MatchSource
import fr.chatondearu.nmcc.store.parseJournal
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JournalTest {

    @Test
    fun aNumberTestWritesNothing() = runBlocking {
        val app = NmccApp.instance
        val journal = app.prefs.getBlockedJournalJson()
        val lastScreen = app.prefs.getLastScreenJson()

        val test = testNumber(app, app.prefs, app.store, "01 62 00 00 00")

        assertEquals(ScreenAction.BLOCK, test.decision.action)
        assertEquals(MatchSource.LIST_ARCEP, test.source)
        assertEquals(journal, app.prefs.getBlockedJournalJson())
        assertEquals(lastScreen, app.prefs.getLastScreenJson())
    }

    @Test
    fun aPermanentBlockIsAddedNextToATemporaryOne() = runBlocking {
        val store = NmccApp.instance.store
        store.addLocalRule("33465710023", "exact", "24h")
        store.addLocalRule("33465710023", "exact", "permanent")
        store.addLocalRule("33465710023", "exact", "permanent")

        val rules = store.loadSyncRules().filter { it.pattern == "33465710023" }
        assertEquals(listOf("24h", "permanent"), rules.map { it.ttlPreset })
    }

    @Test
    fun entriesAreReadNewestFirstAndOldOnesAreBlocked() = runBlocking {
        val app = NmccApp.instance
        app.prefs.appendJournal(JournalEntry("33612000001", "", "2026-12-22T09:00:00Z", blocked = false))
        val old = """[{"number":"33162000000","pattern":"33162","at":"2026-12-01T09:00:00Z"}]"""

        assertEquals(true, parseJournal(old).single().blocked)
        assertEquals(false, parseJournal(app.prefs.getBlockedJournalJson()).first().blocked)
    }
}
