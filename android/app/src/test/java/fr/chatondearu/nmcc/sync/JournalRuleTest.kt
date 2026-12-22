package fr.chatondearu.nmcc.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.prefs.JournalMigration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

    /** An instance that already holds a rule added on another device. */
    private fun fakeInstance(): ServerSocket {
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
                        repeat(length) { input.read() }
                        val body = when {
                            request.startsWith("POST /api/rules") -> """{"rule":${rule("new", "905321234567")}}"""
                            request.startsWith("GET /api/rules/sync") ->
                                """{"rules":[${rule("elsewhere", "33612000000")},${rule("new", "905321234567")}]}"""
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
    fun theJournalLeavesTheBackedUpPreferences() = runBlocking {
        val dir = File(NmccApp.instance.cacheDir, "migration").apply { deleteRecursively() }
        val key = stringPreferencesKey("journal")
        val old = PreferenceDataStoreFactory.create { File(dir, "old.preferences_pb") }
        old.edit { it[key] = "[1]" }

        val new = PreferenceDataStoreFactory.create(migrations = listOf(JournalMigration(old, key))) {
            File(dir, "new.preferences_pb")
        }

        assertEquals("[1]", new.data.first()[key])
        assertEquals(null, old.data.first()[key])
    }
}
