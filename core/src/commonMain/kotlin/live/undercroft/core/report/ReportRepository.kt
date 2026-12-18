package live.undercroft.core.report

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import live.undercroft.core.error.UiError
import live.undercroft.core.error.toUiError
import undercroft.client.ReportStreamEvent
import undercroft.client.UndercroftClient
import undercroft.client.model.CatchCard
import undercroft.client.model.ReportSummary
import kotlin.time.Clock

/** Streams property reports. */
interface ReportRepository {
    /**
     * Streams the report for [postcode] and, optionally, [uprn] (a string, never a number).
     *
     * Emits [ReportState.Streaming] as each card arrives, then one [ReportState.Complete]
     * or one [ReportState.Failed], and completes. Nothing is emitted before the first card.
     * The flow never throws for a failed report; a failure is [ReportState.Failed].
     * Cancelling the collector cancels the HTTP request.
     */
    fun stream(
        postcode: String,
        uprn: String? = null,
    ): Flow<ReportState>
}

/** Where [StreamingReportRepository] gets its events: the SDK's `streamReport`. */
fun interface ReportEventSource {
    fun streamReport(
        postcode: String,
        uprn: String?,
    ): Flow<ReportStreamEvent>
}

/**
 * A [ReportRepository] over the SDK's `streamReport` (never the generated
 * `reports.reportStream`, which reads the whole stream as one string).
 *
 * @param source The SDK's stream, usually `client::streamReport`.
 * @param clock Dates a [UiError.TryLater]'s countdown.
 */
class StreamingReportRepository(
    private val source: ReportEventSource,
    private val clock: Clock = Clock.System,
) : ReportRepository {
    constructor(client: UndercroftClient, clock: Clock = Clock.System) : this(client::streamReport, clock)

    override fun stream(
        postcode: String,
        uprn: String?,
    ): Flow<ReportState> =
        flow {
            // Insertion-ordered: an id sent again keeps its first position, with the later card.
            val cardsById = LinkedHashMap<String, CatchCard>()
            var summary: ReportSummary? = null
            source.streamReport(postcode, uprn).collect { event ->
                when (event) {
                    is ReportStreamEvent.Card -> {
                        cardsById[event.card.id] = event.card
                        emit(ReportState.Streaming(cardsById.toMap()))
                    }

                    is ReportStreamEvent.Summary -> {
                        summary = event.summary
                    }
                }
            }
            emit(complete(summary, cardsById))
        }.catch { cause ->
            // `catch` rethrows the collector's own cancellation; anything else, whatever it
            // is (a problem, an `error` event, a dropped connection), is a failed report.
            emit(ReportState.Failed(cause.toUiError(clock)))
        }

    private fun complete(
        summary: ReportSummary?,
        cardsById: Map<String, CatchCard>,
    ): ReportState {
        // The SDK throws for a stream with no summary; this is the same rule, kept here too.
        if (summary == null) return incomplete
        // A card_ids entry with no card: the report is missing a card, and a missing card is
        // not a clear one. The report failed.
        val cards = summary.cardIds.distinct().map { id -> cardsById[id] ?: return incomplete }
        return ReportState.Complete(summary, cards)
    }

    private companion object {
        val incomplete = ReportState.Failed(UiError.Generic(UiError.Generic.Reason.INCOMPLETE_REPORT))
    }
}
