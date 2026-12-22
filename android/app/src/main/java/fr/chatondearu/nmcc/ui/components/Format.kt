package fr.chatondearu.nmcc.ui.components

import fr.chatondearu.nmcc.matcher.normalizeNumber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Tabular figures, so grouped numbers line up in a list. */
const val TABULAR_FIGURES = "tnum"

/**
 * "+33 7 83 12 34 56". Takes E.164 digits without "+" (what the journal holds); a national
 * "0…" rule pattern is grouped in pairs. Anything that is not a number is returned as is.
 */
fun formatPhone(raw: String): String {
    if (raw.isEmpty() || !raw.all { it.isDigit() || it == '+' || it == ' ' }) return raw
    val digits = raw.filter { it.isDigit() }
    if (digits.startsWith("0")) return digits.chunked(2).joinToString(" ")
    val cc = when {
        digits.startsWith("33") || digits.startsWith("32") || digits.startsWith("41") -> digits.take(2)
        digits.startsWith("352") -> "352"
        else -> return "+$digits"
    }
    val rest = digits.drop(cc.length)
    if (rest.isEmpty()) return "+$cc"
    // France writes the first digit alone: +33 7 83 12 34 56.
    val groups = if (cc == "33") listOf(rest.take(1)) + rest.drop(1).chunked(2) else rest.chunked(2)
    return "+$cc " + groups.joinToString(" ")
}

/** Formats what the user typed, national or international. */
fun formatTypedNumber(raw: String): String = normalizeNumber(raw)?.let(::formatPhone) ?: raw

private fun parse(iso: String): Instant? = runCatching { Instant.parse(iso) }.getOrNull()

private fun daysAgo(at: Instant, now: Instant, zone: ZoneId): Long =
    ChronoUnit.DAYS.between(at.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate())

private fun shortDate(at: Instant, zone: ZoneId): String =
    DateTimeFormatter.ofPattern("EEE d MMM", Locale.FRENCH).withZone(zone).format(at)

fun formatTime(iso: String, zone: ZoneId = ZoneId.systemDefault()): String =
    parse(iso)?.let { DateTimeFormatter.ofPattern("HH:mm").withZone(zone).format(it) } ?: iso.take(16)

/** Day header: "Aujourd'hui", "Hier", "lun. 14 déc.". */
fun formatDay(iso: String, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val at = parse(iso) ?: return iso.take(10)
    return when (daysAgo(at, now, zone)) {
        0L -> "Aujourd’hui"
        1L -> "Hier"
        else -> shortDate(at, zone)
    }
}

/** Trailing text of a row outside a day group: the time today, else the day. */
fun formatRelative(iso: String, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val at = parse(iso) ?: return iso.take(10)
    return when (daysAgo(at, now, zone)) {
        0L -> formatTime(iso, zone)
        1L -> "hier"
        else -> shortDate(at, zone)
    }
}

/** "expire dans 5 heures", "expire demain", "permanente". Days are rounded up: a new 7 day rule says 7. */
fun formatExpiry(expiresAt: String?, now: Instant = Instant.now()): String {
    val until = expiresAt?.let(::parse) ?: return "permanente"
    val minutes = ChronoUnit.MINUTES.between(now, until)
    fun plural(n: Long, unit: String) = "expire dans $n $unit${if (n > 1) "s" else ""}"
    return when {
        minutes <= 0 -> "expirée"
        minutes < 60 -> plural(minutes, "minute")
        minutes < 24 * 60 -> plural(minutes / 60, "heure")
        minutes < 48 * 60 -> "expire demain"
        else -> plural((minutes + 24 * 60 - 1) / (24 * 60), "jour")
    }
}
