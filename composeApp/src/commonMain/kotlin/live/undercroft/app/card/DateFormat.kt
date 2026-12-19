package live.undercroft.app.card

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** "1 Sep 2026". [months] is the twelve short month names, January first. */
internal fun formatDate(
    date: LocalDate,
    months: List<String>,
): String = "${date.day} ${months[date.month.ordinal]} ${date.year}"

/** "18 Dec 2026, 09:05", in UTC (the caller adds the zone's name). */
internal fun formatInstantUtc(
    instant: Instant,
    months: List<String>,
): String {
    val at = instant.toLocalDateTime(TimeZone.UTC)
    val time = "${at.hour.toString().padStart(2, '0')}:${at.minute.toString().padStart(2, '0')}"
    return "${formatDate(at.date, months)}, $time"
}

/** The short licence name the API uses for the Open Government Licence v3.0. */
internal const val OGL_UK_3 = "OGL-UK-3.0"
