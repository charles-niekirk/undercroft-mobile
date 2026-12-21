package live.undercroft.app.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import undercroft.client.model.CatchCard

/**
 * Draws a card's `details` in a way that suits one kind of card (crime, EPC, broadband, ...).
 *
 * Phase 3 adds one per card id (3.2 to 3.4), each in its own file, and lists it in
 * [DefaultCardDetailsRenderers]. A renderer decodes `details` itself, so [canRender] is where an
 * unexpected shape says no: the screen then draws the generic key and value view instead, and
 * nothing is lost.
 */
interface CardDetailsRenderer {
    /** Whether this renders [card]: its id is one this knows, and its `details` have the shape it expects. */
    fun canRender(card: CatchCard): Boolean

    /** Draws the details of a card [canRender] accepted. */
    @Composable
    fun Render(
        card: CatchCard,
        modifier: Modifier,
    )
}

/** The renderers to try, in order. The first whose [CardDetailsRenderer.canRender] says yes draws the card. */
class CardDetailsRenderers(
    private val renderers: List<CardDetailsRenderer>,
) {
    /** The renderer for [card], or `null` to use the generic one. */
    fun forCard(card: CatchCard): CardDetailsRenderer? = renderers.firstOrNull { it.canRender(card) }
}

/**
 * Every per-card renderer. Empty in 3.1: each card uses the generic renderer. Add one per line,
 * so parallel PRs merge by keeping both.
 */
val DefaultCardDetailsRenderers: CardDetailsRenderers =
    CardDetailsRenderers(
        listOf(
            // 3.2: crime and deprivation
            // 3.3: price history and energy
            // 3.4: broadband, planning, flood and ground
        ),
    )
