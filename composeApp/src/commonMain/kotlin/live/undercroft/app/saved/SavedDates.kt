package live.undercroft.app.saved

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/**
 * [instant] as "25 Dec 2026, 09:30" in [zone]: the time too, because a saved report can expire
 * within hours of being saved, when a source's terms cut it short.
 */
internal fun formatSavedDate(
    instant: Instant,
    zone: TimeZone,
): String {
    val local: LocalDateTime = instant.toLocalDateTime(zone)
    val time = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    return "${local.day} ${months[local.month.ordinal]} ${local.year}, $time"
}
