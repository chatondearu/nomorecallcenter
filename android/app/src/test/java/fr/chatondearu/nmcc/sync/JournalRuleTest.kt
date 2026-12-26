package fr.chatondearu.nmcc.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.MatchType
import fr.chatondearu.nmcc.network.SyncRule
import fr.chatondearu.nmcc.prefs.DropKeyMigration
import fr.chatondearu.nmcc.prefs.JournalMigration
import fr.chatondearu.nmcc.prefs.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.ServerSocket
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class JournalRuleTest {

    private fun rule(id: String, pattern: String) =
        """{"id":"$id","pattern":"$pattern","matchType":"exact","ttlPreset":"permanent","expiresAt":null}"""

    /** Request line and body of each call to the fake instance. */
    private val received = java.util.concurrent.CopyOnWriteArrayList<Pair<String, String>>()

    /** An instance that already holds a rule added on another device, or only [synced]. */
    private fun fakeInstance(synced: String? = null): ServerSocket {
        var created = 0
        val server = ServerSocket(0)
        thread(isDaemon = true) {
            runCatching {
                while (true) {
                    server.accept().use { socket ->
                        val input = socket.getInputStream().bufferedReader(Charsets.ISO_8859_1)
                        val request = input.readLine()
                        var length = 0
                        while (true) {
                            val line = input.readLine()
                            if (line.isEmpty()) break
                            if (line.startsWith("Content-Length:", true)) length = line.substringAfter(':').trim().toInt()
                        }
                        received += request to String(CharArray(length) { input.read().toChar() })
                        val body = when {
                            request.startsWith("GET /api/health ") -> """{"ok":true,"service":"nmcc-api"}"""
                            request.startsWith("POST /api/rules ") -> {
                                // The first creation is "new", a second one "new2".
                                created++
                                val id = if (created == 1) "new" else "new$created"
                                """{"rule":${rule(id, "905321234567")}}"""
                            }
                            // Every rule comes back without "active": the server says on.
                            request.startsWith("GET /api/rules/sync") ->
                                """{"rules":[${synced ?: "${rule("elsewhere", "33612000000")},${rule("new", "905321234567")},${rule("new2", "905321234568")}"}]}"""
                            else -> "{}"
                        }
                        socket.getOutputStream().write(
                            (
                                "HTTP/1.1 200 OK\r\nSet-Cookie: session=1; Path=/\r\n" +
                                    "Content-Type: application/json\r\nContent-Length: ${body.length}\r\n" +
                                    "Connection: close\r\n\r\n$body"
                                ).toByteArray(),
                        )
                    }
                }
            }
        }
        return server
    }

    @Test
    fun undoOnlyGetsTheRuleThisCallCreated() = runBlocking {
        val app = NmccApp.instance
        fakeInstance().use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")

            val created = app.sync.createPersonalRule("905321234567", "exact", "permanent", null).getOrThrow()

            assertEquals(listOf("new"), created)
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun renewSendsAJsonObjectAndAnUndoKeepsBothCopiesOff() = runBlocking {
        val app = NmccApp.instance
        fakeInstance().use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")

            app.sync.renewRule("new").getOrThrow()
            assertEquals("{}", received.single { it.first.startsWith("POST /api/rules/new/renew") }.second)

            val off = listOf("905321234567", "905321234568").map {
                SyncRule("old-$it", it, MatchType.EXACT, "permanent", null, active = false)
            }
            app.sync.restorePersonalRules(off, off).getOrThrow()

            val restored = app.store.loadSyncRules().filter { it.id == "new" || it.id == "new2" }
            assertEquals(listOf(false, false), restored.map { it.active })
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun aProposalSendsAnOfflineRuleByPatternAndAServerRuleById() = runBlocking {
        val app = NmccApp.instance
        fakeInstance().use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")

            listOf("local-1", "server-1").forEach {
                val rule = SyncRule(it, "33783", MatchType.PREFIX, "permanent", null, active = true)
                app.sync.proposeToGlobal(rule).getOrThrow()
            }

            val (offline, known) = received
                .filter { it.first.startsWith("POST /api/proposals ") }
                .map { JSONObject(it.second) }
            assertEquals(setOf("pattern", "matchType"), offline.keys().asSequence().toSet())
            assertEquals("33783" to "prefix", offline.getString("pattern") to offline.getString("matchType"))
            assertEquals(setOf("personalRuleId"), known.keys().asSequence().toSet())
            assertEquals("server-1", known.getString("personalRuleId"))
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun anInternationalNumberIsBlockedAsIs() = runBlocking {
        val app = NmccApp.instance
        app.prefs.setBaseUrl("")

        // Its own number: the store is shared with the other tests.
        val created = app.sync.createPersonalRule("905559876543", "exact", "permanent", null).getOrThrow()

        val rule = app.store.loadSyncRules().single { it.id in created }
        assertEquals("905559876543", rule.pattern)
    }

    @Test
    fun anOfflineRuleIsMadePermanentOnThePhone() = runBlocking {
        val app = NmccApp.instance
        app.prefs.setBaseUrl("")
        val id = app.sync.createPersonalRule("905551112233", "exact", "1h", null).getOrThrow().single()

        app.sync.makeRulePermanent(id).getOrThrow()

        val rule = app.store.loadSyncRules().single { it.id == id }
        assertEquals("permanent" to null, rule.ttlPreset to rule.expiresAt)
    }

    @Test
    fun oneTapAllowsForGoodAndItsUndoRemovesTheRule() = runBlocking {
        val app = NmccApp.instance
        app.prefs.setBaseUrl("")
        val number = "33465000001"

        val undo = app.sync.allowNumber(number).getOrThrow()
        assertEquals(AllowState(exact = true, prefix = null, permanent = true), stateOf(number))

        undo().getOrThrow()
        assertEquals(AllowState(exact = false, prefix = null, permanent = false), stateOf(number))
    }

    @Test
    fun aTemporaryAllowBecomesPermanentWithoutATwin() = runBlocking {
        val app = NmccApp.instance
        app.prefs.setBaseUrl("")
        val number = "33465000002"
        app.sync.createPersonalRule(number, "exact", "1h", null, "allow").getOrThrow()
        val before = rulesOf(number)
        assertEquals(true, stateOf(number).offersAllow(blockedCall = false))

        val undo = app.sync.allowNumber(number).getOrThrow()
        assertEquals(before.map { it.id to null }, rulesOf(number).map { it.id to it.expiresAt })
        assertEquals(false, stateOf(number).offersAllow(blockedCall = true))

        undo().getOrThrow()
        assertEquals(before, rulesOf(number))
    }

    @Test
    fun undoingOnATemporaryServerAllowCreatesItAgain() = runBlocking {
        val app = NmccApp.instance
        val number = "33465000004"
        val expiresAt = java.time.Instant.now().plusSeconds(3600).toString()
        val allow = """{"id":"tmp","pattern":"$number","matchType":"exact","ttlPreset":"1h",""" +
            """"expiresAt":"$expiresAt","effect":"allow"}"""
        fakeInstance(allow).use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")
            app.store.saveRules(app.api.syncRules(base))
            received.clear()

            app.sync.allowNumber(number).getOrThrow().invoke().getOrThrow()

            val changes = received.filterNot { it.first.startsWith("GET ") }
            assertEquals(
                listOf("POST /api/rules/tmp/make-permanent", "DELETE /api/rules/tmp", "POST /api/rules"),
                changes.map { it.first.substringBefore(" HTTP") },
            )
            val created = JSONObject(changes.last().second)
            assertEquals("1h" to "allow", created.getString("ttlPreset") to created.getString("effect"))
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun removingAnAllowKeepsThePrefixThatAlsoCoversTheNumber() = runBlocking {
        val app = NmccApp.instance
        app.prefs.setBaseUrl("")
        val number = "33465000003"
        app.sync.createPersonalRule(number, "exact", "permanent", null, "allow").getOrThrow()
        app.sync.createPersonalRule("3346500000", "prefix", "permanent", null, "allow").getOrThrow()
        val before = rulesOf(number)

        val undo = app.sync.removeAllow(number).getOrThrow()
        assertEquals(emptyList<SyncRule>(), rulesOf(number))
        assertEquals(AllowState(exact = false, prefix = "3346500000", permanent = true), stateOf(number))

        undo().getOrThrow()
        assertEquals(before, rulesOf(number))
        // The prefix would cover the other tests' numbers: the store is shared.
        app.store.saveRules(app.store.loadSyncRules().filterNot { it.pattern == "3346500000" })
    }

    private suspend fun rulesOf(number: String) = NmccApp.instance.store.loadSyncRules().filter { it.pattern == number }

    private suspend fun stateOf(number: String) = allowStateOf(NmccApp.instance.store.loadSyncRules(), number)

    @Test
    fun callerNumbersAreNotWrittenToTheBackedUpPreferences() = runBlocking {
        val app = NmccApp.instance
        // Opens the private store first: its migration must not be what moves the values below.
        app.prefs.getBlockedJournalJson()

        app.prefs.setEventQueueJson("""[{"number":"33600000042"}]""")
        app.prefs.setLastScreenJson("""{"raw":"33600000042"}""")

        val backedUp = app.dataStore.data.first().asMap().keys.map { it.name }
        assertEquals(emptyList<String>(), backedUp.filter { "event_queue_json" in it || it == "last_screen_json" })
        app.prefs.setEventQueueJson("[]")
        app.prefs.setLastScreenJson("")
    }

    @Test
    fun aQueueWithNoCallDirectionIsDropped() = runBlocking {
        val dir = File(NmccApp.instance.cacheDir, "drop").apply { deleteRecursively() }
        val queue = stringPreferencesKey("queue")
        val journal = stringPreferencesKey("journal")
        val old = PreferenceDataStoreFactory.create { File(dir, "old.preferences_pb") }
        old.edit {
            it[queue] = "[1]"
            it[journal] = "[2]"
        }

        val new = PreferenceDataStoreFactory.create(
            migrations = listOf(JournalMigration(old, queue, journal), DropKeyMigration(queue)),
        ) { File(dir, "new.preferences_pb") }

        assertEquals(listOf(null, "[2]"), listOf(queue, journal).map { new.data.first()[it] })
        assertEquals(emptyMap<Any, Any>(), old.data.first().asMap())
    }

    @Test
    fun callerNumbersLeaveTheBackedUpPreferences() = runBlocking {
        val dir = File(NmccApp.instance.cacheDir, "migration").apply { deleteRecursively() }
        val journal = stringPreferencesKey("journal")
        val queue = stringPreferencesKey("queue")
        val absent = stringPreferencesKey("absent")
        val old = PreferenceDataStoreFactory.create { File(dir, "old.preferences_pb") }
        old.edit {
            it[journal] = "[1]"
            it[queue] = "[2]"
        }

        val new = PreferenceDataStoreFactory.create(
            migrations = listOf(JournalMigration(old, journal, queue, absent)),
        ) { File(dir, "new.preferences_pb") }

        assertEquals(listOf("[1]", "[2]", null), listOf(journal, queue, absent).map { new.data.first()[it] })
        assertEquals(emptyMap<Any, Any>(), old.data.first().asMap())
    }
}
