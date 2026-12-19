package live.undercroft.app.screenshots

import kotlinx.serialization.json.Json
import undercroft.client.model.AddressList
import undercroft.client.model.CatchCard
import undercroft.client.model.PropertyReport
import undercroft.client.model.ReportSummary
import undercroft.client.model.SavedReport
import java.io.File

/**
 * Reads the shared fixtures (fictional values only) from fixtures/, whose path the build
 * passes in as `undercroft.fixtures`. The same reader as designsystem's screenshot tests.
 */
object Fixtures {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir =
        File(checkNotNull(System.getProperty("undercroft.fixtures")) { "undercroft.fixtures is not set" })

    fun addresses(name: String): AddressList =
        json.decodeFromString(AddressList.serializer(), File(dir, "addresses/$name.json").readText())

    fun report(name: String): PropertyReport =
        json.decodeFromString(PropertyReport.serializer(), File(dir, "reports/$name.json").readText())

    /** `saved-report.json`: what `GET /v1/reports/{id}` answers. */
    fun savedReport(): SavedReport =
        json.decodeFromString(SavedReport.serializer(), File(dir, "saved-report.json").readText())

    /** A whole report as the stream's summary carries it, with its cards in `card_ids` order. */
    fun reportAsSummary(name: String): Pair<ReportSummary, List<CatchCard>> {
        val report = report(name)
        val summary =
            ReportSummary(
                attributions = report.attributions,
                cardIds = report.cards.map { it.id },
                coordinates = report.coordinates,
                generatedAt = report.generatedAt,
                jurisdiction = report.jurisdiction,
                precision = report.precision,
                query = report.query,
                summary = report.summary,
                precisionNote = report.precisionNote,
            )
        return summary to report.cards
    }

    /** The `card` events of an SSE fixture, in order. */
    fun streamCards(name: String): List<CatchCard> =
        streamData(name, "card").map { json.decodeFromString(CatchCard.serializer(), it) }

    /** The `summary` event of an SSE fixture. */
    fun streamSummary(name: String): ReportSummary =
        json.decodeFromString(ReportSummary.serializer(), streamData(name, "summary").single())

    private fun streamData(
        name: String,
        event: String,
    ): List<String> =
        File(dir, "streams/$name.sse")
            .readText()
            .split("\n\n")
            .map { it.lines() }
            .filter { lines -> lines.any { it == "event: $event" } }
            .map { lines ->
                lines.filter { it.startsWith("data:") }.joinToString("\n") { it.removePrefix("data:").trim() }
            }
}
