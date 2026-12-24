package fr.chatondearu.nmcc.screening

import android.net.Uri
import android.telecom.Call
import fr.chatondearu.nmcc.NmccApp
import fr.chatondearu.nmcc.sync.fakeInstance
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class OutgoingCallTest {

    /** `Call.Details` has no public constructor: allocate one and set what the service reads. */
    private fun call(number: String, direction: Int): Call.Details {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val details = unsafeClass.getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, Call.Details::class.java) as Call.Details
        ReflectionHelpers.setField(details, "mHandle", Uri.fromParts("tel", number, null))
        ReflectionHelpers.setField(details, "mCallDirection", direction)
        return details
    }

    @Test
    fun onlyIncomingCallsAreQueuedForTheInstance() = runBlocking {
        val app = NmccApp.instance
        // Signed in and consented, then offline: what gets queued stays in the queue.
        fakeInstance().use { server ->
            val base = "http://127.0.0.1:${server.localPort}"
            app.prefs.setBaseUrl(base)
            app.api.signIn(base, "a@example.com", "password")
            app.prefs.giveConsent(base)
        }
        val service = Robolectric.buildService(NmccCallScreeningService::class.java).create().get()

        service.onScreenCall(call("+33612000107", Call.Details.DIRECTION_OUTGOING))
        service.onScreenCall(call("+33612000108", Call.Details.DIRECTION_INCOMING))

        // The queue is written in the background.
        withTimeout(5_000) {
            while ("33612000108" !in app.prefs.getEventQueueJson()) delay(20)
        }
        delay(200)
        assertFalse("33612000107" in app.prefs.getEventQueueJson())
        assertFalse("33612000107" in app.prefs.getLastScreenJson())

        app.prefs.clearSessionLocal()
        app.api.clearCookies()
        app.prefs.setBaseUrl("")
    }
}
