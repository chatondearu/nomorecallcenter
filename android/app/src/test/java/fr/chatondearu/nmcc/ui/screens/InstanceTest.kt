package fr.chatondearu.nmcc.ui.screens

import fr.chatondearu.nmcc.network.ApiClient
import fr.chatondearu.nmcc.network.PrefixCount
import fr.chatondearu.nmcc.network.SignInFailure
import fr.chatondearu.nmcc.network.StatsBundle
import fr.chatondearu.nmcc.store.JournalEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.ServerSocket
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstanceTest {

    /** Answers the health probe with [health] and the sign-in with [signIn]; every answer sets a cookie. */
    private fun server(health: String, signIn: String = "200 OK"): ServerSocket {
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
                        val probe = request.startsWith("GET /api/health ")
                        val status = when {
                            probe -> "200 OK"
                            request.startsWith("GET /api/me ") -> "401 Unauthorized"
                            else -> signIn
                        }
                        val body = if (probe) health else "{}"
                        socket.getOutputStream().write(
                            (
                                "HTTP/1.1 $status\r\nSet-Cookie: session=1; Path=/\r\n" +
                                    "Content-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"
                                ).toByteArray(),
                        )
                    }
                }
            }
        }
        return server
    }

    private val healthy = """{"ok":true,"service":"nmcc-api"}"""

    private fun ServerSocket.url() = "http://127.0.0.1:$localPort"

    private fun field(base: String): LoginField? = try {
        ApiClient().signIn(base, "a@example.com", "password")
        throw AssertionError("signed in")
    } catch (e: SignInFailure) {
        signInMessage(e).first
    }

    private fun failure(base: String) = try {
        ApiClient().signIn(base, "a@example.com", "password")
        null
    } catch (e: SignInFailure) {
        e.javaClass
    }

    @Test
    fun eachFailureHasItsType() {
        val closed = ServerSocket(0).let { socket -> socket.url().also { socket.close() } }
        assertEquals(SignInFailure.Unreachable::class.java, failure(closed))
        assertEquals(SignInFailure.Unreachable::class.java, failure("not an address"))
        server("<html></html>").use { assertEquals(SignInFailure.NotAnInstance::class.java, failure(it.url())) }
        server(healthy, "401 Unauthorized").use {
            assertEquals(SignInFailure.BadCredentials::class.java, failure(it.url()))
            assertEquals(LoginField.PASSWORD, field(it.url()))
        }
        server(healthy, "400 Bad Request").use {
            assertEquals(SignInFailure.BadCredentials::class.java, failure(it.url()))
        }
        server(healthy, "429 Too Many Requests").use {
            assertEquals(SignInFailure.Other::class.java, failure(it.url()))
        }
        assertEquals(LoginField.ADDRESS, field(closed))
    }

    @Test
    fun aRefusedSessionDropsItsCookie() {
        server(healthy).use {
            val api = ApiClient()
            api.signIn(it.url(), "a@example.com", "password")
            assertTrue(api.hasSessionCookie(it.url()))
            runCatching { api.me(it.url()) }
            assertFalse(api.hasSessionCookie(it.url()))
        }
    }

    @Test
    fun theSessionSurvivesARestartUntilSignOut() {
        server(healthy).use {
            val file = File.createTempFile("cookies", ".json").apply { delete() }
            val api = ApiClient(file)
            api.signIn(it.url(), "a@example.com", "password")

            // A new client is what a new process gets.
            assertTrue(ApiClient(file).hasSessionCookie(it.url()))
            api.clearCookies()
            assertFalse(ApiClient(file).hasSessionCookie(it.url()))
        }
    }

    @Test
    fun onlyAnInvitationLinkIsAccepted() {
        assertEquals(
            "https://appels.example.org",
            invitationOrigin(" https://appels.example.org/rejoindre?invitation=abc "),
        )
        assertEquals("http://192.168.1.10:3000", invitationOrigin("http://192.168.1.10:3000/rejoindre"))
        assertEquals(null, invitationOrigin("https://appels.example.org/autre"))
        assertEquals(null, invitationOrigin("intent://rejoindre"))
    }

    @Test
    fun theDeviceFiguresKeepTheirWindows() {
        // A Wednesday.
        val now = Instant.parse("2026-12-23T12:00:00Z")
        fun call(daysAgo: Long, blocked: Boolean, pattern: String = "33162") = JournalEntry(
            number = "33162000000",
            pattern = pattern,
            at = now.minus(daysAgo, ChronoUnit.DAYS).toString(),
            blocked = blocked,
            source = null,
        )
        val figures = deviceFigures(
            listOf(call(0, true), call(1, false, "33948"), call(10, true), call(40, true)),
            now,
            ZoneOffset.UTC,
        )

        assertEquals(1, figures.blocked7)
        assertEquals(2, figures.blocked30)
        assertEquals(2, figures.analysed7)
        assertEquals(1, figures.allowed7)
        assertEquals(listOf(PrefixCount("33162", 2)), figures.prefixes)
        assertEquals(
            listOf("jeu." to 0, "ven." to 0, "sam." to 0, "dim." to 0, "lun." to 0, "mar." to 0, "auj." to 1),
            figures.days,
        )
    }

    @Test
    fun aRemoteScopeNeverShowsTheDeviceNumbers() {
        val device = StatsFigures(12, 41, 20, 8, emptyList())
        val none = StatsBundle("personal", 0, 0, 0, 0, 0, 0, recent = emptyList())
        val some = none.copy(blocked7d = 2, allowed7d = 3, blocked30d = 5)
        fun state(signedIn: Boolean, remote: Result<StatsBundle>?) =
            statsState(StatsScope.ACCOUNT, signedIn, device, remote)

        assertEquals(StatsState.Disabled, state(false, Result.success(some)))
        assertEquals(StatsState.Loading, state(true, null))
        assertEquals(StatsState.Empty, state(true, Result.success(none)))
        assertEquals(StatsState.Error, state(true, Result.failure(Exception())))
        val data = state(true, Result.success(some)) as StatsState.Data
        assertEquals(StatsFigures(2, 5, 5, 3, emptyList()), data.figures)
        assertEquals(StatsState.Data(device), statsState(StatsScope.DEVICE, false, device, null))
    }
}
