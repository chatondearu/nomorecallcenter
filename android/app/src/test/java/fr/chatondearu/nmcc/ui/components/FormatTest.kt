package fr.chatondearu.nmcc.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FormatTest {
    private val paris = ZoneId.of("Europe/Paris")

    // 2026-12-22 10:00 in Paris.
    private val now = Instant.parse("2026-12-22T09:00:00Z")

    @Test
    fun phoneNumbersAreGrouped() {
        assertEquals("+33 7 83 12 34 56", formatPhone("33783123456"))
        assertEquals("+32 47 51 23 45", formatPhone("3247512345"))
        assertEquals("01 62", formatPhone("0162"))
        assertEquals("Numéro masqué", formatPhone("Numéro masqué"))
    }

    @Test
    fun daysAreLocalAndFrench() {
        // 23:30 UTC on the 21st is already the 22nd in Paris.
        assertEquals("Aujourd’hui", formatDay("2026-12-21T23:30:00Z", now, paris))
        assertEquals("Hier", formatDay("2026-12-21T22:30:00Z", now, paris))
        assertEquals("lun. 14 déc.", formatDay("2026-12-14T12:00:00Z", now, paris))
    }

    @Test
    fun relativeTextIsTheTimeTodayThenTheDay() {
        assertEquals("08:15", formatRelative("2026-12-22T07:15:00Z", now, paris))
        assertEquals("hier", formatRelative("2026-12-21T07:15:00Z", now, paris))
        assertEquals("lun. 14 déc.", formatRelative("2026-12-14T07:15:00Z", now, paris))
    }

    @Test
    fun expiryIsSaidInWords() {
        assertEquals("permanente", formatExpiry(null, now))
        assertEquals("expire dans 5 heures", formatExpiry("2026-12-22T14:10:00Z", now))
        assertEquals("expire dans 1 minute", formatExpiry("2026-12-22T09:01:00Z", now))
    }
}
