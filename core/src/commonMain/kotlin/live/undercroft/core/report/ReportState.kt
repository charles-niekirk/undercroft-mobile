package live.undercroft.core.report

import live.undercroft.core.error.UiError
import undercroft.client.model.CatchCard
import undercroft.client.model.ReportSummary

/** Where a streamed report has got to. [ReportRepository.stream] emits these. */
sealed interface ReportState {
    /**
     * Cards are arriving. The report is not complete, and not a result: a card missing
     * here is not a clear one.
     *
     * @property cardsById The latest card for each id, in the order each id first arrived.
     *   A card sent again with an id already here replaces it in place.
     */
    data class Streaming(
        val cardsById: Map<String, CatchCard>,
    ) : ReportState {
        val cards: List<CatchCard> get() = cardsById.values.toList()
    }

    /**
     * The summary arrived: the report is complete.
     *
     * @property cards The report's cards, in [summary]'s `card_ids` order (`RED` first).
     *   A card the stream sent whose id is not in `card_ids` is not part of the report, and
     *   is left out, so [cards] and the summary's counts agree. An id listed twice appears
     *   once. A listed id with no card fails the report instead (see [Failed]).
     */
    data class Complete(
        val summary: ReportSummary,
        val cards: List<CatchCard>,
    ) : ReportState

    /**
     * The report failed: a refusal before the stream, an `error` event, a dropped
     * connection, no summary, or a summary naming a card that never arrived. Any cards that
     * arrived are discarded: a partial report is not one.
     */
    data class Failed(
        val error: UiError,
    ) : ReportState
}
