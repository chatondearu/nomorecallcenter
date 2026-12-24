package fr.chatondearu.nmcc.sync

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.network.SyncListEntry
import fr.chatondearu.nmcc.prefs.SplitListMigration
import fr.chatondearu.nmcc.prefs.dataStore
import fr.chatondearu.nmcc.store.OfflineBootstrap
import fr.chatondearu.nmcc.ui.screens.listRows
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread

/** The bundled list and the server list each keep their own snapshot and revision (ADR-016). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ListSnapshotsTest {

    private class Entry(val id: String, val pattern: String, val revision: Long, val active: Boolean = true)

    /** Answers `/api/lists/sync` as doc/api.md says: all active at 0, else what changed after. */
    private class FakeInstance(@Volatile var revision: Long, @Volatile var entries: List<Entry>) : AutoCloseable {
        /** Named lists of the answer; null is an older server, which sends no `lists`. */
        @Volatile var lists: List<String>? = null
        val asked = CopyOnWriteArrayList<Long>()
        private val server = ServerSocket(0)
        val url = "http://127.0.0.1:${server.localPort}"

        init {
            thread(isDaemon = true) {
                runCatching {
                    while (true) {
                        server.accept().use { socket ->
                            val input = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                            val request = input.readLine()
                            while (input.readLine().isNotEmpty()) Unit
                            val body = if (request.startsWith("GET /api/lists/sync")) lists(request) else """{"rules":[]}"""
                            socket.getOutputStream().write(
                                (
                                    "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\n" +
                                        "Content-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
                                    ).toByteArray(),
                            )
                        }
                    }
                }
            }
        }

        private fun lists(request: String): String {
            val since = request.substringAfter("since=").substringBefore(' ').toLong()
            asked += since
            val rows = entries
                .filter { if (since == 0L) it.active else it.revision > since }
                .joinToString(",") {
                    """{"id":"${it.id}","pattern":"${it.pattern}","active":${it.active},"revision":${it.revision}}"""
                }
            val named = lists?.let { slugs ->
                slugs.joinToString(",", "\"lists\":[", "],") { """{"slug":"$it","name":"$it","enabled":false}""" }
            }.orEmpty()
            return """{"revision":$revision,$named"entries":[$rows]}"""
        }

        override fun close() = server.close()
    }

    private val app get() = NmccApp.instance

    /** The store outlives a test: each one starts from a freshly installed app. */
    @Before
    fun freshInstall() = runBlocking<Unit> {
        app.dataStore.edit { it.clear() }
        start()
    }

    private suspend fun start() = OfflineBootstrap.ensureBundledList(app, app.prefs)

    private suspend fun join(instance: FakeInstance) {
        app.prefs.setBaseUrl(instance.url)
        app.sync.syncAll().getOrThrow()
    }

    private suspend fun blocked() = app.store.loadListEntries().map { it.pattern }.toSet()

    @Test
    fun serverEntriesBelowTheBundleRevisionSurviveARestart() = runBlocking<Unit> {
        FakeInstance(2, listOf(Entry("a", "33111", 1), Entry("b", "33222", 2))).use { instance ->
            join(instance)
            start()

            assertTrue(blocked().containsAll(listOf("33111", "33222", "0162", "0892")))
            app.sync.syncAll().getOrThrow()
            assertEquals(listOf(0L, 2L), instance.asked)
        }
    }

    @Test
    fun oldEntriesArriveFromAServerAheadOfTheBundle() = runBlocking<Unit> {
        FakeInstance(9, listOf(Entry("a", "33111", 1), Entry("b", "33222", 9))).use { instance ->
            join(instance)

            assertTrue(blocked().containsAll(listOf("33111", "33222", "0162")))
            assertEquals(listOf(0L), instance.asked)
        }
    }

    @Test
    fun anUpgradedPhoneKeepsBlockingAndResyncsInFull() = runBlocking<Unit> {
        FakeInstance(7, listOf(Entry("a", "33111", 1))).use { instance ->
            app.prefs.setBaseUrl(instance.url)
            // What the single snapshot held: a bundled entry switched off, and a server entry.
            val old = app.dataStore.data.first().toMutablePreferences().apply {
                clear()
                this[stringPreferencesKey("base_url")] = instance.url
                this[longPreferencesKey("list_revision")] = 40
                this[stringPreferencesKey("list_entries_json")] =
                    """[{"id":"npv-0162","pattern":"0162","active":false,"revision":3},""" +
                        """{"id":"a","pattern":"33111","active":true,"revision":1}]"""
            }
            assertTrue(SplitListMigration.shouldMigrate(old))
            app.dataStore.updateData { SplitListMigration.migrate(old) }

            assertTrue("33111" in blocked())
            start()
            assertTrue(blocked().containsAll(listOf("33111", "0163")))
            assertTrue("a switch of the member stays", "0162" !in blocked())

            app.sync.syncAll().getOrThrow()
            assertEquals(listOf(0L), instance.asked)
            assertTrue("33111" in blocked())
        }
    }

    @Test
    fun theDeviceSwitchWorksOnBothListsAndOutlivesAFullResync() = runBlocking<Unit> {
        FakeInstance(1, listOf(Entry("a", "0162", 1))).use { instance ->
            join(instance)
            // One row on the rules screen, one entry in each snapshot.
            val row = listRows(app.store.loadAllListEntries()).single { "npv-0162" in it.ids }
            assertEquals(listOf("npv-0162", "a"), row.ids)
            row.ids.forEach { app.store.setListEntryActive(it, false) }
            assertTrue("0162" !in blocked())

            app.store.applyListSync(instance.url, 1, 0, listOf(SyncListEntry("a", "0162", true, 1)))
            assertTrue("0162" !in blocked())
        }
    }

    @Test
    fun aSwitchMadeOnTheBundleHoldsOnceTheServerReplacesIt() = runBlocking<Unit> {
        app.store.setListEntryActive("npv-0162", false)
        FakeInstance(1, listOf(Entry("a", "0162", 1))).use { instance ->
            instance.lists = listOf("fr-npv")
            join(instance)
            assertTrue("0162" !in blocked())

            app.store.setListEntryActive("a", true)
            assertTrue("0162" in blocked())
            app.prefs.setBaseUrl("http://other.invalid")
            assertTrue("switched back on in the bundle too", "0162" in blocked())
        }
    }

    @Test
    fun theDeviceSwitchOutlivesAnIncrementalSync() = runBlocking<Unit> {
        FakeInstance(1, listOf(Entry("a", "33111", 1))).use { instance ->
            join(instance)
            app.store.setListEntryActive("a", false)

            instance.revision = 2
            instance.entries = listOf(Entry("a", "33111", 2))
            app.sync.syncAll().getOrThrow()

            assertEquals(listOf(0L, 1L), instance.asked)
            assertTrue("33111" !in blocked())
        }
    }

    @Test
    fun aListSwitchedOffStopsBlockingBundledTwinIncluded() = runBlocking<Unit> {
        FakeInstance(3, listOf(Entry("a", "0892", 1))).use { instance ->
            instance.lists = listOf("fr-premium-0892")
            join(instance)
            assertEquals("the server's entry only", 1, app.store.loadListEntries().count { it.pattern == "0892" })

            instance.revision = 4
            instance.entries = listOf(Entry("a", "0892", 4, active = false))
            app.sync.syncAll().getOrThrow()
            start()

            assertTrue("0892" !in blocked())
            assertTrue("a list the server does not name stays", "0162" in blocked())

            app.prefs.setBaseUrl("http://other.invalid")
            assertTrue("another instance: the bundle is whole again", "0892" in blocked())
        }
    }

    @Test
    fun anInstanceWithoutNamedListsKeepsTheWholeBundle() = runBlocking<Unit> {
        FakeInstance(1, listOf(Entry("a", "33111", 1))).use { instance ->
            join(instance)

            assertTrue(blocked().containsAll(listOf("33111", "0892", "0162")))
        }
    }

    @Test
    fun aLateAnswerFromTheFormerInstanceIsIgnored() = runBlocking<Unit> {
        app.prefs.setBaseUrl("http://new.invalid")

        app.store.applyListSync("http://old.invalid", 4, 0, listOf(SyncListEntry("a", "33111", true, 4)))

        assertTrue("33111" !in blocked())
        assertEquals(0L, app.prefs.getServerList().revision)
    }

    @Test
    fun aTombstoneRemovesTheServerEntry()= runBlocking<Unit> {
        FakeInstance(1, listOf(Entry("a", "33111", 1))).use { instance ->
            join(instance)
            instance.revision = 2
            instance.entries = listOf(Entry("a", "33111", 2, active = false))
            app.sync.syncAll().getOrThrow()

            assertTrue("33111" !in blocked())
            assertTrue("0162" in blocked())
        }
    }

    @Test
    fun anotherInstanceDropsTheServerEntries() = runBlocking<Unit> {
        FakeInstance(5, listOf(Entry("a", "33111", 5))).use { first ->
            FakeInstance(2, listOf(Entry("b", "33222", 2))).use { second ->
                join(first)
                app.prefs.setBaseUrl("${first.url}/")
                assertTrue("the same address keeps the list", "33111" in blocked())

                app.prefs.setBaseUrl(second.url)
                assertTrue("33111" !in blocked())
                assertTrue("0162" in blocked())

                app.sync.syncAll().getOrThrow()
                assertEquals(listOf(0L), second.asked)
                assertTrue("33222" in blocked())
            }
        }
    }
}
