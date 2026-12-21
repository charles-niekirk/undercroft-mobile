package live.undercroft.app.screenshots

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import live.undercroft.app.map.LatLng
import live.undercroft.app.map.ReportMap
import org.junit.Test
import undercroft.client.model.CatchCard
import undercroft.client.model.Precision
import undercroft.client.model.ReportSummary
import undercroft.client.model.Severity

/**
 * The report's map section: the point labelled by precision, the legend and the attribution.
 * MapLibre doesn't run under Robolectric, so the map itself is the still placeholder.
 */
class ReportMapScreenshotTest : ScreenshotTest() {
    private fun map(
        name: String,
        summary: ReportSummary,
        cards: List<CatchCard>,
    ) = snapshot(name) {
        val point = summary.coordinates.wgs84
        ReportMap(
            point = LatLng(point.latitude, point.longitude),
            precision = summary.precision,
            cards = cards,
            modifier = Modifier.padding(16.dp),
        )
    }

    /** At the building, with the RED flood zone polygon. */
    @Test
    fun building() {
        val (summary, cards) = Fixtures.reportAsSummary("england-building")
        map("report_map_building", summary, cards)
    }

    /** At the postcode's centre, with no card geometry: the legend says so. */
    @Test
    fun centroidWithoutShapes() {
        val (summary, cards) = Fixtures.reportAsSummary("england-centroid")
        map("report_map_centroid_no_shapes", summary, cards)
    }

    /**
     * Every drawn severity, each with its own pattern, outline and icon. The geometries are
     * fictional, added to the fixture's cards; UNAVAILABLE cards stay undrawn.
     */
    @Test
    fun everySeverity() {
        val (summary, cards) = Fixtures.reportAsSummary("england-building")
        val bySeverity = cards.groupBy { it.severity }
        val drawn =
            listOf(Severity.RED, Severity.AMBER, Severity.INFO, Severity.CLEAR).map { severity ->
                bySeverity.getValue(severity).first().copy(geometry = SQUARE)
            } + bySeverity.getValue(Severity.CLEAR).last().copy(severity = Severity.UNRECOGNISED, geometry = SQUARE) +
                bySeverity.getValue(Severity.UNAVAILABLE).first().copy(geometry = SQUARE)
        map("report_map_every_severity", summary.copy(precision = Precision.UNRECOGNISED), drawn)
    }

    private companion object {
        val SQUARE =
            Json
                .parseToJsonElement(
                    """{"type":"Polygon","coordinates":[[[-1.5012,51.4995],[-1.4988,51.4995],""" +
                        """[-1.4988,51.5008],[-1.5012,51.5008],[-1.5012,51.4995]]]}""",
                ).jsonObject
    }
}
