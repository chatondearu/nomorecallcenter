package fr.chatondearu.nmcc.sync

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.matcher.decideScreen
import fr.chatondearu.nmcc.prefs.journalMigrations
import fr.chatondearu.nmcc.ui.screens.consentToAsk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.ServerSocket
import kotlin.concurrent.thread

/** Answers any request with [status] and a session cookie; [received] collects the request lines. */
internal fun fakeInstance(
    received: MutableList<String> = mutableListOf(),
    status: () -> String = { "200 OK" },
): ServerSocket {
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
                    received += request
                    val body = if (request.startsWith("GET /api/health ")) """{"service":"nmcc-api"}""" else "{}"
                    socket.getOutputStream().write(
                        (
                            "HTTP/1.1 ${status()}\r\nSet-Cookie: session=1; Path=/\r\n" +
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ConsentTest {

    /** Request lines received by the fake instance. */
    private val received = java.util.concurrent.CopyOnWriteArrayList<String>()

    private val call = decideScreen("33600000001", emptyList(), emptyList())

    private fun events() = received.count { it.startsWith("POST /api/events ") }

    private suspend fun queued() = JSONArray(NmccApp.instance.prefs.getEventQueueJson()).length()

    @Test
    fun nothingIsQueuedOrSentWithoutConsentForTheConnectedServer() = runBlocking {
        val app = NmccApp.instance
        app.api.clearCookies()
        app.prefs.clearSessionLocal()
        fakeInstance(received).use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)

            // Signed out, even with consent: the call is not kept for later.
            app.prefs.giveConsent(base)
            app.events.record(call)
            assertEquals(0, queued())

            // A session from 0.4.0: signed in, never asked.
            app.prefs.clearSessionLocal()
            app.api.signIn(base, "a@example.com", "password")
            assertEquals(base, consentToAsk(app.api, app.prefs))
            app.events.record(call)
            app.events.flush()
            assertEquals(0 to 0, queued() to events())

            // Consent for another server does not count.
            app.prefs.giveConsent("https://other.example.org")
            app.events.record(call)
            app.events.flush()
            assertEquals(0 to 0, queued() to events())

            app.prefs.giveConsent(base)
            assertNull(consentToAsk(app.api, app.prefs))
            app.events.record(call)
            app.events.flush()
            assertEquals(0 to 1, queued() to events())

            // What waits for this server is never sent to the next one.
            app.events.record(call)
            app.prefs.giveConsent("https://other.example.org")
            assertEquals(0, queued())

            app.prefs.clearSessionLocal()
            app.api.clearCookies()
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun aRefusedSessionSignsTheAppOut() = runBlocking {
        val app = NmccApp.instance
        app.api.clearCookies()
        app.prefs.clearSessionLocal()
        var deleted = false
        fakeInstance(received) { if (deleted) "401 Unauthorized" else "200 OK" }.use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")
            app.prefs.setEmail("a@example.com")
            app.prefs.giveConsent(base)
            app.events.record(call)

            // The account was deleted: the queued event is refused.
            deleted = true
            app.events.flush()

            assertFalse(app.api.hasSessionCookie(base))
            assertEquals("", app.prefs.getEmail())
            assertEquals("", app.prefs.getConsentUrl())
            assertEquals(0, queued())
            app.prefs.setBaseUrl("")
        }
    }

    @Test
    fun theQueueOf040IsDeletedOnUpgrade() = runBlocking {
        val dir = File(NmccApp.instance.cacheDir, "upgrade").apply { deleteRecursively() }
        val legacy = stringPreferencesKey("incoming_event_queue_json")
        val file = File(dir, "journal.preferences_pb")

        // Written as 0.4.0 did, then closed so the same file can be opened again.
        val scope = CoroutineScope(Job())
        PreferenceDataStoreFactory.create(scope = scope) { file }.edit { it[legacy] = """[{"number":"33600000002"}]""" }
        scope.coroutineContext.job.cancelAndJoin()

        val backedUp = PreferenceDataStoreFactory.create { File(dir, "backed-up.preferences_pb") }
        val upgraded = PreferenceDataStoreFactory.create(migrations = journalMigrations(backedUp)) { file }

        assertNull(upgraded.data.first()[legacy])
    }
}
