package live.undercroft.app.report

import live.undercroft.core.error.UiError
import undercroft.client.model.CatchCard
import undercroft.client.model.Category
import undercroft.client.model.ReportSummary

/** What the report screen shows for one postcode (and, from 2.1, one building). */
data class ReportUiState(
    val postcode: String,
    val uprn: String?,
    val content: ReportContent,
)

sealed interface ReportContent {
    /**
     * Cards are arriving. Not a result yet: a check missing here is not a clear one.
     *
     * @property groups The cards so far, grouped by category. Empty before the first card.
     */
    data class InProgress(
        val groups: List<CardGroup>,
    ) : ReportContent

    /** The summary arrived. [cards] are in its `card_ids` order (`RED` first). */
    data class Complete(
        val report: ReportSummary,
        val cards: List<CatchCard>,
    ) : ReportContent

    /**
     * The report failed, and any cards that arrived were discarded.
     *
     * @property retryInSeconds Whole seconds left of a `Retry-After` countdown, or `null` when
     *   there is none, or it has ended.
     */
    data class Failed(
        val error: UiError,
        val retryInSeconds: Long? = null,
    ) : ReportContent {
        /** Retry is offered for these errors, and enabled once any countdown ends. */
        val retryOffered: Boolean
            get() = error.action == UiError.Action.RETRY || error.action == UiError.Action.OPEN_SETTINGS

        val canRetry: Boolean get() = retryOffered && retryInSeconds == null
    }
}

/**
 * The card with [id] in this report so far, or `null` when there isn't one (it hasn't arrived,
 * or the report failed and its cards were discarded). Card detail reads cards through this, so
 * a card is never copied into a nav key.
 */
fun ReportUiState.card(id: String): CatchCard? =
    when (val content = content) {
        is ReportContent.InProgress -> {
            content.groups.firstNotNullOfOrNull { group ->
                group.cards.firstOrNull { it.id == id }
            }
        }

        is ReportContent.Complete -> {
            content.cards.firstOrNull { it.id == id }
        }

        is ReportContent.Failed -> {
            null
        }
    }

/** The cards of one [category], in the order they arrived. */
data class CardGroup(
    val category: Category,
    val cards: List<CatchCard>,
)

/**
 * Groups streamed [cards] by category, in a fixed order (the API's category order, unrecognised
 * last), so groups don't move as cards arrive. Within a group, cards keep their order.
 */
internal fun groupByCategory(cards: List<CatchCard>): List<CardGroup> {
    val byCategory = cards.groupBy { it.category }
    return Category.entries
        .sortedBy { if (it == Category.UNRECOGNISED) 1 else 0 }
        .mapNotNull { category -> byCategory[category]?.let { CardGroup(category, it) } }
}
