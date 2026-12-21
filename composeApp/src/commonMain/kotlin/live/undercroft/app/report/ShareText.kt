package live.undercroft.app.report

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import live.undercroft.app.resources.Res
import live.undercroft.app.resources.share_text_building
import live.undercroft.app.resources.share_text_postcode
import live.undercroft.core.saved.SavedReportRef
import org.jetbrains.compose.resources.getString
import kotlin.time.Instant

/**
 * The text that is shared for a saved report: the `rpt_` id, the postcode, the UPRN (if any)
 * and when it expires. It holds no report data and no address text, so whoever gets it still
 * needs an API key and the app to see anything.
 */
internal suspend fun shareText(
    report: SavedReportRef,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): String {
    val expires = formatDate(report.expiresAt, zone)
    return if (report.uprn == null) {
        getString(Res.string.share_text_postcode, report.id, report.postcode, expires)
    } else {
        getString(Res.string.share_text_building, report.id, report.postcode, report.uprn!!, expires)
    }
}

/** [instant] as a date in [zone], like "25 December 2026". */
internal fun formatDate(
    instant: Instant,
    zone: TimeZone,
): String {
    val date = instant.toLocalDateTime(zone).date
    return "${date.day} ${MONTHS[date.month.ordinal]} ${date.year}"
}

private val MONTHS =
    listOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December",
    )
