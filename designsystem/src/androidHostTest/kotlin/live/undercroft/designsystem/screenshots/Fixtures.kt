package live.undercroft.designsystem.screenshots

import kotlinx.serialization.json.Json
import undercroft.client.model.CatchCard
import undercroft.client.model.PropertyReport
import undercroft.client.model.ReportSummary
import java.io.File

/**
 * Reads the shared fixtures (fictional values only) from fixtures/, whose path the build
 * passes in as `undercroft.fixtures`.
 */
object Fixtures {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir =
        File(checkNotNull(System.getProperty("undercroft.fixtures")) { "undercroft.fixtures is not set" })

    fun report(name: String): PropertyReport =
        json.decodeFromString(PropertyReport.serializer(), File(dir, "reports/$name.json").readText())

    fun card(
        report: String,
        id: String,
    ): CatchCard = report(report).cards.single { it.id == id }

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
